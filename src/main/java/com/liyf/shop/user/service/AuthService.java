package com.liyf.shop.user.service;

import com.liyf.shop.user.dto.LoginRequest;
import com.liyf.shop.user.dto.LoginResponse;
import com.liyf.shop.user.dto.RefreshRequest;

/** 认证流程：登录 / 刷新 / 登出。注册在 {@link UserService}。 */
public interface AuthService {

    LoginResponse login(LoginRequest request);

    LoginResponse refresh(RefreshRequest request);

    void logout(String accessToken, String refreshToken);
}