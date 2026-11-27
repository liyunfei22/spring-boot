package com.liyf.shop.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 发货入参（ADMIN）。 */
@Data
public class ShipRequest {

    @NotBlank(message = "物流单号不能为空")
    private String trackingNo;
}