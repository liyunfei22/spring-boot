package com.liyf.shop.admin.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.order.dto.ShipRequest;
import com.liyf.shop.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@Tag(name = "22-订单管理", description = "ADMIN：发货")
public class AdminOrderController {

    private final OrderService orderService;

    @PostMapping("/{orderNo}/ship")
    @PreAuthorize("hasAuthority('order:manage')")
    @Operation(summary = "发货")
    public R<Void> ship(@PathVariable String orderNo, @Valid @RequestBody ShipRequest request) {
        orderService.ship(orderNo, request);
        return R.ok();
    }
}