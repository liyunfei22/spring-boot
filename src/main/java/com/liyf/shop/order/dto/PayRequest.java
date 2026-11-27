package com.liyf.shop.order.dto;

import lombok.Data;

/** mock 支付入参。channel 可选，默认 MOCK。 */
@Data
public class PayRequest {

    private String channel = "MOCK";
}