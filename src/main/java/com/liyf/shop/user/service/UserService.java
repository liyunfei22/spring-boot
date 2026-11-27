package com.liyf.shop.user.service;

import com.liyf.shop.user.dto.RegisterRequest;
import com.liyf.shop.user.entity.User;
import com.liyf.shop.user.vo.UserVO;

/** 用户数据相关写操作（注册、查询、头像）。认证流程在 {@link AuthService}。 */
public interface UserService {

    UserVO register(RegisterRequest request);

    User getById(Long userId);

    UserVO getCurrentUserVO(Long userId);

    void updateAvatar(Long userId, String avatarUrl);
}