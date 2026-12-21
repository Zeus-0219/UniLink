package com.unilink.registration;

import com.unilink.activity.Activity;
import com.unilink.activity.ActivityService;
import com.unilink.activity.ParticipationMode;
import com.unilink.common.BusinessException;
import com.unilink.team.Team;
import com.unilink.team.TeamMemberRepository;
import com.unilink.team.TeamMember;
import com.unilink.team.TeamRepository;
import com.unilink.user.User;
import com.unilink.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 活动报名：个人 / 团队报名，重复报名与名额校验，组织者审核
 * 对应需求：AC03 重复报名拦截、AC04 名额上限、AC10 报名截止校验
 */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final ActivityRegistrationRepository regRepo;
    private final ActivityService activityService;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserService userService;

    /**
     * 提交报名
     */
    @Transactional
    public ActivityRegistration register(Long activityId, Long userId,
                                         RegistrationController.RegisterRequest req) {
        Activity activity = activityService.getById(activityId);
        if (activity.getStatus() != com.unilink.activity.ActivityStatus.PUBLISHED) {
            throw new BusinessException("活动当前不可报名");
        }
        LocalDateTime now = LocalDateTime.now();
        if (activity.getRegStartTime() != null && now.isBefore(activity.getRegStartTime())) {
            throw new BusinessException("报名尚未开始");
        }
        // AC10：报名截止后拒绝新的报名请求
        if (activity.getRegDeadline() != null && now.isAfter(activity.getRegDeadline())) {
            throw new BusinessException("报名已截止，无法提交报名");
        }
        User user = userService.getById(userId);
        boolean teamMode = req.type() != null && "TEAM".equalsIgnoreCase(req.type());

        ActivityRegistration reg = new ActivityRegistration();
        reg.setActivity(activity);
        reg.setUser(user);
        reg.setNote(req.note());
        reg.setCreatedAt(now);

        if (teamMode) {
            registerAsTeam(activity, user, req, reg);
        } else {
            registerAsIndividual(activity, userId, reg);
        }
        reg.setStatus(RegStatus.PENDING);
        return regRepo.save(reg);
    }

    private void registerAsTeam(Activity activity, User user,
                                RegistrationController.RegisterRequest req, ActivityRegistration reg) {
        if (activity.getParticipationMode() == ParticipationMode.INDIVIDUAL) {
            throw new BusinessException("该活动仅支持个人报名");
        }
        if (req.teamId() == null) {
            throw new BusinessException("请选择要报名的团队");
        }
        Team team = teamRepository.findById(req.teamId())
                .orElseThrow(() -> new BusinessException("团队不存在"));
        if (team.getActivity() == null || !team.getActivity().getId().equals(activity.getId())) {
            throw new BusinessException("该团队未关联此活动，无法报名");
        }
        // 团队报名由负责人提交
        if (!team.getLeader().getId().equals(user.getId())) {
            throw new BusinessException("团队报名需由团队负责人提交");
        }
        List<TeamMember> members = teamMemberRepository.findByTeamId(team.getId());
        if (activity.getTeamMinSize() != null && members.size() < activity.getTeamMinSize()) {
            throw new BusinessException("团队人数不足，要求至少 " + activity.getTeamMinSize() + " 人");
        }
        if (activity.getTeamMaxSize() != null && members.size() > activity.getTeamMaxSize()) {
            throw new BusinessException("团队人数超出活动限制（最多 " + activity.getTeamMaxSize() + " 人）");
        }
        // 成员不能同时持有本活动的有效个人报名
        for (TeamMember m : members) {
            if (regRepo.existsByActivity_IdAndUser_IdAndStatusNot(
                    activity.getId(), m.getUser().getId(), RegStatus.CANCELLED)) {
                throw new BusinessException("成员「" + m.getUser().getNickname() + "」已有本活动的有效报名");
            }
        }
        if (regRepo.existsByActivity_IdAndTeam_IdAndStatusNot(activity.getId(), team.getId(), RegStatus.CANCELLED)) {
            throw new BusinessException("该团队已提交过报名，请勿重复提交");
        }
        // AC04：团队整体计入名额
        if (approvedParticipants(activity.getId()) + members.size() > activity.getMaxParticipants()) {
            throw new BusinessException("活动名额不足，无法为该团队报名");
        }
        reg.setRegType(RegType.TEAM);
        reg.setTeam(team);
    }

    private void registerAsIndividual(Activity activity, Long userId, ActivityRegistration reg) {
        if (activity.getParticipationMode() == ParticipationMode.TEAM) {
            throw new BusinessException("该活动仅支持团队报名");
        }
        // AC03：重复报名拦截
        if (regRepo.existsByActivity_IdAndUser_IdAndStatusNot(activity.getId(), userId, RegStatus.CANCELLED)) {
            throw new BusinessException("您已报名该活动，请勿重复提交");
        }
        // AC04：名额上限校验
        if (approvedParticipants(activity.getId()) + 1 > activity.getMaxParticipants()) {
            throw new BusinessException("活动名额已满");
        }
        reg.setRegType(RegType.INDIVIDUAL);
    }

    /**
     * 组织者审核：approve / reject / waitlist
     */
    @Transactional
    public ActivityRegistration review(Long regId, Long organizerId, String action) {
        ActivityRegistration reg = getById(regId);
        // AC08：非活动组织者不能操作
        activityService.checkOwner(reg.getActivity(), organizerId);
        if (reg.getStatus() != RegStatus.PENDING && reg.getStatus() != RegStatus.WAITLIST) {
            throw new BusinessException("该报名已处理，请勿重复审核");
        }
        int headcount = reg.getRegType() == RegType.TEAM
                ? reg.getTeam().getMembers().size() : 1;
        switch (action == null ? "" : action) {
            case "approve" -> {
                int approved = approvedParticipantsExcluding(reg.getActivity().getId(), reg.getId());
                if (approved + headcount > reg.getActivity().getMaxParticipants()) {
                    throw new BusinessException("名额已满，无法通过该报名（可选择候补或拒绝）");
                }
                reg.setStatus(RegStatus.APPROVED);
            }
            case "reject" -> reg.setStatus(RegStatus.REJECTED);
            case "waitlist" -> reg.setStatus(RegStatus.WAITLIST);
            default -> throw new BusinessException("不支持的操作类型：" + action);
        }
        reg.setReviewedAt(LocalDateTime.now());
        return regRepo.save(reg);
    }

    /**
     * 学生取消自己的报名（释放名额）
     */
    @Transactional
    public ActivityRegistration cancel(Long regId, Long userId) {
        ActivityRegistration reg = getById(regId);
        boolean isMine = reg.getUser().getId().equals(userId)
                || (reg.getTeam() != null && reg.getTeam().getLeader().getId().equals(userId));
        if (!isMine) {
            throw new BusinessException("只能取消本人的报名");
        }
        if (reg.getStatus() == RegStatus.CANCELLED) {
            throw new BusinessException("报名已取消，请勿重复操作");
        }
        if (reg.getStatus() == RegStatus.REJECTED) {
            throw new BusinessException("该报名已被拒绝，无需取消");
        }
        reg.setStatus(RegStatus.CANCELLED);
        return regRepo.save(reg);
    }

    /** 我的报名列表 */
    public List<ActivityRegistration> myRegistrations(Long userId) {
        return regRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /** 组织者查看某活动的报名列表 */
    public List<ActivityRegistration> listForActivity(Long activityId, Long organizerId) {
        Activity activity = activityService.getById(activityId);
        activityService.checkOwner(activity, organizerId);
        return regRepo.findByActivityIdOrderByCreatedAtDesc(activityId);
    }

    /** 组织者查看某活动的报名状态统计 */
    public Map<String, Object> stats(Long activityId, Long organizerId) {
        Activity activity = activityService.getById(activityId);
        activityService.checkOwner(activity, organizerId);
        List<ActivityRegistration> registrations = regRepo.findByActivityIdOrderByCreatedAtDesc(activityId);
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", registrations.size());
        stats.put("approved", registrations.stream().filter(r -> r.getStatus() == RegStatus.APPROVED).count());
        stats.put("waitlist", registrations.stream().filter(r -> r.getStatus() == RegStatus.WAITLIST).count());
        stats.put("pending", registrations.stream().filter(r -> r.getStatus() == RegStatus.PENDING).count());
        return stats;
    }

    public ActivityRegistration getById(Long id) {
        return regRepo.findById(id)
                .orElseThrow(() -> new BusinessException("报名记录不存在"));
    }

    /** 已通过的参与人数（个人按 1 人，团队按成员数累计） */
    public int approvedParticipants(Long activityId) {
        return approvedParticipantsExcluding(activityId, null);
    }

    private int approvedParticipantsExcluding(Long activityId, Long excludeRegId) {
        int count = 0;
        for (ActivityRegistration r : regRepo.findByActivityIdAndStatus(activityId, RegStatus.APPROVED)) {
            if (excludeRegId != null && r.getId().equals(excludeRegId)) continue;
            count += (r.getRegType() == RegType.TEAM) ? r.getTeam().getMembers().size() : 1;
        }
        return count;
    }

}
