package com.liyf.shop.order.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseAuditEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单主表。金额快照 + 收货地址快照 + 幂等键 + 状态机 + 乐观锁 version。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("orders")
public class Order extends BaseAuditEntity {

    private String orderNo;
    private Long userId;

    private BigDecimal totalAmount;   // 商品总额快照
    private BigDecimal freightAmount; // 运费
    private BigDecimal discountAmount;// 优惠（本项目恒 0）
    private BigDecimal payAmount;     // 应付 = 总额 + 运费 - 优惠

    private Integer status;           // 0待付款 10已付款 20已发货 30已完成 40已取消 50已退款
    private String receiver;
    private String receiverPhone;
    private String receiverAddress;   // 地址全文快照
    private String remark;
    private String trackingNo;
    private String idempotentKey;     // 下单幂等键

    private LocalDateTime expireTime; // 支付截止（M5 job 扫超时）
    private LocalDateTime payTime;
    private LocalDateTime deliverTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;

    private Integer version;

    @TableLogic
    private Integer deleted;
}