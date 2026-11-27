package com.liyf.shop.security;

import com.liyf.shop.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 登录失败锁定：用 Redis 计数，连续 {@value #MAX_FAILS} 次错密后锁 {@value #LOCK_MINUTES} 分钟。
 * 成功登录后清零；键有效期到了自动解锁，无需额外 job。
 */
@Service
@RequiredArgsConstructor
public class LoginFailService {

    private static final int MAX_FAILS = 5;
    private static final int LOCK_MINUTES = 10;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(LOCK_MINUTES);

    private final StringRedisTemplate redis;

    public void checkLocked(String username) {
        String v = redis.opsForValue().get(key(username));
        if (v != null && Integer.parseInt(v) >= MAX_FAILS) {
            throw new BizException("连续失败次数过多，账号已锁定 10 分钟，请稍后再试");
        }
    }

    public void recordFailure(String username) {
        Long count = redis.opsForValue().increment(key(username));
        if (count != null && count == 1) {
            redis.expire(key(username), LOCK_DURATION);      // 首次失败起算一个 10 分钟窗口
        } else if (count != null && count >= MAX_FAILS) {
            redis.expire(key(username), LOCK_DURATION);      // 达阈值起，保证锁定满 10 分钟
        }
    }

    public void clear(String username) {
        redis.delete(key(username));
    }

    private String key(String username) {
        return "auth:fail:" + username;
    }
}