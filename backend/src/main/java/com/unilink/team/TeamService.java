package com.unilink.team;

import com.unilink.activity.Activity;
import com.unilink.activity.ActivityRepository;
import com.unilink.common.BusinessException;
import com.unilink.user.User;
import com.unilink.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 团队管理：创建 / 编辑 / 成员维护
 */
@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserService userService;
    private final ActivityRepository activityRepository;

    /**
     * 创建团队：创建人自动成为负责人（队长）
     */
    @Transactional
    public Team create(Long userId, TeamController.TeamRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new BusinessException("团队名称不能为空");
        }
        User leader = userService.getById(userId);
        Team team = new Team();
        team.setName(req.name().trim());
        team.setDescription(req.description());
        team.setLeader(leader);
        team.setMaxSize(req.maxSize() == null ? 5 : Math.max(2, req.maxSize()));
        team.setCreatedAt(LocalDateTime.now());
        if (req.activityId() != null) {
            Activity activity = activityRepository.findById(req.activityId())
                    .orElseThrow(() -> new BusinessException("关联活动不存在"));
            team.setActivity(activity);
        }
        team = teamRepository.save(team);

        // 负责人自动入队
        TeamMember leaderMember = new TeamMember();
        leaderMember.setTeam(team);
        leaderMember.setUser(leader);
        leaderMember.setTeamRole("队长");
        leaderMember.setJoinedAt(LocalDateTime.now());
        teamMemberRepository.save(leaderMember);
        return team;
    }

    /** 编辑团队（仅负责人） */
    @Transactional
    public Team update(Long teamId, Long userId, TeamController.TeamRequest req) {
        Team team = getById(teamId);
        checkLeader(team, userId);
        if (req.name() != null && !req.name().isBlank()) team.setName(req.name().trim());
        if (req.description() != null) team.setDescription(req.description());
        if (req.maxSize() != null) {
            int current = teamMemberRepository.findByTeamId(teamId).size();
            if (req.maxSize() < current) {
                throw new BusinessException("人数上限不能小于当前成员数（" + current + " 人）");
            }
            team.setMaxSize(Math.max(2, req.maxSize()));
        }
        return teamRepository.save(team);
    }

    /** 团队列表：可按活动筛选；mine=true 时返回我所在/我创建的团队 */
    public List<Team> list(Long activityId, boolean mine, Long userId) {
        List<Team> teams;
        if (activityId != null) {
            teams = teamRepository.findByActivityId(activityId);
        } else {
            teams = teamRepository.findAll();
        }
        if (mine && userId != null) {
            return teamMemberRepository.findByUserId(userId).stream()
                    .map(TeamMember::getTeam)
                    .distinct()
                    .filter(t -> activityId == null || activityId.equals(t.getActivity() == null ? null : t.getActivity().getId()))
                    .toList();
        }
        return teams;
    }

    public Team getById(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new BusinessException("团队不存在"));
    }

    /** 负责人移除成员 */
    @Transactional
    public void removeMember(Long teamId, Long memberUserId, Long operatorId) {
        Team team = getById(teamId);
        checkLeader(team, operatorId);
        if (memberUserId.equals(team.getLeader().getId())) {
            throw new BusinessException("不能移除团队负责人");
        }
        List<TeamMember> members = teamMemberRepository.findByTeamId(teamId);
        TeamMember target = members.stream()
                .filter(m -> m.getUser().getId().equals(memberUserId))
                .findFirst()
                .orElseThrow(() -> new BusinessException("该用户不是团队成员"));
        teamMemberRepository.delete(target);
    }

    /** 成员退出团队 */
    @Transactional
    public void leave(Long teamId, Long userId) {
        Team team = getById(teamId);
        if (team.getLeader().getId().equals(userId)) {
            throw new BusinessException("团队负责人不能退出团队");
        }
        TeamMember target = teamMemberRepository.findByTeamId(teamId).stream()
                .filter(m -> m.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new BusinessException("您不是该团队成员"));
        teamMemberRepository.delete(target);
    }

    /** 校验当前用户是否为团队负责人 */
    public void checkLeader(Team team, Long userId) {
        if (!team.getLeader().getId().equals(userId)) {
            throw new BusinessException("无权操作该团队（仅团队负责人可操作）");
        }
    }
}
