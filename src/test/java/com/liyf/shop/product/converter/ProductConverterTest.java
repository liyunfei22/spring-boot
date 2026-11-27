package com.liyf.shop.product.converter;

import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.vo.ProductVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProductConverterTest {

    private final ProductConverter converter = new ProductConverterImpl();

    @Test
    @DisplayName("商品转 VO：金额精度保留，详情专有字段为 null（由 service 单独填）")
    void toVoMapsFields() {
        Product p = new Product();
        p.setId(1L);
        p.setCategoryId(101L);
        p.setName("iPhone");
        p.setPrice(new BigDecimal("8999.00"));
        p.setStatus(1);
        p.setSales(100);

        ProductVO vo = converter.toVO(p);

        assertThat(vo.getId()).isEqualTo(1L);
        assertThat(vo.getCategoryId()).isEqualTo(101L);
        assertThat(vo.getName()).isEqualTo("iPhone");
        assertThat(vo.getPrice()).isEqualByComparingTo("8999.00");
        assertThat(vo.getSales()).isEqualTo(100);
        assertThat(vo.getAvailableStock()).isNull();
        assertThat(vo.getCategoryName()).isNull();
    }
}