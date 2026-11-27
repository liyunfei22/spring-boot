package com.liyf.shop.product.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseAuditEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 商品分类（两级树，parent_id 自关联）。对应 product_category 表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_category")
public class ProductCategory extends BaseAuditEntity {

    /** 父分类 id，0 = 一级分类 */
    private Long parentId;
    private String name;
    /** 层级：1 / 2 */
    private Integer level;
    /** 排序值，越小越靠前 */
    private Integer sort;
    private String icon;
    /** 状态：1 启用 0 停用 */
    private Integer status;

    @TableLogic
    private Integer deleted;
}