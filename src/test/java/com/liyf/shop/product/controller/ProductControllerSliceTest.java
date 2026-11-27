package com.liyf.shop.product.controller;

import com.liyf.shop.config.AppProperties;
import com.liyf.shop.product.service.ProductService;
import com.liyf.shop.product.vo.ProductVO;
import com.liyf.shop.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 切片测试（@WebMvcTest）：只装配 Web 层，service 层用 mock，不碰 DB/Redis/鉴权。
 * 与单测（纯函数）、集成测试（Testcontainers 真实中间件）构成三层。
 */
@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false) // 关闭鉴权过滤器，专注 controller 切片
@EnableConfigurationProperties(AppProperties.class) // WebConfig 依赖它，切片上下文不会走 @ConfigurationPropertiesScan
class ProductControllerSliceTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductService productService;

    // 切片会把 @Component Filter 也扫进来，而这个 Filter 依赖一堆 security bean，mock 掉
    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    @DisplayName("商品详情：service 返回值被包成统一 R")
    void detailReturnsUnifiedR() throws Exception {
        ProductVO vo = new ProductVO();
        vo.setId(1001L);
        vo.setName("iPhone");
        vo.setPrice(new BigDecimal("8999.00"));
        when(productService.detail(1001L)).thenReturn(vo);

        mvc.perform(get("/api/v1/products/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("iPhone"))
                .andExpect(jsonPath("$.data.price").value(8999.0));
    }
}