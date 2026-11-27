package com.liyf.shop.product.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.liyf.shop.product.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 商品详情缓存（Cache-Aside 的读写两端都封装在这里）。
 * <ul>
 *   <li>读：未命中查库回填；空值缓存 60s 防穿透</li>
 *   <li>写：TTL 30min + 随机抖动防雪崩</li>
 *   <li>失效：先删缓存，再延迟 500ms 二次删除（延迟双删，覆盖并发读旧值）</li>
 * </ul>
 * key 统一 {@code shop:} 前缀；序列化复用注入的 ObjectMapper（与 HTTP 层一致）。
 */
@Component
@RequiredArgsConstructor
public class ProductCacheService {

    private static final String KEY_PREFIX = "shop:product:";
    private static final String NULL_MARK = "NULL";
    private static final long BASE_TTL_SECONDS = 30 * 60;     // 30min
    private static final long JITTER_SECONDS = 60;            // 随机抖动，防同一时刻集中失效
    private static final long NULL_TTL_SECONDS = 60;          // 空值缓存
    private static final long DELAY_DELETE_MILLIS = 500;      // 延迟双删

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public boolean exists(Long id) {
        return Boolean.TRUE.equals(redis.hasKey(key(id)));
    }

    /** 命中且非空标记返回 VO；空值标记或反序列化失败返回 null（调用方需配合 {@link #exists} 区分）。 */
    public ProductVO getDTO(Long id) {
        String json = redis.opsForValue().get(key(id));
        if (json == null || NULL_MARK.equals(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ProductVO.class);
        } catch (JsonProcessingException e) {
            deleteNow(id);
            return null;
        }
    }

    public void put(Long id, ProductVO vo) {
        try {
            long ttl = BASE_TTL_SECONDS + ThreadLocalRandom.current().nextLong(JITTER_SECONDS + 1);
            redis.opsForValue().set(key(id), objectMapper.writeValueAsString(vo), Duration.ofSeconds(ttl));
        } catch (JsonProcessingException e) {
            // 序列化失败就不写缓存，读路径会自然回源
        }
    }

    public void putNull(Long id) {
        redis.opsForValue().set(key(id), NULL_MARK, Duration.ofSeconds(NULL_TTL_SECONDS));
    }

    /** 写后删除 + 延迟 500ms 二次删除。 */
    public void evict(Long id) {
        deleteNow(id);
        CompletableFuture.delayedExecutor(DELAY_DELETE_MILLIS, TimeUnit.MILLISECONDS)
                .execute(() -> redis.delete(key(id)));
    }

    private void deleteNow(Long id) {
        redis.delete(key(id));
    }

    private String key(Long id) {
        return KEY_PREFIX + id;
    }
}