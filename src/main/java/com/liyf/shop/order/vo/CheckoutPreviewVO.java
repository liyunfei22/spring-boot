package com.liyf.shop.order.vo;

import com.liyf.shop.cart.vo.CartItemVO;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 结算预览：勾选的购物车项 + 金额明细。 */
@Data
public class CheckoutPreviewVO {

    private List<CartItemVO> items;
    private BigDecimal totalAmount;
    private BigDecimal freightAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
}