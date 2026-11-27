package com.liyf.shop.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * 下单幂等：领 token → SETNX 原子占用 → 回写 orderNo。
 * Redis 为主（idem:order:{userId}:{token}，TTL 5min），DB 的 orders.uk_idempotent 兜底。
 */
@Component
@RequiredArgsConstructor
public class IdempotencyService {

    public static final String PENDING = "PENDING";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redis;

    public String issueToken(Long userId) {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 原子占用：返回 true 表示本请求是首个，可以执行业务。 */
    public boolean tryBegin(Long userId, String token) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key(userId, token), PENDING, TTL));
    }

    /** 已存在时读取当前值：orderNo（首次结果）或 PENDING（处理中）或 null。 */
    public String lookup(Long userId, String token) {
        return redis.opsForValue().get(key(userId, token));
    }

    public void complete(Long userId, String token, String orderNo) {
        redis.opsForValue().set(key(userId, token), orderNo, TTL);
    }

    /** 业务失败时释放占用，允许客户端重试。 */
    public void reset(Long userId, String token) {
        redis.delete(key(userId, token));
    }

    private String key(Long userId, String token) {
        return "idem:order:" + userId + ":" + token;
    }
}