package com.liyf.shop.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.product.dto.AdminProductSaveRequest;
import com.liyf.shop.product.dto.StockAdjustRequest;
import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.entity.ProductStock;
import com.liyf.shop.product.entity.StockLog;
import com.liyf.shop.product.mapper.ProductMapper;
import com.liyf.shop.product.mapper.ProductStockMapper;
import com.liyf.shop.product.mapper.StockLogMapper;
import com.liyf.shop.product.service.ProductAdminService;
import com.liyf.shop.product.service.ProductCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductAdminServiceImpl implements ProductAdminService {

    private final ProductMapper productMapper;
    private final ProductStockMapper stockMapper;
    private final StockLogMapper stockLogMapper;
    private final ProductCacheService cacheService;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long create(AdminProductSaveRequest request) {
        Long dup = productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getProductCode, request.getProductCode()));
        if (dup != null && dup > 0) {
            throw new BizException("商品编码已存在");
        }

        Product product = new Product();
        product.setCategoryId(request.getCategoryId());
        product.setProductCode(request.getProductCode());
        product.setName(request.getName());
        product.setSubtitle(request.getSubtitle());
        product.setMainImage(request.getMainImage());
        product.setDetail(request.getDetail());
        product.setPrice(request.getPrice());
        product.setStatus(request.getStatus());
        product.setSales(0);
        productMapper.insert(product);

        int initial = request.getInitialStock() == null ? 0 : request.getInitialStock();
        ProductStock stock = new ProductStock();
        stock.setProductId(product.getId());
        stock.setStock(initial);
        stock.setFrozenStock(0);
        stock.setWarnThreshold(10);
        stock.setVersion(0);
        stockMapper.insert(stock);

        // 初始入库流水，保证账实相符（M5 对账会拿它汇总）
        writeLog(product.getId(), "IN", initial, 0, initial, 0, 0, operator());
        return product.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void update(Long productId, AdminProductSaveRequest request) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException("商品不存在");
        }
        product.setCategoryId(request.getCategoryId());
        product.setProductCode(request.getProductCode());
        product.setName(request.getName());
        product.setSubtitle(request.getSubtitle());
        product.setMainImage(request.getMainImage());
        product.setDetail(request.getDetail());
        product.setPrice(request.getPrice());
        product.setStatus(request.getStatus());
        productMapper.updateById(product);

        cacheService.evict(productId);  // 写后删缓存（内含延迟双删）
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(Long productId) {
        if (productMapper.selectById(productId) == null) {
            throw new BizException("商品不存在");
        }
        productMapper.deleteById(productId);  // @TableLogic → 逻辑删除
        cacheService.evict(productId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void adjustStock(Long productId, StockAdjustRequest request) {
        ProductStock stock = stockMapper.selectOne(
                new LambdaQueryWrapper<ProductStock>().eq(ProductStock::getProductId, productId));
        if (stock == null) {
            throw new BizException("库存记录不存在");
        }
        int before = stock.getStock();
        int after = before + request.getChangeNum();
        if (after < 0) {
            throw new BizException("库存不足，调整后不能为负");
        }
        stock.setStock(after);
        stockMapper.updateById(stock);

        writeLog(productId, request.getChangeNum() >= 0 ? "IN" : "OUT", request.getChangeNum(),
                before, after, stock.getFrozenStock(), stock.getFrozenStock(), operator());
        cacheService.evict(productId);  // 可售库存变了，详情缓存要失效
    }

    @Override
    public byte[] exportCsv() {
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>().orderByDesc(Product::getCreateTime));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        StringBuilder sb = new StringBuilder();
        sb.append('﻿'); // UTF-8 BOM，Excel 用才能正确识别中文
        sb.append("商品ID,商品编码,商品名称,分类ID,价格,销量,状态,创建时间\n");
        for (Product p : products) {
            sb.append(p.getId()).append(',')
                    .append(csv(p.getProductCode())).append(',')
                    .append(csv(p.getName())).append(',')
                    .append(p.getCategoryId()).append(',')
                    .append(p.getPrice()).append(',')
                    .append(p.getSales() == null ? 0 : p.getSales()).append(',')
                    .append(p.getStatus() != null && p.getStatus() == 1 ? "上架" : "下架").append(',')
                    .append(p.getCreateTime() == null ? "" : p.getCreateTime().format(fmt)).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void writeLog(Long productId, String type, int changeNum,
                          int beforeStock, int afterStock, int beforeFrozen, int afterFrozen, String operator) {
        StockLog log = new StockLog();
        log.setProductId(productId);
        log.setChangeType(type);
        log.setChangeNum(changeNum);
        log.setBeforeStock(beforeStock);
        log.setAfterStock(afterStock);
        log.setBeforeFrozen(beforeFrozen);
        log.setAfterFrozen(afterFrozen);
        log.setOperator(operator);
        stockLogMapper.insert(log);
    }

    private String operator() {
        Long userId = UserContext.getId();
        return "admin:" + (userId != null ? userId : 0);
    }

    private String csv(String field) {
        if (field == null) {
            return "";
        }
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return '"' + field.replace("\"", "\"\"") + '"';
        }
        return field;
    }
}