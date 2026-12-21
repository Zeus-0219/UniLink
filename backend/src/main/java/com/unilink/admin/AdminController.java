package com.unilink.admin;

import com.unilink.activity.Activity;
import com.unilink.activity.ActivityRepository;
import com.unilink.activity.ActivityStatus;
import com.unilink.common.ApiResponse;
import com.unilink.common.BusinessException;
import com.unilink.common.SecurityUtil;
import com.unilink.recruitment.RecruitmentRepository;
import com.unilink.team.TeamRepository;
import com.unilink.checkin.CheckinRecordRepository;
import com.unilink.registration.ActivityRegistrationRepository;
import com.unilink.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台管理接口（仅管理员）：
 * - 用户查询与违规账号禁用；
 * - 活动与招募信息查看、违规内容下架；
 * - 平台基础统计。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final TeamRepository teamRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final CheckinRecordRepository checkinRecordRepository;
    private final ActivityRegistrationRepository registrationRepository;

    public record StatusRequest(String status) {
    }

    /** 用户列表：可按账号 / 昵称关键字过滤 */
    @GetMapping("/users")
    public ApiResponse<List<User>> users(@RequestParam(required = false) String keyword) {
        List<User> users = userRepository.findAll();
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            users = users.stream()
                    .filter(u -> u.getUsername().toLowerCase().contains(kw)
                            || (u.getNickname() != null && u.getNickname().toLowerCase().contains(kw)))
                    .toList();
        }
        return ApiResponse.ok(users);
    }

    /** 管理违规账号：启用 / 禁用 */
    @PostMapping("/users/{id}/status")
    @Transactional
    public ApiResponse<User> setUserStatus(@PathVariable Long id, @RequestBody StatusRequest req) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        UserStatus status = "DISABLED".equalsIgnoreCase(req.status()) ? UserStatus.DISABLED : UserStatus.ACTIVE;
        if (user.getRole() == UserRole.ADMIN) {
            throw new BusinessException("不能禁用管理员账号");
        }
        user.setStatus(status);
        return ApiResponse.ok(userRepository.save(user));
    }

    /** 查看全部活动（含草稿） */
    @GetMapping("/activities")
    public ApiResponse<List<Activity>> activities() {
        return ApiResponse.ok(activityRepository.findAll());
    }

    /** 处理违规活动：强制取消 */
    @PostMapping("/activities/{id}/cancel")
    @Transactional
    public ApiResponse<Activity> cancelActivity(@PathVariable Long id) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在"));
        activity.setStatus(ActivityStatus.CANCELLED);
        return ApiResponse.ok(activityRepository.save(activity));
    }

    /** 查看全部招募信息 */
    @GetMapping("/recruitments")
    public ApiResponse<?> recruitments() {
        return ApiResponse.ok(recruitmentRepository.findAll());
    }

    /** 平台基础统计 */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("userCount", userRepository.count());
        stats.put("studentCount", userRepository.countByRole(UserRole.STUDENT));
        stats.put("activityCount", activityRepository.count());
        stats.put("teamCount", teamRepository.count());
        stats.put("registrationCount", registrationRepository.count());
        stats.put("checkinCount", checkinRecordRepository.count());
        return ApiResponse.ok(stats);
    }
}
