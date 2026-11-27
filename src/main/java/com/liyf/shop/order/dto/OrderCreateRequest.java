package com.liyf.shop.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** 下单入参（从当前用户勾选的购物车项下单）。 */
@Data
public class OrderCreateRequest {

    @NotBlank(message = "收货人不能为空")
    private String receiver;

    @NotBlank(message = "收货电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "收货电话格式不正确")
    private String receiverPhone;

    @NotBlank(message = "收货地址不能为空")
    private String receiverAddress;

    private String remark;
}