package com.unilink.user;

import com.unilink.common.ApiResponse;
import com.unilink.common.BusinessException;
import com.unilink.common.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户个人档案：昵称、专业、技能、兴趣、期望角色、可参与时间
 * 智能匹配的数据来源（学生自主录入）
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 档案更新请求（技能列表整体替换） */
    public record SkillItem(String name, Integer level) {
    }

    public record ProfileRequest(
            String nickname,
            String major,
            String interests,
            String expectedRole,
            String availableTimes,
            List<SkillItem> skills) {
    }

    /** 查看本人档案 */
    @GetMapping("/me")
    public ApiResponse<User> me() {
        return ApiResponse.ok(userService.getById(SecurityUtil.currentUserId()));
    }

    /** 更新本人档案 */
    @PutMapping("/me")
    @Transactional
    public ApiResponse<User> updateProfile(@RequestBody ProfileRequest req) {
        return ApiResponse.ok(userService.updateProfile(SecurityUtil.currentUserId(), req));
    }
}
