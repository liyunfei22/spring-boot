package com.liyf.shop.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付记录（一单一条；uk_order_no 挡住重复回调）。channel 默认 MOCK，
 * 表结构按真实支付网关预留：trade_no / callback_raw（JSON）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("payment_record")
public class PaymentRecord extends BaseEntity {

    private String orderNo;
    private String channel;
    private String tradeNo;
    private BigDecimal amount;
    /** 0处理中 1成功 2失败 3已退款 */
    private Integer status;
    private String idempotentKey;
    private String callbackRaw;
    private LocalDateTime payTime;
}