package com.unilink.auth;

import com.unilink.common.ApiResponse;
import com.unilink.common.SecurityUtil;
import com.unilink.user.User;
import com.unilink.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口：注册、登录、查询当前用户
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    /** 注册请求 */
    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password,
            String nickname,
            String role) {
    }

    /** 登录请求 */
    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password) {
    }

    /** 登录响应 */
    public record LoginResponse(String token, User user) {
    }

    /** AC01：用户注册（重复账号被拒绝） */
    @PostMapping("/register")
    public ApiResponse<User> register(@jakarta.validation.Valid @RequestBody RegisterRequest req) {
        return ApiResponse.ok(authService.register(req));
    }

    /** AC01：用户登录 */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@jakarta.validation.Valid @RequestBody LoginRequest req) {
        String token = authService.login(req);
        User user = userRepository.findByUsername(req.username()).orElseThrow();
        return ApiResponse.ok(new LoginResponse(token, user));
    }

    /** 当前登录用户信息 */
    @GetMapping("/me")
    public ApiResponse<User> me() {
        User user = userRepository.findById(SecurityUtil.currentUserId())
                .orElseThrow(() -> new com.unilink.common.BusinessException("用户不存在"));
        return ApiResponse.ok(user);
    }
}
