package com.unilink.joinapp;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 加入团队申请接口
 */
@RestController
@RequiredArgsConstructor
public class JoinApplicationController {

    private final JoinApplicationService joinApplicationService;

    public record ApplyRequest(String message) {
    }

    public record ReviewRequest(String action) {
    }

    /** 学生申请加入团队 */
    @PostMapping("/api/teams/{teamId}/apply")
    public ApiResponse<JoinApplication> apply(@PathVariable Long teamId,
                                              @RequestBody ApplyRequest req) {
        return ApiResponse.ok(joinApplicationService.apply(teamId, SecurityUtil.currentUserId(),
                req == null ? null : req.message()));
    }

    /** 负责人查看团队申请列表 */
    @GetMapping("/api/teams/{teamId}/applications")
    public ApiResponse<List<JoinApplication>> listByTeam(@PathVariable Long teamId) {
        return ApiResponse.ok(joinApplicationService.listByTeam(teamId, SecurityUtil.currentUserId()));
    }

    /** 学生查看自己的申请状态 */
    @GetMapping("/api/applications/my")
    public ApiResponse<List<JoinApplication>> my() {
        return ApiResponse.ok(joinApplicationService.myApplications(SecurityUtil.currentUserId()));
    }

    /** 负责人审批申请 */
    @PostMapping("/api/applications/{id}/review")
    public ApiResponse<JoinApplication> review(@PathVariable Long id,
                                               @RequestBody ReviewRequest req) {
        return ApiResponse.ok(joinApplicationService.review(id, SecurityUtil.currentUserId(), req.action()));
    }
}
