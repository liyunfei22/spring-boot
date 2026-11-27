package com.liyf.shop.admin.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.product.dto.AdminProductSaveRequest;
import com.liyf.shop.product.dto.StockAdjustRequest;
import com.liyf.shop.product.service.ProductAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * ADMIN 商品写操作。URL 层已被 SecurityConfig 圈了 hasRole("ADMIN")，
 * 这里再加一层权限码 {@code @PreAuthorize}：USER 无论走哪个入口都会 403。
 */
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@Tag(name = "21-商品管理", description = "ADMIN：商品 CRUD / 库存调整 / CSV 导出")
public class AdminProductController {

    private final ProductAdminService productAdminService;

    @PostMapping
    @PreAuthorize("hasAuthority('product:write')")
    @Operation(summary = "创建商品（含初始库存）")
    public R<Long> create(@Valid @RequestBody AdminProductSaveRequest request) {
        return R.ok(productAdminService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('product:write')")
    @Operation(summary = "全量更新商品")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody AdminProductSaveRequest request) {
        productAdminService.update(id, request);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('product:write')")
    @Operation(summary = "逻辑删除商品")
    public R<Void> delete(@PathVariable Long id) {
        productAdminService.delete(id);
        return R.ok();
    }

    @PutMapping("/{id}/stock")
    @PreAuthorize("hasAuthority('stock:adjust')")
    @Operation(summary = "调整库存（正=入库 负=出库，写 stock_log）")
    public R<Void> adjustStock(@PathVariable Long id, @Valid @RequestBody StockAdjustRequest request) {
        productAdminService.adjustStock(id, request);
        return R.ok();
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('admin:read')")
    @Operation(summary = "导出商品 CSV（UTF-8 BOM，中文不乱码）")
    public void export(HttpServletResponse response) throws IOException {
        byte[] csv = productAdminService.exportCsv();
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=products.csv");
        response.getOutputStream().write(csv);
    }
}