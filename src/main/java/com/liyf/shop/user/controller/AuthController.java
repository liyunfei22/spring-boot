package com.liyf.shop.user.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.user.dto.LoginRequest;
import com.liyf.shop.user.dto.LoginResponse;
import com.liyf.shop.user.dto.RefreshRequest;
import com.liyf.shop.user.dto.RegisterRequest;
import com.liyf.shop.user.service.AuthService;
import com.liyf.shop.user.service.UserService;
import com.liyf.shop.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "10-认证", description = "注册 / 登录 / 刷新 / 登出")
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "注册")
    public R<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return R.ok(userService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "登录（返回 access+refresh 双 token）")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "用 refresh 换新双 token（旧 refresh 立即失效）")
    public R<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return R.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "登出（拉黑当前 access，使旧 access 立即失效）")
    public R<Void> logout(HttpServletRequest request,
                          @RequestBody(required = false) RefreshRequest body) {
        String header = request.getHeader("Authorization");
        String accessToken = (header != null && header.startsWith("Bearer "))
                ? header.substring("Bearer ".length()) : null;
        String refreshToken = body != null ? body.getRefreshToken() : null;
        authService.logout(accessToken, refreshToken);
        return R.ok();
    }
}