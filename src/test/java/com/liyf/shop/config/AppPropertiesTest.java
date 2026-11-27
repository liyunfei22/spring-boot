package com.liyf.shop.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 {@code app:} 段的 kebab-case 配置能正确绑定到 AppProperties 的驼峰字段。
 * 用 ApplicationContextRunner 只装载配置绑定，不用拉起整个应用。
 */
class AppPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(EnableAppProperties.class);

    @Test
    @DisplayName("kebab-case key 绑定到驼峰字段，金额用 BigDecimal")
    void bindsKebabCaseProperties() {
        runner.withPropertyValues(
                "app.upload.dir=./data/upload",
                "app.upload.url-prefix=/uploads",
                "app.upload.max-size-mb=5",
                "app.upload.allowed-extensions=jpg,jpeg,png",
                "app.order.expire-minutes=15",
                "app.order.freight-amount=8.00",
                "app.order.free-freight-threshold=99.00",
                "app.stock.warn-threshold=10",
                "app.job.timeout-scan-fixed-delay-ms=30000",
                "app.job.timeout-scan-batch-size=200"
        ).run(ctx -> {
            AppProperties p = ctx.getBean(AppProperties.class);

            assertThat(p.getUpload().getDir()).isEqualTo("./data/upload");
            assertThat(p.getUpload().getUrlPrefix()).isEqualTo("/uploads");
            assertThat(p.getUpload().getMaxSizeMb()).isEqualTo(5);
            assertThat(p.getUpload().getAllowedExtensions()).containsExactly("jpg", "jpeg", "png");

            assertThat(p.getOrder().getExpireMinutes()).isEqualTo(15);
            assertThat(p.getOrder().getFreightAmount()).isEqualByComparingTo("8.00");
            assertThat(p.getOrder().getFreeFreightThreshold()).isEqualByComparingTo("99.00");

            assertThat(p.getStock().getWarnThreshold()).isEqualTo(10);
            assertThat(p.getJob().getTimeoutScanFixedDelayMs()).isEqualTo(30000L);
            assertThat(p.getJob().getTimeoutScanBatchSize()).isEqualTo(200);
        });
    }

    @EnableConfigurationProperties(AppProperties.class)
    static class EnableAppProperties {
    }
}