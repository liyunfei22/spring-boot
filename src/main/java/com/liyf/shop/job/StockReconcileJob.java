package com.liyf.shop.job;

import com.liyf.shop.product.entity.ProductStock;
import com.liyf.shop.product.mapper.ProductStockMapper;
import com.liyf.shop.product.mapper.StockLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存对账 job：按商品汇总 stock_log.change_num（真相来源），与 product_stock.stock 比对。
 * 约定 change_num = 实物库存的变更量（LOCK/UNLOCK=0、DEDUCT=-n、IN/OUT=±n），所以 Σchange_num 应恒等于 stock。
 * 只记日志告警，不自动修复——数据问题由人判断。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockReconcileJob {

    private final ProductStockMapper stockMapper;
    private final StockLogMapper stockLogMapper;

    @Scheduled(fixedDelayString = "300000") // 每 5 分钟
    public void reconcile() {
        List<ProductStock> stocks = stockMapper.selectList(null);
        int mismatches = 0;
        for (ProductStock s : stocks) {
            long actual = stockLogMapper.sumChangeNum(s.getProductId());
            int expected = s.getStock() == null ? 0 : s.getStock();
            if (actual != expected) {
                mismatches++;
                log.warn("库存对账不一致 productId={} stock={} 流水合计={}", s.getProductId(), expected, actual);
            }
        }
        if (mismatches > 0) {
            log.error("库存对账发现 {} 处不一致", mismatches);
        }
    }
}