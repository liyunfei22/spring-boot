package com.liyf.shop.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 订单状态流转日志：状态机每次变更留痕，是排查纠纷的证据链。只追加。 */
@Data
@TableName("order_status_log")
public class OrderStatusLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;
    private Integer fromStatus;
    private Integer toStatus;
    private String operator;
    private String remark;

    private LocalDateTime createTime;
}