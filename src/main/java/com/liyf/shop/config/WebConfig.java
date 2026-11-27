package com.liyf.shop.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * MVC 扩展：把磁盘上的上传目录映射成 {@code /uploads/**} 可供浏览器直接访问。
 * 文件物理路径由 {@link AppProperties.upload} 决定。
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties appProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String urlPrefix = appProperties.getUpload().getUrlPrefix();
        String dir = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize().toString();
        registry.addResourceHandler(urlPrefix + "/**")
                .addResourceLocations("file:" + dir + "/");
    }
}