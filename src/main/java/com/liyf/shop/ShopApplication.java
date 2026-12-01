package com.liyf.shop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 应用入口。
 *
 * <p>几个刻意的设计决定：
 * <ul>
 *   <li>{@code @SpringBootApplication} = 配置类 + 组件扫描 + 自动装配三合一，
 *       扫描范围默认是"本类所在包及其子包"，所以所有代码必须放在 com.liyf.shop 下，
 *       否则会出现"Bean 明明写了却注入不到"的经典问题。</li>
 *   <li>{@code @MapperScan} 集中声明 Mapper 接口位置，省掉在每个 Mapper 上写 {@code @Mapper}。
 *       通配 {@code **} 让后续按业务模块分包（order/mapper、product/mapper…）时不用再改配置。</li>
 *   <li>M0 阶段还没加 {@code @EnableScheduling} / {@code @EnableAsync}，
 *       等到 M4/M5 真正需要事件异步与定时任务时再加 —— 每加一个注解都知道它带来什么。</li>
 * </ul>
 */
@SpringBootApplication
@MapperScan("com.liyf.shop.**.mapper")
// 扫描并注册所有 @ConfigurationProperties 类（AppProperties、JwtProperties），否则注入时找不到 Bean
@ConfigurationPropertiesScan
public class ShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
    }
}
