package com.liyf.shop.security;

import com.liyf.shop.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** JWT 生成/解析/篡改检测，纯内存，验证双 token 的 typ 区分与签名校验。 */
class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("unit-test-secret-key-for-hs256-token-signing-1234567890");
        props.setAccessTokenMinutes(30);
        props.setRefreshTokenDays(7);
        tokenProvider = new JwtTokenProvider(props);
    }

    private SecurityUser adminUser() {
        User u = new User();
        u.setId(1L);
        u.setUsername("admin");
        u.setPassword("irrelevant");
        u.setRole("ADMIN");
        u.setStatus(1);
        return new SecurityUser(u);
    }

    @Test
    @DisplayName("access/refresh 能生成并解析出正确声明")
    void generateAndParseTokens() {
        SecurityUser u = adminUser();
        String access = tokenProvider.generateAccessToken(u);
        String refresh = tokenProvider.generateRefreshToken(u.getUserId());

        Claims ac = tokenProvider.parseClaims(access);
        assertThat(tokenProvider.isAccessToken(ac)).isTrue();
        assertThat(tokenProvider.isRefreshToken(ac)).isFalse();
        assertThat(tokenProvider.getUserId(ac)).isEqualTo(1L);
        assertThat(ac.getId()).isNotBlank();

        Claims rc = tokenProvider.parseClaims(refresh);
        assertThat(tokenProvider.isRefreshToken(rc)).isTrue();
        assertThat(tokenProvider.isAccessToken(rc)).isFalse();
        assertThat(tokenProvider.getUserId(rc)).isEqualTo(1L);
    }

    @Test
    @DisplayName("篡改后的 token 解析抛 JwtException")
    void tamperedTokenThrows() {
        String access = tokenProvider.generateAccessToken(adminUser());
        String tampered = access.substring(0, access.length() - 4) + "xxxx";
        assertThatThrownBy(() -> tokenProvider.parseClaims(tampered))
                .isInstanceOf(JwtException.class);
    }
}