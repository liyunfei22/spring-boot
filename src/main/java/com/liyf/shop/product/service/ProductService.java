package com.liyf.shop.product.service;

import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.product.dto.ProductQuery;
import com.liyf.shop.product.vo.ProductVO;

public interface ProductService {

    /** C 端分页列表：只出上架商品，支持分类/关键字/排序。 */
    PageResult<ProductVO> page(ProductQuery query);

    /** C 端详情：带缓存（详情页含分类名与可售库存）。 */
    ProductVO detail(Long id);
}