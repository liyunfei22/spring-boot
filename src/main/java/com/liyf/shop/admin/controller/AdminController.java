package com.liyf.shop.admin.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端（演示方法级鉴权）。URL 层已被 SecurityConfig 圈了 hasRole("ADMIN")，
 * 这里用 {@code @PreAuthorize("hasAuthority('admin:read')")} 再演示一层权限码鉴权。
 * M3 会把商品 CRUD、库存调整等真正的 ADMIN 能力放进来。
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "20-管理端", description = "ADMIN 专属（USER 访问 → 403）")
public class AdminController {

    @GetMapping("/whoami")
    @PreAuthorize("hasAuthority('admin:read')")
    @Operation(summary = "管理端自检")
    public R<String> whoami() {
        return R.ok("admin, userId=" + UserContext.getId());
    }
}