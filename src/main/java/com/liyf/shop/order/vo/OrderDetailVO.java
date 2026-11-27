package com.liyf.shop.order.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** 订单详情视图：订单信息 + 商品快照明细 + 状态流转日志。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderDetailVO extends OrderVO {

    private List<OrderItemVO> items;
    private List<OrderStatusLogVO> statusLogs;
}