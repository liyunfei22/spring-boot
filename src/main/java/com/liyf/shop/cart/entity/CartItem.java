package com.liyf.shop.cart.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 购物车项。uk_user_product 保证同一用户同一商品只有一行（加购走“存在则累加”）。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cart_item")
public class CartItem extends BaseEntity {

    private Long userId;
    private Long productId;
    private Integer quantity;
    /** 是否勾选结算：1 是 0 否 */
    private Integer checked;
}