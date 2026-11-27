package com.liyf.shop.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.liyf.shop.config.AppProperties;
import com.liyf.shop.event.OrderEvent;
import com.liyf.shop.order.entity.Order;
import com.liyf.shop.order.entity.OrderItem;
import com.liyf.shop.order.entity.OrderStatusLog;
import com.liyf.shop.order.enums.OrderStatus;
import com.liyf.shop.order.mapper.OrderItemMapper;
import com.liyf.shop.order.mapper.OrderMapper;
import com.liyf.shop.order.mapper.OrderStatusLogMapper;
import com.liyf.shop.product.entity.ProductStock;
import com.liyf.shop.product.entity.StockLog;
import com.liyf.shop.product.mapper.ProductStockMapper;
import com.liyf.shop.product.mapper.StockLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 超时关单 job：扫 expire_time < now 的待付款单，取消 + 释放冻结库存 + 发通知。
 * 用 Redis SETNX 锁（带 TTL）演示多实例互斥。
 * 状态/库存变更与 OrderServiceImpl.cancel 语义一致（含 stock_log / status_log 留痕）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimeoutOrderJob {

    private static final String LOCK_KEY = "lock:job:orderTimeout";
    private static final Duration LOCK_TTL = Duration.ofSeconds(60);

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper statusLogMapper;
    private final ProductStockMapper stockMapper;
    private final StockLogMapper stockLogMapper;
    private final StringRedisTemplate redis;
    private final ApplicationEventPublisher eventPublisher;
    private final AppProperties appProperties;

    @Scheduled(fixedDelayString = "${app.job.timeout-scan-fixed-delay-ms}")
    public void closeTimeoutOrders() {
        if (!tryLock()) {
            return; // 别的实例正在跑
        }
        try {
            int batch = appProperties.getJob().getTimeoutScanBatchSize();
            List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                    .eq(Order::getStatus, OrderStatus.PENDING_PAY.code())
                    .lt(Order::getExpireTime, LocalDateTime.now())
                    .last("LIMIT " + batch)); // 走 idx_status_expire，分批处理
            int closed = 0;
            for (Order order : expired) {
                if (closeOne(order)) {
                    closed++;
                }
            }
            if (closed > 0) {
                log.info("超时关单 {} 单", closed);
            }
        } finally {
            redis.delete(LOCK_KEY);
        }
    }

    private boolean closeOne(Order order) {
        Order update = new Order();
        update.setStatus(OrderStatus.CANCELLED.code());
        update.setCancelTime(LocalDateTime.now());
        // 条件更新：仅当仍是待付款才关闭，避免与并发支付/手动取消打架
        int rows = orderMapper.update(update, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING_PAY.code()));
        if (rows == 0) {
            return false;
        }

        for (OrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderNo, order.getOrderNo()))) {
            stockMapper.unlockStock(item.getProductId(), item.getQuantity());
            ProductStock s = stockMapper.selectOne(new LambdaQueryWrapper<ProductStock>()
                    .eq(ProductStock::getProductId, item.getProductId()));
            writeStockLog(item.getProductId(), order.getOrderNo(), "UNLOCK", 0,
                    s.getStock(), s.getStock(),
                    s.getFrozenStock() + item.getQuantity(), s.getFrozenStock(), "system:timeout-job");
        }

        writeStatusLog(order.getOrderNo(), OrderStatus.PENDING_PAY.code(), OrderStatus.CANCELLED.code(),
                "system:timeout-job", "超时未支付自动关闭");
        eventPublisher.publishEvent(new OrderEvent(order.getUserId(), "ORDER_CANCELLED",
                "订单已取消", "订单 " + order.getOrderNo() + " 超时未支付，已自动关闭", order.getOrderNo()));
        return true;
    }

    private boolean tryLock() {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(LOCK_KEY, "1", LOCK_TTL));
    }

    private void writeStatusLog(String orderNo, Integer from, Integer to, String operator, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderNo(orderNo);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperator(operator);
        log.setRemark(remark);
        statusLogMapper.insert(log);
    }

    private void writeStockLog(Long productId, String orderNo, String type, int changeNum,
                               int beforeStock, int afterStock, int beforeFrozen, int afterFrozen, String operator) {
        StockLog log = new StockLog();
        log.setProductId(productId);
        log.setOrderNo(orderNo);
        log.setChangeType(type);
        log.setChangeNum(changeNum);
        log.setBeforeStock(beforeStock);
        log.setAfterStock(afterStock);
        log.setBeforeFrozen(beforeFrozen);
        log.setAfterFrozen(afterFrozen);
        log.setOperator(operator);
        stockLogMapper.insert(log);
    }
}