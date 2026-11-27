package com.liyf.shop.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 角色→权限码静态映射的正确性，以及未知角色的安全回落。 */
class RoleTypeTest {

    @Test
    @DisplayName("USER 有 ROLE_USER 与基础权限码，无管理权限")
    void userAuthorities() {
        assertThat(RoleType.USER.toAuthorities())
                .contains("ROLE_USER", "user:read", "order:create")
                .doesNotContain("admin:read", "product:write", "stock:adjust");
    }

    @Test
    @DisplayName("ADMIN 拥有 USER 全部权限 + 管理权限码")
    void adminAuthorities() {
        assertThat(RoleType.ADMIN.toAuthorities())
                .contains("ROLE_ADMIN", "user:read", "admin:read", "product:write", "stock:adjust");
    }

    @Test
    @DisplayName("未知/空角色回落到最低权限 USER，避免越权")
    void unknownRoleFallsBackToUser() {
        assertThat(RoleType.from(null)).isEqualTo(RoleType.USER);
        assertThat(RoleType.from("OTHER")).isEqualTo(RoleType.USER);
        assertThat(RoleType.from("ADMIN")).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.from("admin")).isEqualTo(RoleType.ADMIN);
    }
}