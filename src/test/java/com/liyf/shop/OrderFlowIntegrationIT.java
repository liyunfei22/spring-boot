package com.liyf.shop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 集成测试（Testcontainers 拉真实 MySQL 8.4 / Redis 7.4）：
 * 走完整用户旅程——注册→登录→加购→下单→支付→发货→收货→通知。
 * Flyway 在容器库上自动建表 + 灌种子数据（admin 用户、商品）。
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrderFlowIntegrationIT {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379).toString());
        registry.add("management.server.port", () -> "0"); // 避免和本机 8091 冲突
    }

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> post(String path, String body, String token, String... headerPairs) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        for (int i = 0; i + 1 < headerPairs.length; i += 2) {
            headers.set(headerPairs[i], headerPairs[i + 1]);
        }
        ResponseEntity<Map> resp = rest.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);
        return resp.getBody();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        ResponseEntity<Map> resp = rest.exchange(url(path), HttpMethod.GET, new HttpEntity<>(headers), Map.class);
        return resp.getBody();
    }

    @Test
    @DisplayName("注册→登录→加购→幂等下单→支付→发货→收货→通知 全链路")
    void fullOrderJourney() {
        String uname = "it" + UUID.randomUUID().toString().substring(0, 8);

        // 1. 注册 + 登录
        Map<String, Object> reg = post("/api/v1/auth/register",
                "{\"username\":\"" + uname + "\",\"password\":\"123456\",\"nickname\":\"集成测试\"}", null);
        assertThat(reg.get("code")).isEqualTo(0);

        Map<String, Object> login = post("/api/v1/auth/login",
                "{\"username\":\"" + uname + "\",\"password\":\"123456\"}", null);
        Map<String, Object> loginData = (Map<String, Object>) login.get("data");
        String userToken = (String) loginData.get("accessToken");
        assertThat(userToken).isNotBlank();

        // 2. 加购 1001
        Map<String, Object> add = post("/api/v1/carts", "{\"productId\":1001,\"quantity\":1}", userToken);
        assertThat(add.get("code")).isEqualTo(0);

        // 3. 领幂等 token 并下单
        Map<String, Object> idem = get("/api/v1/orders/idempotency-token", userToken);
        String idemKey = (String) idem.get("data");
        String orderBody = "{\"receiver\":\"张三\",\"receiverPhone\":\"13900001111\",\"receiverAddress\":\"北京市\"}";

        Map<String, Object> create1 = post("/api/v1/orders", orderBody, userToken, "Idempotency-Key", idemKey);
        assertThat(create1.get("code")).isEqualTo(0);
        String orderNo = (String) create1.get("data");
        assertThat(orderNo).isNotBlank();

        // 同幂等键重复下单 → 返回同 orderNo
        Map<String, Object> create2 = post("/api/v1/orders", orderBody, userToken, "Idempotency-Key", idemKey);
        assertThat(create2.get("code")).isEqualTo(0);
        assertThat(create2.get("data")).isEqualTo(orderNo);

        // 4. 支付 + 重复支付
        assertThat(post("/api/v1/orders/" + orderNo + "/pay", "{}", userToken).get("code")).isEqualTo(0);
        assertThat(post("/api/v1/orders/" + orderNo + "/pay", "{}", userToken).get("code")).isEqualTo(0);

        // 5. 管理员发货
        Map<String, Object> adminLogin = post("/api/v1/auth/login",
                "{\"username\":\"admin\",\"password\":\"123456\"}", null);
        String adminToken = (String) ((Map<String, Object>) adminLogin.get("data")).get("accessToken");
        assertThat(post("/api/v1/admin/orders/" + orderNo + "/ship",
                "{\"trackingNo\":\"SF123\"}", adminToken).get("code")).isEqualTo(0);

        // 6. 买家收货
        assertThat(post("/api/v1/orders/" + orderNo + "/receive", null, userToken).get("code")).isEqualTo(0);

        // 7. 详情：快照 + 状态日志完整
        Map<String, Object> detail = get("/api/v1/orders/" + orderNo, userToken);
        Map<String, Object> detailData = (Map<String, Object>) detail.get("data");
        assertThat(detailData.get("statusDesc")).isEqualTo("已完成");
        List<Object> items = (List<Object>) detailData.get("items");
        List<Object> logs = (List<Object>) detailData.get("statusLogs");
        assertThat(items).hasSize(1);
        assertThat(logs).hasSizeGreaterThanOrEqualTo(4); // None→0→10→20→30

        // 8. 站内通知已异步生成
        Map<String, Object> notice = get("/api/v1/notifications?limit=20", userToken);
        List<Object> notices = (List<Object>) notice.get("data");
        assertThat(notices).isNotEmpty();
    }
}