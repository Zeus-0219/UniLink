package com.unilink.registration;

import com.unilink.activity.Activity;
import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 报名接口
 */
@RestController
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    /** 报名请求：type = INDIVIDUAL / TEAM；团队报名需携带 teamId */
    public record RegisterRequest(String type, Long teamId, String note) {
    }

    /** 审核请求：action = approve / reject / waitlist */
    public record ReviewRequest(String action) {
    }

    /** 提交报名（AC03 / AC04 / AC10 校验均在服务端完成） */
    @PostMapping("/api/activities/{activityId}/register")
    public ApiResponse<ActivityRegistration> register(@PathVariable Long activityId,
                                                      @RequestBody RegisterRequest req) {
        return ApiResponse.ok(registrationService.register(activityId, SecurityUtil.currentUserId(), req));
    }

    /** 学生查看自己的报名结果 */
    @GetMapping("/api/registrations/my")
    public ApiResponse<List<ActivityRegistration>> my() {
        return ApiResponse.ok(registrationService.myRegistrations(SecurityUtil.currentUserId()));
    }

    /** 学生取消报名 */
    @PostMapping("/api/registrations/{id}/cancel")
    public ApiResponse<ActivityRegistration> cancel(@PathVariable Long id) {
        return ApiResponse.ok(registrationService.cancel(id, SecurityUtil.currentUserId()));
    }

    /** 组织者查看报名列表（AC08：仅本人活动） */
    @GetMapping("/api/activities/{activityId}/registrations")
    public ApiResponse<List<ActivityRegistration>> listForActivity(@PathVariable Long activityId) {
        return ApiResponse.ok(registrationService.listForActivity(activityId, SecurityUtil.currentUserId()));
    }

    /** 组织者查看活动报名统计 */
    @GetMapping("/api/activities/{activityId}/stats")
    public ApiResponse<Map<String, Object>> stats(@PathVariable Long activityId) {
        return ApiResponse.ok(registrationService.stats(activityId, SecurityUtil.currentUserId()));
    }

    /** 组织者审核报名 */
    @PostMapping("/api/registrations/{id}/review")
    public ApiResponse<ActivityRegistration> review(@PathVariable Long id,
                                                    @RequestBody ReviewRequest req) {
        return ApiResponse.ok(registrationService.review(id, SecurityUtil.currentUserId(), req.action()));
    }
}
