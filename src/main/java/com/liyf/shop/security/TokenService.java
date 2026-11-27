package com.liyf.shop.security;

import com.liyf.shop.common.exception.BizException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis 里的两类 token 状态：
 * <ul>
 *   <li>refresh 白名单 {@code auth:refresh:{jti}} —— 登录/刷新时写入，刷新时先删旧再发新（轮换）</li>
 *   <li>access 黑名单 {@code auth:blacklist:{jti}} —— logout 时按剩余有效期写入，让旧 access 立即失效</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    private final StringRedisTemplate redis;
    private final JwtTokenProvider tokenProvider;

    public void storeRefreshToken(String refreshToken) {
        Claims claims = tokenProvider.parseClaims(refreshToken);
        redis.opsForValue().set(refreshKey(claims.getId()), "1",
                Duration.ofSeconds(tokenProvider.getRefreshTokenSeconds()));
    }

    /** 消费 refresh：删掉旧 key。返回 false 说明已被用过/过期 → 拒绝（这就是轮换的兜底）。 */
    public void consumeRefreshToken(String jti) {
        Boolean deleted = redis.delete(refreshKey(jti));
        if (!Boolean.TRUE.equals(deleted)) {
            throw new BizException("refresh token 无效或已过期");
        }
    }

    /** logout 时按剩余有效期拉黑 access，旧 access 立即失效。 */
    public void blacklistAccessToken(String accessToken) {
        try {
            Claims claims = tokenProvider.parseClaims(accessToken);
            long remaining = tokenProvider.getRemainingSeconds(claims);
            if (remaining > 0) {
                redis.opsForValue().set(blacklistKey(claims.getId()), "1", Duration.ofSeconds(remaining));
            }
        } catch (JwtException ignore) {
            // 已过期或非法，本来就不能再用，无需拉黑
        }
    }

    /** logout 时撤销 refresh（安全版：非法/过期则忽略，不抛异常阻断登出）。 */
    public void revokeRefreshByToken(String refreshToken) {
        try {
            Claims claims = tokenProvider.parseClaims(refreshToken);
            redis.delete(refreshKey(claims.getId()));
        } catch (JwtException ignore) {
            // 已过期或非法，本来就不能再用
        }
    }

    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(redis.hasKey(blacklistKey(jti)));
    }

    private String refreshKey(String jti) {
        return "auth:refresh:" + jti;
    }

    private String blacklistKey(String jti) {
        return "auth:blacklist:" + jti;
    }
}