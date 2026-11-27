package com.liyf.shop.common.controller;

import com.liyf.shop.common.api.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * M0 冒烟探针：一次请求把「Web 层 → MySQL(Flyway 已建表) → Redis」三条链路全部打通。
 *
 * <p>这是验收 M0 的核心接口。M1 起返回值统一包成 {@link R}（code/message/data/traceId）。</p>
 *
 * <p>注意：这里用 JdbcTemplate 而不是 MyBatis-Plus，因为此刻还没有任何 Entity/Mapper。
 * JdbcTemplate 由 spring-boot-starter-jdbc（随 mybatis-plus starter 传递进来）自动装配。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "00-健康探针", description = "M0 骨架验收用")
public class PingController {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    @GetMapping("/ping")
    @Operation(summary = "ping", description = "校验数据库连通性、Flyway 迁移结果、Redis 读写")
    public R<Map<String, Object>> ping() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app", "shop");
        body.put("milestone", "M0");
        body.put("time", LocalDateTime.now().toString());

        // ---------- MySQL：确认 Flyway 跑过、表齐全、种子数据在 ----------
        Map<String, Object> db = new LinkedHashMap<>();
        try {
            List<String> tables = jdbcTemplate.queryForList(
                    "SELECT table_name FROM information_schema.tables "
                            + "WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' ORDER BY table_name",
                    String.class);
            Integer applied = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1", Integer.class);
            Integer products = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product", Integer.class);
            Integer stocks = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product_stock", Integer.class);

            db.put("ok", true);
            db.put("database", jdbcTemplate.queryForObject("SELECT DATABASE()", String.class));
            db.put("flywayAppliedScripts", applied);
            db.put("tableCount", tables.size());
            db.put("tables", tables);
            db.put("productCount", products);
            db.put("stockCount", stocks);
        } catch (Exception e) {
            // 探针接口不许抛异常：把失败原因如实暴露出来才好排查
            log.warn("ping 检查 MySQL 失败", e);
            db.put("ok", false);
            db.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        body.put("mysql", db);

        // ---------- Redis：写一个带 TTL 的键再读回来 ----------
        Map<String, Object> cache = new LinkedHashMap<>();
        try {
            String key = "shop:ping:probe";
            String value = "pong-" + System.currentTimeMillis();
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(30));
            String read = redisTemplate.opsForValue().get(key);
            Long ttl = redisTemplate.getExpire(key, java.util.concurrent.TimeUnit.SECONDS);

            cache.put("ok", value.equals(read));
            cache.put("written", value);
            cache.put("read", read);
            cache.put("ttlSeconds", ttl);
        } catch (Exception e) {
            log.warn("ping 检查 Redis 失败", e);
            cache.put("ok", false);
            cache.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        body.put("redis", cache);

        boolean allOk = Boolean.TRUE.equals(db.get("ok")) && Boolean.TRUE.equals(cache.get("ok"));
        body.put("status", allOk ? "UP" : "DEGRADED");
        return R.ok(body);
    }
}
