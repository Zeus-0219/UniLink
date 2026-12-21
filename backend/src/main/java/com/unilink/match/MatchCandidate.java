package com.unilink.match;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 匹配推荐结果：候选人 + 分数 + 等级 + 推荐原因（可解释性）
 */
@Data
@AllArgsConstructor
public class MatchCandidate {

    private Long userId;
    private String nickname;
    private String username;
    private String major;
    private List<String> skills;
    private String expectedRole;
    private String interests;
    private String availableTimes;
    /** 匹配分数 0~100 */
    private int score;
    /** 匹配等级：高 / 中 / 低 */
    private String level;
    /** 推荐原因（如"技能符合：React"） */
    private List<String> reasons;
}
