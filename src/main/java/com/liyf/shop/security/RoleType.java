package com.liyf.shop.security;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 角色 → 权限码的静态映射。不做五表 RBAC（已在 java_admin 练过），
 * 但保留「权限码」这一层，让 {@code @PreAuthorize("hasAuthority('...')")} 写法与正规项目一致。
 *
 * <p>{@link #toAuthorities()} 里额外塞了 {@code ROLE_x}，供 {@code hasRole("ADMIN")} 使用。</p>
 */
public enum RoleType {

    USER(Set.of("user:read", "user:update", "cart:write", "order:create")),
    ADMIN(Set.of(
            "user:read", "user:update", "cart:write", "order:create",
            "admin:read", "admin:write", "product:read", "product:write", "stock:adjust", "order:manage"));

    private final Set<String> permissions;

    RoleType(Set<String> permissions) {
        this.permissions = permissions;
    }

    /** 权限码 + ROLE_x 的并集，作为 Spring Security 的 authorities。 */
    public Set<String> toAuthorities() {
        Set<String> authorities = new LinkedHashSet<>(permissions);
        authorities.add("ROLE_" + name());
        return authorities;
    }

    /** 未知/空角色一律按最低权限 USER 处理，避免越权。 */
    public static RoleType from(String roleName) {
        if (roleName == null) {
            return USER;
        }
        for (RoleType r : values()) {
            if (r.name().equalsIgnoreCase(roleName)) {
                return r;
            }
        }
        return USER;
    }
}