package com.liyf.shop.security;

import com.liyf.shop.common.context.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 每请求解析 Authorization 头里的 access token，验证通过后写入两个上下文：
 * <ul>
 *   <li>SecurityContext —— 供 Spring Security 的授权决策用</li>
 *   <li>{@link UserContext} —— 供业务代码拿当前用户 id（M1 留的钩子）</li>
 * </ul>
 * 失败时静默当作未认证，交给后面的 AuthorizationFilter 决定 401/403。
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider tokenProvider;
    private final TokenService tokenService;
    private final UserDetailsServiceImpl userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String token = resolveToken(request);
            if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                authenticate(request, token);
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear(); // 线程复用不留脏数据
        }
    }

    private void authenticate(HttpServletRequest request, String token) {
        try {
            Claims claims = tokenProvider.parseClaims(token);
            if (!tokenProvider.isAccessToken(claims) || tokenService.isBlacklisted(claims.getId())) {
                return;
            }
            Long userId = tokenProvider.getUserId(claims);
            SecurityUser principal = userDetailsService.loadById(userId); // 重新加载，反映最新角色/禁用状态
            if (!principal.isEnabled()) {
                return;
            }
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
            UserContext.set(userId);
        } catch (JwtException | AuthenticationException | IllegalArgumentException e) {
            // 非法/过期/用户不存在/已删除 → 视为未认证
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}