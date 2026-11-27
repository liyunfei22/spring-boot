package com.liyf.shop.order.service;

import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.order.dto.OrderCreateRequest;
import com.liyf.shop.order.dto.PayRequest;
import com.liyf.shop.order.dto.ShipRequest;
import com.liyf.shop.order.vo.CheckoutPreviewVO;
import com.liyf.shop.order.vo.OrderDetailVO;
import com.liyf.shop.order.vo.OrderVO;

public interface OrderService {

    CheckoutPreviewVO preview(Long userId);

    /** 幂等下单，返回订单号（重复幂等键直接返回首次结果）。 */
    String create(Long userId, String idempotencyKey, OrderCreateRequest request);

    PageResult<OrderVO> page(Long userId, long page, long size);

    OrderDetailVO detail(Long userId, String orderNo);

    void pay(Long userId, String orderNo, PayRequest request);

    void cancel(Long userId, String orderNo);

    void receive(Long userId, String orderNo);

    /** 发货（ADMIN，无属主校验）。 */
    void ship(String orderNo, ShipRequest request);
}