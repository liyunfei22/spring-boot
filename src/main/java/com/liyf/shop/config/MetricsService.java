package com.liyf.shop.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** 业务指标。Micrometer 注册，Prometheus 在 8091 端口暴露。 */
@Component
public class MetricsService {

    private final Counter orderCreated;

    public MetricsService(MeterRegistry registry) {
        // 注意：Micrometer 的 Prometheus 命名约定会剥离 name 里的 _created 后缀，
        // 所以这里虽叫 shop_order_created_total，实际暴露为 shop_order_total（以 /actuator/prometheus 为准）
        this.orderCreated = Counter.builder("shop_order_created_total")
                .description("订单创建总量")
                .register(registry);
    }

    public void recordOrderCreated() {
        orderCreated.increment();
    }
}