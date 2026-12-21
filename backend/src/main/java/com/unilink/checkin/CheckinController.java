package com.unilink.checkin;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 签到接口
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;

    public record CheckinRequest(String token) {
    }

    /** 组织者生成签到二维码（AC09） */
    @PostMapping("/activities/{activityId}/checkin-token")
    public ApiResponse<Map<String, String>> generateQr(@PathVariable Long activityId) {
        return ApiResponse.ok(checkinService.generateQr(activityId, SecurityUtil.currentUserId()));
    }

    /** 学生扫码签到：服务端验证资格并防重复签到 */
    @PostMapping("/checkin")
    public ApiResponse<CheckinRecord> checkin(@RequestBody CheckinRequest req) {
        return ApiResponse.ok(checkinService.checkin(req.token(), SecurityUtil.currentUserId()));
    }

    /** 组织者查看活动统计 */
    @GetMapping("/activities/{activityId}/stats")
    public ApiResponse<Map<String, Object>> stats(@PathVariable Long activityId) {
        return ApiResponse.ok(checkinService.stats(activityId, SecurityUtil.currentUserId()));
    }
}
