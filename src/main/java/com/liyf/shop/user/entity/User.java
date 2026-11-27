package com.liyf.shop.user.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.liyf.shop.common.entity.BaseAuditEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户，对应 shop_user 表。
 *
 * <p>role 是字符串（USER/ADMIN），权限码由 {@link com.liyf.shop.security.RoleType} 做静态映射；
 * 刻意不做五表 RBAC——那套已在同机 java_admin 练过，本项目只保留「角色→权限码」这一层。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("shop_user")
public class User extends BaseAuditEntity {

    private String username;

    /** BCrypt 密文，永不存明文 */
    private String password;

    private String nickname;
    private String phone;
    private String avatarUrl;

    /** 角色：USER / ADMIN */
    private String role;

    /** 状态：1 正常 0 禁用 */
    private Integer status;

    private String remark;

    /** 逻辑删除（用户表有，所以这里声明；只追加的表没有这个字段就不继承它） */
    @TableLogic
    private Integer deleted;
}