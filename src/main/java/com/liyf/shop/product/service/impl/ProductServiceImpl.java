package com.liyf.shop.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.product.converter.ProductConverter;
import com.liyf.shop.product.dto.ProductQuery;
import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.entity.ProductCategory;
import com.liyf.shop.product.entity.ProductStock;
import com.liyf.shop.product.mapper.ProductCategoryMapper;
import com.liyf.shop.product.mapper.ProductMapper;
import com.liyf.shop.product.mapper.ProductStockMapper;
import com.liyf.shop.product.service.ProductCacheService;
import com.liyf.shop.product.service.ProductService;
import com.liyf.shop.product.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final ProductStockMapper stockMapper;
    private final ProductCategoryMapper categoryMapper;
    private final ProductConverter productConverter;
    private final ProductCacheService cacheService;

    @Override
    public PageResult<ProductVO> page(ProductQuery query) {
        long current = Math.max(query.getPage(), 1);
        long size = Math.min(Math.max(query.getSize(), 1), 100);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, 1); // 只出上架
        if (query.getCategoryId() != null) {
            wrapper.eq(Product::getCategoryId, query.getCategoryId());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Product::getName, query.getKeyword());
        }
        applySort(wrapper, query.getSort());

        Page<Product> result = productMapper.selectPage(new Page<>(current, size), wrapper);
        List<ProductVO> vos = productConverter.toVOList(result.getRecords());
        return PageResult.of(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public ProductVO detail(Long id) {
        if (cacheService.exists(id)) {
            ProductVO cached = cacheService.getDTO(id);
            if (cached == null) {
                throw new BizException("商品不存在");
            }
            return cached;
        }

        Product product = productMapper.selectById(id);
        if (product == null) {
            cacheService.putNull(id);
            throw new BizException("商品不存在");
        }

        ProductVO vo = productConverter.toVO(product);
        vo.setCategoryName(categoryName(product.getCategoryId()));
        vo.setAvailableStock(availableStock(id));
        cacheService.put(id, vo);
        return vo;
    }

    private String categoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        ProductCategory category = categoryMapper.selectById(categoryId);
        return category != null ? category.getName() : null;
    }

    private Integer availableStock(Long productId) {
        ProductStock stock = stockMapper.selectOne(
                new LambdaQueryWrapper<ProductStock>().eq(ProductStock::getProductId, productId));
        if (stock == null) {
            return 0;
        }
        return stock.getStock() - stock.getFrozenStock();
    }

    private void applySort(LambdaQueryWrapper<Product> wrapper, String sort) {
        switch (sort == null ? "newest" : sort) {
            case "price_asc" -> wrapper.orderByAsc(Product::getPrice);
            case "price_desc" -> wrapper.orderByDesc(Product::getPrice);
            case "sales_desc" -> wrapper.orderByDesc(Product::getSales);
            default -> wrapper.orderByDesc(Product::getCreateTime);
        }
    }
}