package com.liyf.shop.product.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseAuditEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 商品（SPU 简化版：一个 product 就是一个可卖单元）。对应 product 表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product")
public class Product extends BaseAuditEntity {

    private Long categoryId;
    /** 业务唯一键 */
    private String productCode;
    private String name;
    private String subtitle;
    private String mainImage;
    /** 详情（富文本） */
    private String detail;
    private BigDecimal price;
    /** 状态：1 上架 0 下架 */
    private Integer status;
    /** 累计销量（M4 支付成功后累加） */
    private Integer sales;

    @TableLogic
    private Integer deleted;
}