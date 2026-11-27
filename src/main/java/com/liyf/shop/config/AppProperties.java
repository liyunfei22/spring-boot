package com.liyf.shop.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * 业务自定义配置的类型安全载体，对应 application.yml 里的 {@code app:} 前缀。
 *
 * <p>用 {@link ConfigurationProperties} 绑定，比散落 {@code @Value("${app...}")} 好在：
 * 一处定义、IDE 有补全、typo 启动即报错，还能自带默认值。kebab-case 的 key 会自动映射到驼峰字段。</p>
 *
 * <p>各业务模块要读配置就注入它，别再每个地方去拼字符串读 Environment。</p>
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Upload upload = new Upload();
    private final Order order = new Order();
    private final Stock stock = new Stock();
    private final Job job = new Job();

    @Data
    public static class Upload {
        /** 本地文件存储根目录 */
        private String dir;
        /** 对外暴露的 URL 前缀 */
        private String urlPrefix;
        /** 单文件大小上限（MB） */
        private int maxSizeMb;
        /** 允许的上传扩展名 */
        private List<String> allowedExtensions;
    }

    @Data
    public static class Order {
        /** 下单后多久未支付自动关单（分钟） */
        private int expireMinutes;
        /** 固定运费 */
        private BigDecimal freightAmount;
        /** 免运费门槛 */
        private BigDecimal freeFreightThreshold;
    }

    @Data
    public static class Stock {
        /** 库存预警阈值 */
        private int warnThreshold;
    }

    @Data
    public static class Job {
        /** 超时关单扫描间隔（毫秒） */
        private long timeoutScanFixedDelayMs;
        /** 单批扫描/取消的单数 */
        private int timeoutScanBatchSize;
    }
}