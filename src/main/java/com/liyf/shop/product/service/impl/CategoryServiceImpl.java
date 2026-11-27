package com.liyf.shop.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.liyf.shop.product.entity.ProductCategory;
import com.liyf.shop.product.mapper.ProductCategoryMapper;
import com.liyf.shop.product.service.CategoryService;
import com.liyf.shop.product.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final ProductCategoryMapper categoryMapper;

    @Override
    public List<CategoryVO> tree() {
        List<ProductCategory> all = categoryMapper.selectList(
                new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getStatus, 1)
                        .orderByAsc(ProductCategory::getSort));
        return buildTree(all);
    }

    /** 纯函数：扁平列表 → 两级树（静态可单测）。 */
    static List<CategoryVO> buildTree(List<ProductCategory> all) {
        Map<Long, CategoryVO> byId = new HashMap<>();
        for (ProductCategory c : all) {
            byId.put(c.getId(), toVO(c));
        }
        List<CategoryVO> roots = new ArrayList<>();
        for (ProductCategory c : all) {
            CategoryVO vo = byId.get(c.getId());
            if (c.getParentId() == null || c.getParentId() == 0L) {
                roots.add(vo);
            } else {
                CategoryVO parent = byId.get(c.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(vo);
                }
            }
        }
        return roots;
    }

    private static CategoryVO toVO(ProductCategory c) {
        CategoryVO vo = new CategoryVO();
        vo.setId(c.getId());
        vo.setParentId(c.getParentId());
        vo.setName(c.getName());
        vo.setLevel(c.getLevel());
        vo.setSort(c.getSort());
        vo.setIcon(c.getIcon());
        return vo;
    }
}