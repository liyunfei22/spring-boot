package com.liyf.shop.order.controller;

import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.order.dto.OrderCreateRequest;
import com.liyf.shop.order.dto.PayRequest;
import com.liyf.shop.order.service.IdempotencyService;
import com.liyf.shop.order.service.OrderService;
import com.liyf.shop.order.vo.CheckoutPreviewVO;
import com.liyf.shop.order.vo.OrderDetailVO;
import com.liyf.shop.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "31-订单", description = "下单 / 支付 / 收货 / 取消 / 我的订单")
public class OrderController {

    private final OrderService orderService;
    private final IdempotencyService idempotencyService;

    @GetMapping("/idempotency-token")
    @Operation(summary = "领取下单幂等 token（下单时放 Idempotency-Key 头）")
    public R<String> idempotencyToken() {
        return R.ok(idempotencyService.issueToken(UserContext.getId()));
    }

    @GetMapping("/checkout/preview")
    @Operation(summary = "结算预览（勾选购物车项 + 金额明细）")
    public R<CheckoutPreviewVO> preview() {
        return R.ok(orderService.preview(UserContext.getId()));
    }

    @PostMapping
    @Operation(summary = "下单（需 Idempotency-Key 头，从勾选购物车项下单）")
    public R<String> create(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                            @Valid @RequestBody OrderCreateRequest request) {
        return R.ok(orderService.create(UserContext.getId(), idempotencyKey, request));
    }

    @GetMapping
    @Operation(summary = "我的订单分页")
    public R<PageResult<OrderVO>> page(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size) {
        return R.ok(orderService.page(UserContext.getId(), page, size));
    }

    @GetMapping("/{orderNo}")
    @Operation(summary = "订单详情（商品快照 + 状态日志）")
    public R<OrderDetailVO> detail(@PathVariable String orderNo) {
        return R.ok(orderService.detail(UserContext.getId(), orderNo));
    }

    @PostMapping("/{orderNo}/pay")
    @Operation(summary = "支付（mock）")
    public R<Void> pay(@PathVariable String orderNo,
                       @RequestBody(required = false) PayRequest request) {
        orderService.pay(UserContext.getId(), orderNo, request == null ? new PayRequest() : request);
        return R.ok();
    }

    @PostMapping("/{orderNo}/cancel")
    @Operation(summary = "取消订单（释放锁定的库存）")
    public R<Void> cancel(@PathVariable String orderNo) {
        orderService.cancel(UserContext.getId(), orderNo);
        return R.ok();
    }

    @PostMapping("/{orderNo}/receive")
    @Operation(summary = "确认收货")
    public R<Void> receive(@PathVariable String orderNo) {
        orderService.receive(UserContext.getId(), orderNo);
        return R.ok();
    }
}