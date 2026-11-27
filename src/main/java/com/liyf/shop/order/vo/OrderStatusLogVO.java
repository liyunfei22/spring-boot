package com.liyf.shop.order.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 状态流转日志视图。 */
@Data
public class OrderStatusLogVO {

    private Integer fromStatus;
    private Integer toStatus;
    private String operator;
    private String remark;
    private LocalDateTime createTime;
}