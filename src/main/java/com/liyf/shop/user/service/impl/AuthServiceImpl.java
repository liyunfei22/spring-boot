package com.liyf.shop.user.service.impl;

import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.security.JwtTokenProvider;
import com.liyf.shop.security.LoginFailService;
import com.liyf.shop.security.SecurityUser;
import com.liyf.shop.security.TokenService;
import com.liyf.shop.security.UserDetailsServiceImpl;
import com.liyf.shop.user.converter.UserConverter;
import com.liyf.shop.user.dto.LoginRequest;
import com.liyf.shop.user.dto.LoginResponse;
import com.liyf.shop.user.dto.RefreshRequest;
import com.liyf.shop.user.service.AuthService;
import com.liyf.shop.user.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsServiceImpl userDetailsService;
    private final UserService userService;
    private final UserConverter userConverter;
    private final JwtTokenProvider tokenProvider;
    private final TokenService tokenService;
    private final LoginFailService loginFailService;

    @Override
    public LoginResponse login(LoginRequest request) {
        loginFailService.checkLocked(request.getUsername());

        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (AuthenticationException e) {
            loginFailService.recordFailure(request.getUsername());
            throw new BizException("用户名或密码错误");
        }
        loginFailService.clear(request.getUsername());

        SecurityUser principal = (SecurityUser) auth.getPrincipal();
        return issueTokens(principal.getUserId());
    }

    @Override
    public LoginResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = tokenProvider.parseClaims(request.getRefreshToken());
        } catch (JwtException e) {
            throw new BizException("refresh token 无效或已过期");
        }
        if (!tokenProvider.isRefreshToken(claims)) {
            throw new BizException("令牌类型错误");
        }
        // 轮换：先删旧 refresh，旧 token 从此失效；被重放第二次会在这里抛异常
        tokenService.consumeRefreshToken(claims.getId());
        Long userId = tokenProvider.getUserId(claims);
        return issueTokens(userId);
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        if (accessToken != null) {
            tokenService.blacklistAccessToken(accessToken);
        }
        if (refreshToken != null) {
            tokenService.revokeRefreshByToken(refreshToken);
        }
    }

    private LoginResponse issueTokens(Long userId) {
        SecurityUser principal = userDetailsService.loadById(userId);

        String accessToken = tokenProvider.generateAccessToken(principal);
        String refreshToken = tokenProvider.generateRefreshToken(userId);
        tokenService.storeRefreshToken(refreshToken);

        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTokenType("Bearer");
        response.setExpiresIn(tokenProvider.getAccessTokenSeconds());
        response.setUser(userConverter.toVO(userService.getById(userId)));
        return response;
    }
}