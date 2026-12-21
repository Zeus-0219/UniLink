package com.unilink.auth;

import com.unilink.common.BusinessException;
import com.unilink.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 注册 / 登录
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public User register(AuthController.RegisterRequest req) {
        // AC01：重复账号应被拒绝
        if (userRepository.existsByUsername(req.username())) {
            throw new BusinessException("该账号已被注册，请更换用户名");
        }
        User user = new User();
        user.setUsername(req.username());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank()
                ? req.username() : req.nickname());
        // 注册时只能选择 学生 / 组织者，管理员由初始化数据创建
        UserRole role = "ORGANIZER".equalsIgnoreCase(req.role()) ? UserRole.ORGANIZER : UserRole.STUDENT;
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public String login(AuthController.LoginRequest req) {
        User user = userRepository.findByUsername(req.username())
                .orElseThrow(() -> new BusinessException("账号或密码错误"));
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        return jwtService.generate(user);
    }
}
