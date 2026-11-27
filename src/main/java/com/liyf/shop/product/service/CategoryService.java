package com.liyf.shop.product.service;

import com.liyf.shop.product.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    /** C 端分类树：只含启用分类，两级，按 sort 排序。 */
    List<CategoryVO> tree();
}