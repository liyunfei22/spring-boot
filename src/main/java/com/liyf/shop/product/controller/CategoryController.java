package com.liyf.shop.product.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.product.service.CategoryService;
import com.liyf.shop.product.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "12-分类", description = "分类树（公开）")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping("/tree")
    @Operation(summary = "分类树（两级，仅启用分类）")
    public R<List<CategoryVO>> tree() {
        return R.ok(categoryService.tree());
    }
}