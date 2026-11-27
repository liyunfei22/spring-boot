package com.liyf.shop.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 站内通知。由订单事务事件在 AFTER_COMMIT 后异步写入。 */
@Data
@TableName("notification")
public class Notification {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;
    private String type;   // ORDER_CREATED / ORDER_PAID / ORDER_CANCELLED / ORDER_SHIPPED / ORDER_FINISHED
    private String title;
    private String content;
    private String bizNo;
    private Integer readFlag; // 1已读 0未读
    private LocalDateTime readTime;

    private LocalDateTime createTime;
}