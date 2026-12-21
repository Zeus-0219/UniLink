package com.unilink.match;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 智能匹配接口：为团队推荐候选人（AC07：展示匹配依据）
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    /** 查看团队的匹配推荐（仅团队负责人） */
    @GetMapping("/teams/{teamId}/match")
    public ApiResponse<List<MatchCandidate>> match(@PathVariable Long teamId) {
        return ApiResponse.ok(matchService.matchForTeam(teamId, SecurityUtil.currentUserId()));
    }
}
