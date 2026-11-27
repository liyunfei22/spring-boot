package com.liyf.shop.product.vo;

import lombok.Data;

import java.util.List;

/** 分类树节点（两级）：一级分类下挂 children。 */
@Data
public class CategoryVO {

    private Long id;
    private Long parentId;
    private String name;
    private Integer level;
    private Integer sort;
    private String icon;
    private List<CategoryVO> children;
}