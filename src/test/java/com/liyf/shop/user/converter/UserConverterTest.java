package com.liyf.shop.user.converter;

import com.liyf.shop.user.entity.User;
import com.liyf.shop.user.vo.UserVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** MapStruct 生成的 UserConverterImpl 直接实例化验证：字段映射正确，且 VO 天然不含 password。 */
class UserConverterTest {

    private final UserConverter converter = new UserConverterImpl();

    @Test
    @DisplayName("实体转 VO：字段一一对应")
    void toVoMapsFields() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setPassword("$2a$10$should-never-leak");
        user.setNickname("爱丽丝");
        user.setRole("USER");
        user.setCreateTime(LocalDateTime.of(2026, 1, 1, 0, 0));

        UserVO vo = converter.toVO(user);

        assertThat(vo.getId()).isEqualTo(1L);
        assertThat(vo.getUsername()).isEqualTo("alice");
        assertThat(vo.getNickname()).isEqualTo("爱丽丝");
        assertThat(vo.getRole()).isEqualTo("USER");
        assertThat(vo.getCreateTime()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
    }
}