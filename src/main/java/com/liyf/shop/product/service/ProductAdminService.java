package com.liyf.shop.product.service;

import com.liyf.shop.product.dto.AdminProductSaveRequest;
import com.liyf.shop.product.dto.StockAdjustRequest;

/** ADMIN 商品管理：CRUD + 库存调整 + CSV 导出。 */
public interface ProductAdminService {

    Long create(AdminProductSaveRequest request);

    void update(Long productId, AdminProductSaveRequest request);

    void delete(Long productId);

    void adjustStock(Long productId, StockAdjustRequest request);

    /** CSV 导出（UTF-8 带 BOM，中文不乱码）。 */
    byte[] exportCsv();
}