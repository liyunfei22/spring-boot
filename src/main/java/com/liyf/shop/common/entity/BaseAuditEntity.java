package com.liyf.shop.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 在 {@link BaseEntity} 基础上多了操作人审计字段。
 * 只有需要「谁建的/谁改的」的表（用户、商品、订单、地址、分类）继承它，其余表继承 BaseEntity。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class BaseAuditEntity extends BaseEntity {

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}