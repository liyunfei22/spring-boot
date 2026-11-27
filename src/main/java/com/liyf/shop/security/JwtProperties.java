package com.liyf.shop.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** JWT 配置，绑定 {@code jwt:} 前缀（见 application.yml）。 */
@Data
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** HS256 密钥，至少 32 字节（256 bit）。学习项目默认写 yml，生产用环境变量注入 */
    private String secret;

    private long accessTokenMinutes = 30;
    private long refreshTokenDays = 7;
}