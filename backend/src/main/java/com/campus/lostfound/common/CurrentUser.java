package com.campus.lostfound.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id() {
        Long id = idOrNull();
        if (id == null) {
            throw new BizException(401, "请先登录");
        }
        return id;
    }

    public static Long idOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            return null;
        }
        return id;
    }

    public static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new BizException(403, "需要管理员权限");
        }
    }

    public static void requireSelfOrAdmin(Long ownerId) {
        Long current = id();
        if (!current.equals(ownerId) && !isAdmin()) {
            throw new BizException(403, "没有权限操作该数据");
        }
    }
}
