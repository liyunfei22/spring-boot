package com.liyf.shop.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 所有「有创建/更新时间」的表的基础实体：主键 + 审计时间。
 *
 * <p>注意 {@code deleted} 不放在这里——不是每张表都有逻辑删除（库存流水、状态日志这类
 * 只追加的表就没有），各实体按需自己声明。</p>
 *
 * <p>{@code createTime}/{@code updateTime} 的填充交给 {@code MyMetaObjectHandler}，
 * 数据库层的 DEFAULT 只是兜底，应用层才是主控。</p>
 */
@Data
public abstract class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}