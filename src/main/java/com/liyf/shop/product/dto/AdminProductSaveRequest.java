package com.liyf.shop.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** ADMIN 创建/更新商品入参（全量更新语义，id 为空表示创建）。 */
@Data
public class AdminProductSaveRequest {

    /** 更新时才有 */
    private Long id;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @NotBlank(message = "商品编码不能为空")
    private String productCode;

    @NotBlank(message = "商品名称不能为空")
    private String name;

    private String subtitle;
    private String mainImage;
    private String detail;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能为负")
    private BigDecimal price;

    @NotNull(message = "状态不能为空")
    private Integer status;

    /** 仅创建时用：初始库存，默认 0 */
    private Integer initialStock;
}