package com.liyf.shop.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.liyf.shop.product.entity.StockLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface StockLogMapper extends BaseMapper<StockLog> {

    /** 某商品流水 change_num 合计（对账用）。change_num = 实物库存变更量。 */
    @Select("SELECT COALESCE(SUM(change_num), 0) FROM stock_log WHERE product_id = #{productId}")
    long sumChangeNum(@Param("productId") Long productId);
}