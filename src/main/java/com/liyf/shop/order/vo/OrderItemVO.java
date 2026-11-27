package com.liyf.shop.order.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 订单明细视图（商品快照）。 */
@Data
public class OrderItemVO {

    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal totalAmount;
}