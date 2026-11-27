package com.liyf.shop.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品库存（与商品拆表：热点行隔离）。对应 product_stock 表。
 * 只追加流水做对账真相来源，本表只存当前快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_stock")
public class ProductStock extends BaseEntity {

    private Long productId;
    /** 实物库存总量 */
    private Integer stock;
    /** 已锁定量（下单未支付），可售 = stock - frozen_stock */
    private Integer frozenStock;
    private Integer warnThreshold;
    /** 乐观锁版本号（M4 下单时用 @Version） */
    private Integer version;
}