package com.liyf.shop.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/** 更新购物车项：quantity 与 checked 均可选（传了才改）。 */
@Data
public class CartUpdateRequest {

    @Min(value = 1, message = "数量至少为 1")
    @Max(value = 999, message = "单商品最多 999 件")
    private Integer quantity;

    @Min(value = 0, message = "勾选状态非法")
    @Max(value = 1, message = "勾选状态非法")
    private Integer checked;
}