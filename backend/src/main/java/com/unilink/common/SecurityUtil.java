package com.unilink.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 SecurityContext 获取当前登录用户的工具类
 * （JwtAuthFilter 认证成功后，principal = 用户名，details = 用户ID）
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /** 当前登录用户 ID，未登录抛业务异常 */
    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getDetails() instanceof Long id)) {
            throw new BusinessException("请先登录");
        }
        return id;
    }

    /** 当前登录用户名 */
    public static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new BusinessException("请先登录");
        }
        return auth.getName();
    }
}
