package com.liyf.shop.product.dto;

import lombok.Data;

/** C 端商品分页查询参数（对应 GET /api/v1/products 的 query string）。 */
@Data
public class ProductQuery {

    private Long categoryId;
    private String keyword;

    /** newest（默认）/ price_asc / price_desc / sales_desc */
    private String sort = "newest";

    private long page = 1;
    private long size = 10;
}