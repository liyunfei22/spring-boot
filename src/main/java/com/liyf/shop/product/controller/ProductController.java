package com.liyf.shop.product.controller;

import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.common.api.R;
import com.liyf.shop.product.dto.ProductQuery;
import com.liyf.shop.product.service.ProductService;
import com.liyf.shop.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "13-商品", description = "商品列表 / 详情（公开）")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "商品分页列表（仅上架，支持分类/关键字/排序）")
    public R<PageResult<ProductVO>> page(ProductQuery query) {
        return R.ok(productService.page(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "商品详情（带缓存）")
    public R<ProductVO> detail(@PathVariable Long id) {
        return R.ok(productService.detail(id));
    }
}