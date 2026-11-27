package com.liyf.shop.cart.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 购物车项视图：带商品快照与小计。 */
@Data
public class CartItemVO {

    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal price;
    private Integer quantity;
    private Integer checked;
    private BigDecimal subTotal; // price * quantity
}