package com.liyf.shop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M0 冒烟测试：不启动 Spring 容器（容器测试要等 M6 用 Testcontainers 拉起真实 MySQL/Redis），
 * 只验证"工具链 + 静态资产契约"，几毫秒跑完，适合每次提交都跑。
 *
 * <p>为什么值得写这种看似简单的测试：
 * <ul>
 *   <li>验证 JDK 版本 —— 本机同时存在 JDK 27，防止有人用错 JDK 编译</li>
 *   <li>验证 Flyway 脚本在 classpath 上且命名合规 —— 脚本放错目录是"表怎么没建"的头号原因</li>
 *   <li>把"13 张表"变成可执行契约 —— 以后加表忘了写进 V 脚本，这里会红</li>
 * </ul>
 */
class SmokeTest {

    private static final Pattern CREATE_TABLE = Pattern.compile("(?i)CREATE\\s+TABLE\\s+(\\w+)");

    @Test
    @DisplayName("运行在 JDK 21 及以上")
    void shouldRunOnJdk21OrAbove() {
        assertThat(Runtime.version().feature())
                .as("项目基线是 JDK 21（maven.compiler.release=21），当前 JDK 版本不符")
                .isGreaterThanOrEqualTo(21);
    }

    @Test
    @DisplayName("Flyway 脚本存在且命名符合 V{n}__{desc}.sql 规范")
    void flywayScriptsShouldBeWellNamed() throws IOException {
        for (String script : new String[]{"db/migration/V1__init.sql", "db/migration/V2__seed.sql"}) {
            ClassPathResource resource = new ClassPathResource(script);
            assertThat(resource.exists()).as("缺少迁移脚本 %s", script).isTrue();
            assertThat(resource.getFilename()).matches("V\\d+__.+\\.sql");
        }
    }

    @Test
    @DisplayName("V1__init.sql 建满 13 张表，且每张表都有 COMMENT")
    void initScriptShouldCreateAllTables() throws IOException {
        String sql = new ClassPathResource("db/migration/V1__init.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        Matcher matcher = CREATE_TABLE.matcher(sql);
        int count = 0;
        while (matcher.find()) {
            count++;
        }

        assertThat(count).as("V1 应建 13 张表").isEqualTo(13);
        assertThat(sql).contains("shop_user", "product_stock", "orders", "order_item",
                "stock_log", "payment_record", "notification", "idempotent_record");
        // 每张表都应带表注释：统计 ") ENGINE = InnoDB ... COMMENT =" 出现次数
        assertThat(sql.split("(?i)COMMENT\\s*=\\s*'")).hasSizeGreaterThanOrEqualTo(14);
    }

    @Test
    @DisplayName("关键索引就位（超时关单 job 与我的订单页依赖它们）")
    void criticalIndexesShouldExist() throws IOException {
        String sql = new ClassPathResource("db/migration/V1__init.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(sql).contains("idx_status_expire");    // job 扫超时单
        assertThat(sql).contains("idx_user_status_time"); // 我的订单分页
        assertThat(sql).contains("uk_order_no");          // 订单号幂等
        assertThat(sql).contains("uk_idempotent");        // 下单幂等键兜底
    }
}
