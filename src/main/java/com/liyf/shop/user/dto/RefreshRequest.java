package com.liyf.shop.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 刷新 token 入参。 */
@Data
public class RefreshRequest {

    @NotBlank(message = "refreshToken 不能为空")
    private String refreshToken;
}