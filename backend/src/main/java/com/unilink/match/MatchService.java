package com.unilink.match;

import com.unilink.common.Tags;
import com.unilink.recruitment.Recruitment;
import com.unilink.recruitment.RecruitmentRepository;
import com.unilink.recruitment.RecruitmentStatus;
import com.unilink.team.Team;
import com.unilink.team.TeamRepository;
import com.unilink.user.User;
import com.unilink.user.UserRepository;
import com.unilink.user.UserRole;
import com.unilink.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 智能成员匹配（系统核心特色）
 *
 * 规则匹配：依据团队招募条件（技能 / 目标角色 / 兴趣 / 可参与时间）
 * 与学生个人档案逐项比对，输出匹配分数、等级与可解释的推荐原因。
 * 该匹配完全由后端规则计算，不依赖任何 AI 服务（AI 仅用于自然语言需求解析）。
 */
@Service
@RequiredArgsConstructor
public class MatchService {

    /** 权重：技能 40 / 角色 25 / 兴趣 15 / 时间 20 */
    private static final int W_SKILL = 40;
    private static final int W_ROLE = 25;
    private static final int W_INTEREST = 15;
    private static final int W_TIME = 20;

    private final TeamRepository teamRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final UserRepository userRepository;

    /**
     * 为指定团队计算候选人推荐（仅团队负责人可触发）
     */
    public List<MatchCandidate> matchForTeam(Long teamId, Long operatorId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new com.unilink.common.BusinessException("团队不存在"));
        if (!team.getLeader().getId().equals(operatorId)) {
            throw new com.unilink.common.BusinessException("仅团队负责人可查看匹配推荐");
        }

        // 取最新一条开放中的招募条件；没有招募时按档案完整度排序
        Recruitment rec = recruitmentRepository.findByTeam_IdOrderByCreatedAtDesc(teamId).stream()
                .filter(r -> r.getStatus() == RecruitmentStatus.OPEN)
                .findFirst().orElse(null);

        Set<Long> memberIds = team.getMembers().stream()
                .map(m -> m.getUser().getId())
                .collect(Collectors.toSet());

        List<MatchCandidate> result = new ArrayList<>();
        for (User user : userRepository.findByRoleAndStatus(UserRole.STUDENT, UserStatus.ACTIVE)) {
            if (memberIds.contains(user.getId())) {
                continue; // 已是成员
            }
            result.add(score(user, rec));
        }
        result.sort(Comparator.comparingInt(MatchCandidate::getScore).reversed());
        return result.stream().limit(20).toList();
    }

    /** 单个学生按招募条件打分 */
    private MatchCandidate score(User user, Recruitment rec) {
        int score = 0;
        List<String> reasons = new ArrayList<>();

        if (rec != null) {
            // 1) 技能匹配（忽略大小写）
            List<String> reqSkills = Tags.split(rec.getRequiredSkills());
            if (!reqSkills.isEmpty()) {
                Set<String> owned = user.getSkills().stream()
                        .map(s -> s.getName().toLowerCase())
                        .collect(Collectors.toSet());
                List<String> matched = reqSkills.stream()
                        .filter(s -> owned.contains(s.toLowerCase()))
                        .toList();
                if (!matched.isEmpty()) {
                    score += W_SKILL * matched.size() / reqSkills.size();
                    reasons.add("技能符合：" + String.join("、", matched));
                }
            }
            // 2) 目标角色匹配
            if (rec.getRequiredRole() != null && !rec.getRequiredRole().isBlank()
                    && rec.getRequiredRole().equalsIgnoreCase(user.getExpectedRole())) {
                score += W_ROLE;
                reasons.add("角色符合：" + rec.getRequiredRole());
            }
            // 3) 兴趣方向匹配
            List<String> matchedInterests = overlap(Tags.split(rec.getRequiredInterests()),
                    Tags.split(user.getInterests()));
            if (!matchedInterests.isEmpty()) {
                score += W_INTEREST;
                reasons.add("兴趣相符：" + String.join("、", matchedInterests));
            }
            // 4) 可参与时间匹配
            List<String> matchedTimes = overlap(Tags.split(rec.getRequiredTimes()),
                    Tags.split(user.getAvailableTimes()));
            if (!matchedTimes.isEmpty()) {
                score += W_TIME;
                reasons.add("时间较匹配：" + String.join("、", matchedTimes));
            }
        } else {
            // 无招募条件：按档案完整度给出基础分，提示完善档案
            if (user.getSkills() != null && !user.getSkills().isEmpty()) score += 50;
            if (user.getExpectedRole() != null && !user.getExpectedRole().isBlank()) score += 20;
            if (user.getAvailableTimes() != null && !user.getAvailableTimes().isBlank()) score += 30;
            reasons.add("该团队暂无招募条件，按档案完整度排序");
        }

        String level = score >= 80 ? "高" : score >= 60 ? "中" : score >= 30 ? "低" : "—";

        return new MatchCandidate(
                user.getId(),
                user.getNickname(),
                user.getUsername(),
                user.getMajor(),
                user.getSkills().stream().map(s -> s.getName()).toList(),
                user.getExpectedRole(),
                user.getInterests(),
                user.getAvailableTimes(),
                score,
                level,
                reasons);
    }

    /** 两组标签的交集（忽略大小写） */
    private List<String> overlap(List<String> a, List<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return List.of();
        }
        Set<String> lower = b.stream().map(String::toLowerCase).collect(Collectors.toSet());
        return a.stream().filter(x -> lower.contains(x.toLowerCase())).toList();
    }
}
