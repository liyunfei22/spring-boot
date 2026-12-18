package com.liyf.shop.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * springdoc-openapi 配置。
 *
 * <p>访问入口：
 * <ul>
 *   <li>UI:      http://localhost:8080/swagger-ui.html</li>
 *   <li>JSON:    http://localhost:8080/v3/api-docs</li>
 * </ul>
 *
 * <p>M2 加安全时，这里会再补一个 {@code SecurityScheme(HTTP bearer JWT)}，
 * 让 Swagger UI 上出现 "Authorize" 按钮，可以直接带 token 调试受保护接口。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI shopOpenApi() {
        return new OpenAPI().info(new Info()
                .title("shop — 单体电商下单 API")
                .description("""
                        现代 Spring Boot Web 工程实战（学习项目）。

                        里程碑：M0 骨架 → M1 横切地基 → M2 鉴权 → M3 商品与缓存
                        → M4 购物车与下单 → M5 定时任务与可观测 → M6 测试与交付。

                        统一前缀 `/api/v1`；管理端点单独跑在 8091 端口。
                        """)
                .version("0.0.1-SNAPSHOT (M0)")
                .contact(new Contact().name("liyf"))
                .license(new License().name("For learning only")));
    }
}
