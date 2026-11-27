package com.liyf.shop.config;

import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.common.entity.BaseAuditEntity;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 M1 验收第三条：create_time/update_time/create_by/update_by 自动填充。
 * 直接对 MetaObject 触发 insertFill/updateFill，无需数据库也能证明填充逻辑正确。
 */
class MyMetaObjectHandlerTest {

    private final MyMetaObjectHandler handler = new MyMetaObjectHandler();

    @Test
    @DisplayName("insertFill 补齐时间与操作人（未登录补 0=系统）")
    void insertFillFillsTimesAndOperator() {
        TestEntity e = new TestEntity();
        MetaObject mo = SystemMetaObject.forObject(e);

        handler.insertFill(mo);

        assertThat(e.getCreateTime()).isNotNull();
        assertThat(e.getUpdateTime()).isNotNull();
        assertThat(e.getCreateBy()).isEqualTo(0L);
        assertThat(e.getUpdateBy()).isEqualTo(0L);
    }

    @Test
    @DisplayName("updateFill 只更新 update_time/update_by")
    void updateFillOnlyFillsUpdateFields() {
        TestEntity e = new TestEntity();
        MetaObject mo = SystemMetaObject.forObject(e);

        handler.updateFill(mo);

        assertThat(e.getUpdateTime()).isNotNull();
        assertThat(e.getUpdateBy()).isEqualTo(0L);
        assertThat(e.getCreateTime()).isNull(); // 不 insert 就不填 create 系列
        assertThat(e.getCreateBy()).isNull();
    }

    @Test
    @DisplayName("有登录用户时，操作人取 UserContext 的真实 id")
    void insertFillUsesUserContextWhenLoggedIn() {
        UserContext.set(123L);
        try {
            TestEntity e = new TestEntity();
            MetaObject mo = SystemMetaObject.forObject(e);

            handler.insertFill(mo);

            assertThat(e.getCreateBy()).isEqualTo(123L);
            assertThat(e.getUpdateBy()).isEqualTo(123L);
        } finally {
            UserContext.clear();
        }
    }

    /** 未登录时的当前用户探针，验证 UserContext 清干净了且不影响后续 */
    @Test
    @DisplayName("没有登录用户时 UserContext 返回 null")
    void userContextIsEmptyByDefault() {
        assertThat(UserContext.getId()).isNull();
    }

    static class TestEntity extends BaseAuditEntity {
    }
}