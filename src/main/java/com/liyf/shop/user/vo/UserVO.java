package com.liyf.shop.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户对外的安全视图：绝不包含 password。
 * 由 {@code UserConverter}（MapStruct）从实体转换而来。
 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String role;
    private LocalDateTime createTime;
}