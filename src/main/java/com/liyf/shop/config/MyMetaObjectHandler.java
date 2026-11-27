package com.liyf.shop.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.liyf.shop.common.context.UserContext;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 字段自动填充：INSERT/UPDATE 时给审计字段补值。
 *
 * <p>前后端都别手填 {@code createTime}/{@code updateTime}/{@code createBy}/{@code updateBy}，
 * 统一在这里处理，避免「忘了填 → 靠数据库默认值」和「各写各的」两种不一致。</p>
 *
 * <p>createBy/updateBy 现在读 {@link UserContext}（M1 恒为空 → 填 0 标记「系统」）；
 * M2 接入登录后会自动变成真实用户 id，无需改这里的代码。</p>
 *
 * <p>刻意不用 {@code strictInsertFill}：它会经 {@code findTableInfo} 反查实体要注册过
 * {@code @TableName}，把填充分散到对 TableInfo 的依赖上；这里用「仅当字段为空才填」的
 * {@code setFieldValByName} 语义，效果一致且能脱离 Spring/DB 单测。</p>
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        Long operator = currentOperator();

        fillIfAbsent(metaObject, "createTime", now);
        fillIfAbsent(metaObject, "updateTime", now);
        fillIfAbsent(metaObject, "createBy", operator);
        fillIfAbsent(metaObject, "updateBy", operator);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // update_time / update_by 每次更新都要刷新，不能只在 null 时填
        setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        setFieldValByName("updateBy", currentOperator(), metaObject);
    }

    private void fillIfAbsent(MetaObject metaObject, String fieldName, Object value) {
        if (getFieldValByName(fieldName, metaObject) == null) {
            setFieldValByName(fieldName, value, metaObject);
        }
    }

    private Long currentOperator() {
        Long userId = UserContext.getId();
        return userId != null ? userId : 0L;
    }
}