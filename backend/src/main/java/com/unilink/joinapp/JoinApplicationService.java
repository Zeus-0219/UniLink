package com.unilink.joinapp;

import com.unilink.common.BusinessException;
import com.unilink.recruitment.Recruitment;
import com.unilink.recruitment.RecruitmentRepository;
import com.unilink.recruitment.RecruitmentStatus;
import com.unilink.team.Team;
import com.unilink.team.TeamMember;
import com.unilink.team.TeamMemberRepository;
import com.unilink.team.TeamRepository;
import com.unilink.user.User;
import com.unilink.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 加入团队申请：学生申请 -> 负责人审批
 * 对应需求：AC06 团队人数上限校验
 */
@Service
@RequiredArgsConstructor
public class JoinApplicationService {

    private final JoinApplicationRepository appRepo;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final UserService userService;

    /** 学生提交加入申请 */
    @Transactional
    public JoinApplication apply(Long teamId, Long userId, String message) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new BusinessException("团队不存在"));
        User user = userService.getById(userId);

        // AC06：团队已满后不接受新的加入申请
        if (teamMemberRepository.findByTeamId(teamId).size() >= team.getMaxSize()) {
            throw new BusinessException("团队人数已满，暂不接受加入申请");
        }
        if (team.getLeader().getId().equals(userId)
                || teamMemberRepository.findByTeamId(teamId).stream()
                        .anyMatch(m -> m.getUser().getId().equals(userId))) {
            throw new BusinessException("您已是该团队成员，无需申请");
        }
        if (appRepo.existsByTeamIdAndUserIdAndStatus(teamId, userId, JoinStatus.PENDING)) {
            throw new BusinessException("已提交过申请，请等待负责人处理");
        }

        JoinApplication app = new JoinApplication();
        app.setTeam(team);
        app.setUser(user);
        app.setMessage(message);
        app.setStatus(JoinStatus.PENDING);
        app.setCreatedAt(LocalDateTime.now());
        return appRepo.save(app);
    }

    /** 负责人审批：approve / reject */
    @Transactional
    public JoinApplication review(Long appId, Long operatorId, String action) {
        JoinApplication app = appRepo.findById(appId)
                .orElseThrow(() -> new BusinessException("申请不存在"));
        Team team = app.getTeam();
        if (!team.getLeader().getId().equals(operatorId)) {
            throw new BusinessException("无权处理该申请（仅团队负责人可操作）");
        }
        if (app.getStatus() != JoinStatus.PENDING) {
            throw new BusinessException("该申请已处理，请勿重复操作");
        }

        if ("approve".equals(action)) {
            // AC06：团队达到人数上限后，新的加入申请不得被批准
            if (teamMemberRepository.findByTeamId(team.getId()).size() >= team.getMaxSize()) {
                throw new BusinessException("团队人数已满，无法通过该申请");
            }
            // 入队：角色取自团队当前开放招募的目标角色，否则默认"成员"
            String role = recruitmentRepository
                    .findByTeam_IdOrderByCreatedAtDesc(team.getId()).stream()
                    .filter(r -> r.getStatus() == RecruitmentStatus.OPEN)
                    .map(Recruitment::getRequiredRole)
                    .filter(r -> r != null && !r.isBlank())
                    .findFirst().orElse("成员");
            TeamMember member = new TeamMember();
            member.setTeam(team);
            member.setUser(app.getUser());
            member.setTeamRole(role);
            member.setJoinedAt(LocalDateTime.now());
            teamMemberRepository.save(member);
            app.setStatus(JoinStatus.APPROVED);
        } else if ("reject".equals(action)) {
            app.setStatus(JoinStatus.REJECTED);
        } else {
            throw new BusinessException("不支持的操作类型：" + action);
        }
        app.setProcessedAt(LocalDateTime.now());
        return appRepo.save(app);
    }

    /** 负责人查看团队的申请列表 */
    public List<JoinApplication> listByTeam(Long teamId, Long operatorId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new BusinessException("团队不存在"));
        if (!team.getLeader().getId().equals(operatorId)) {
            throw new BusinessException("无权查看该团队的申请（仅团队负责人可操作）");
        }
        return appRepo.findByTeamIdOrderByCreatedAtDesc(teamId);
    }

    /** 学生查看自己的申请 */
    public List<JoinApplication> myApplications(Long userId) {
        return appRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
