package com.liyf.shop.user.dto;

import com.liyf.shop.user.vo.UserVO;
import lombok.Data;

/** 登录/刷新成功后的返回：双 token + 用户信息。 */
@Data
public class LoginResponse {

    private String accessToken;
    private String refreshToken;

    /** 固定 "Bearer"，前端拼 Authorization 头用 */
    private String tokenType;

    /** access token 有效期（秒） */
    private long expiresIn;

    private UserVO user;
}