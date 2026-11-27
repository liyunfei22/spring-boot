package com.liyf.shop.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存变更流水（只追加，永不 UPDATE/DELETE）：对账与排查的唯一真相来源。
 * 对应 stock_log 表。注意它没有 update_time / deleted / create_by，所以不继承 BaseEntity。
 */
@Data
@TableName("stock_log")
public class StockLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long productId;
    private String orderNo;
    /** LOCK / UNLOCK / DEDUCT / IN */
    private String changeType;
    private Integer changeNum;
    private Integer beforeStock;
    private Integer afterStock;
    private Integer beforeFrozen;
    private Integer afterFrozen;
    private String operator;

    private LocalDateTime createTime;
}