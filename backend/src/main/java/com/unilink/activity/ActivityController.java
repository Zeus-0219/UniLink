package com.unilink.activity;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动接口
 * GET 列表 / 详情对未登录用户开放（仅浏览公开活动），其余操作需登录
 */
@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    /** 活动创建 / 编辑请求 */
    public record ActivityRequest(
            @NotBlank(message = "活动名称不能为空") String title,
            @NotBlank(message = "活动类型不能为空") String type,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String location,
            LocalDateTime regStartTime,
            LocalDateTime regDeadline,
            @NotNull(message = "人数上限不能为空") @Positive(message = "人数上限必须大于 0") Integer maxParticipants,
            @NotNull(message = "请选择参与方式") ParticipationMode participationMode,
            Integer teamMinSize,
            Integer teamMaxSize) {
    }

    /** 组织者创建活动（AC02） */
    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ApiResponse<Activity> create(@jakarta.validation.Valid @RequestBody ActivityRequest req) {
        return ApiResponse.ok(activityService.create(SecurityUtil.currentUserId(), req));
    }

    /** 编辑活动（仅组织者本人，AC08） */
    @PutMapping("/{id}")
    public ApiResponse<Activity> update(@PathVariable Long id,
                                        @jakarta.validation.Valid @RequestBody ActivityRequest req) {
        return ApiResponse.ok(activityService.update(id, SecurityUtil.currentUserId(), req));
    }

    /** 发布活动 */
    @PostMapping("/{id}/publish")
    public ApiResponse<Activity> publish(@PathVariable Long id) {
        return ApiResponse.ok(activityService.publish(id, SecurityUtil.currentUserId()));
    }

    /** 取消活动 */
    @PostMapping("/{id}/cancel")
    public ApiResponse<Activity> cancel(@PathVariable Long id) {
        return ApiResponse.ok(activityService.cancel(id, SecurityUtil.currentUserId()));
    }

    /** 活动搜索 / 浏览：按名称、类型、状态筛选（未登录也可浏览公开活动） */
    @GetMapping
    public ApiResponse<List<Activity>> search(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String type,
                                              @RequestParam(required = false) String status) {
        return ApiResponse.ok(activityService.search(keyword, type, status));
    }

    /** 活动详情（未登录可查看已发布活动详情） */
    @GetMapping("/{id}")
    public ApiResponse<Activity> detail(@PathVariable Long id) {
        Long currentUserId = null;
        try {
            currentUserId = SecurityUtil.currentUserId();
        } catch (Exception ignored) {
            // 未登录
        }
        return ApiResponse.ok(activityService.detail(id, currentUserId));
    }

    /** 组织者本人的活动列表（含草稿） */
    @GetMapping("/my")
    public ApiResponse<List<Activity>> my() {
        return ApiResponse.ok(activityService.myActivities(SecurityUtil.currentUserId()));
    }
}
