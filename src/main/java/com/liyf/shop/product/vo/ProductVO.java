package com.liyf.shop.product.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品视图。列表页不填 categoryName / availableStock / detail（null 会因 non_null 被省略）；
 * 详情页填全三个，并整体进 Redis 缓存。
 */
@Data
public class ProductVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String productCode;
    private String name;
    private String subtitle;
    private String mainImage;
    private String detail;
    private BigDecimal price;
    private Integer sales;
    private Integer status;
    private Integer availableStock;
    private LocalDateTime createTime;
}