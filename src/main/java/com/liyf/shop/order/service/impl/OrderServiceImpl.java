package com.liyf.shop.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liyf.shop.cart.entity.CartItem;
import com.liyf.shop.cart.mapper.CartItemMapper;
import com.liyf.shop.cart.vo.CartItemVO;
import com.liyf.shop.common.api.PageResult;
import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.config.AppProperties;
import com.liyf.shop.config.MetricsService;
import com.liyf.shop.event.OrderEvent;
import com.liyf.shop.order.converter.OrderConverter;
import com.liyf.shop.order.dto.OrderCreateRequest;
import com.liyf.shop.order.dto.PayRequest;
import com.liyf.shop.order.dto.ShipRequest;
import com.liyf.shop.order.entity.Order;
import com.liyf.shop.order.entity.OrderItem;
import com.liyf.shop.order.entity.OrderStatusLog;
import com.liyf.shop.order.entity.PaymentRecord;
import com.liyf.shop.order.enums.OrderStatus;
import com.liyf.shop.order.mapper.OrderItemMapper;
import com.liyf.shop.order.mapper.OrderMapper;
import com.liyf.shop.order.mapper.OrderStatusLogMapper;
import com.liyf.shop.order.mapper.PaymentRecordMapper;
import com.liyf.shop.order.service.IdempotencyService;
import com.liyf.shop.order.service.OrderService;
import com.liyf.shop.order.vo.CheckoutPreviewVO;
import com.liyf.shop.order.vo.OrderDetailVO;
import com.liyf.shop.order.vo.OrderVO;
import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.entity.ProductStock;
import com.liyf.shop.product.entity.StockLog;
import com.liyf.shop.product.mapper.ProductMapper;
import com.liyf.shop.product.mapper.ProductStockMapper;
import com.liyf.shop.product.mapper.StockLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper statusLogMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductStockMapper stockMapper;
    private final StockLogMapper stockLogMapper;
    private final OrderConverter orderConverter;
    private final IdempotencyService idempotencyService;
    private final AppProperties appProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final MetricsService metricsService;

    // ====================== 结算预览 ======================
    @Override
    public CheckoutPreviewVO preview(Long userId) {
        List<CartItem> checked = checkedCartItems(userId);
        List<CartItemVO> items = assembleCartItems(checked);
        BigDecimal total = items.stream()
                .map(CartItemVO::getSubTotal).filter(Objects::nonNull)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal freight = freightOf(total);

        CheckoutPreviewVO vo = new CheckoutPreviewVO();
        vo.setItems(items);
        vo.setTotalAmount(total);
        vo.setFreightAmount(freight);
        vo.setDiscountAmount(ZERO);
        vo.setPayAmount(total.add(freight));
        return vo;
    }

    // ====================== 幂等下单 ======================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(Long userId, String idempotencyKey, OrderCreateRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BizException("缺少幂等键 Idempotency-Key");
        }
        if (!idempotencyService.tryBegin(userId, idempotencyKey)) {
            String existing = idempotencyService.lookup(userId, idempotencyKey);
            if (existing != null && !IdempotencyService.PENDING.equals(existing)) {
                return existing; // 幂等：直接返回首次结果
            }
            throw new BizException("订单正在处理，请勿重复提交");
        }
        try {
            String orderNo = doCreate(userId, idempotencyKey, request);
            idempotencyService.complete(userId, idempotencyKey, orderNo);
            return orderNo;
        } catch (RuntimeException e) {
            idempotencyService.reset(userId, idempotencyKey); // 失败释放，允许重试
            throw e;
        }
    }

    private String doCreate(Long userId, String idempotencyKey, OrderCreateRequest request) {
        List<CartItem> checked = checkedCartItems(userId);
        if (checked.isEmpty()) {
            throw new BizException("购物车无可结算商品");
        }
        checked.sort(Comparator.comparing(CartItem::getProductId)); // 固定加锁顺序，降死锁概率

        String orderNo = generateOrderNo();
        BigDecimal total = ZERO;
        List<Product> products = new ArrayList<>();

        for (CartItem item : checked) {
            int rows = stockMapper.lockStock(item.getProductId(), item.getQuantity());
            if (rows == 0) {
                throw new BizException("商品库存不足");
            }
            ProductStock after = stockMapper.selectOne(new LambdaQueryWrapper<ProductStock>()
                    .eq(ProductStock::getProductId, item.getProductId()));
            writeStockLog(item.getProductId(), orderNo, "LOCK", 0,
                    after.getStock(), after.getStock(),
                    after.getFrozenStock() - item.getQuantity(), after.getFrozenStock(), operator(userId));

            Product product = productMapper.selectById(item.getProductId());
            if (product == null || product.getStatus() == null || product.getStatus() != 1) {
                throw new BizException("商品已下架或不存在");
            }
            products.add(product);
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        BigDecimal freight = freightOf(total);
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setFreightAmount(freight);
        order.setDiscountAmount(ZERO);
        order.setPayAmount(total.add(freight));
        order.setStatus(OrderStatus.PENDING_PAY.code());
        order.setReceiver(request.getReceiver());
        order.setReceiverPhone(request.getReceiverPhone());
        order.setReceiverAddress(request.getReceiverAddress());
        order.setRemark(request.getRemark());
        order.setIdempotentKey(idempotencyKey);
        order.setExpireTime(LocalDateTime.now().plusMinutes(appProperties.getOrder().getExpireMinutes()));
        order.setVersion(0);
        orderMapper.insert(order);

        for (int i = 0; i < checked.size(); i++) {
            CartItem item = checked.get(i);
            Product product = products.get(i);
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setOrderNo(orderNo);
            oi.setProductId(product.getId());
            oi.setProductName(product.getName());
            oi.setProductImage(product.getMainImage());
            oi.setPrice(product.getPrice());
            oi.setQuantity(item.getQuantity());
            oi.setTotalAmount(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            orderItemMapper.insert(oi);
        }

        writeStatusLog(orderNo, null, OrderStatus.PENDING_PAY.code(), operator(userId), "下单");

        for (CartItem item : checked) {
            cartItemMapper.deleteById(item.getId());
        }

        eventPublisher.publishEvent(new OrderEvent(userId, "ORDER_CREATED",
                "订单已创建", "订单 " + orderNo + " 已创建，请在 " + appProperties.getOrder().getExpireMinutes() + " 分钟内支付", orderNo));
        metricsService.recordOrderCreated();
        return orderNo;
    }

    // ====================== 支付 / 取消 / 收货 / 发货 ======================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, String orderNo, PayRequest request) {
        Order order = ownedOrder(userId, orderNo);
        if (order.getStatus() == OrderStatus.PAID.code()) {
            return; // 已支付，幂等成功
        }
        transition(order, OrderStatus.PAID, operator(userId), "支付成功");

        for (OrderItem item : itemsOf(orderNo)) {
            int rows = stockMapper.deductStock(item.getProductId(), item.getQuantity());
            if (rows == 0) {
                throw new BizException("库存异常，支付失败");
            }
            ProductStock after = stockMapper.selectOne(new LambdaQueryWrapper<ProductStock>()
                    .eq(ProductStock::getProductId, item.getProductId()));
            writeStockLog(item.getProductId(), orderNo, "DEDUCT", -item.getQuantity(),
                    after.getStock() + item.getQuantity(), after.getStock(),
                    after.getFrozenStock() + item.getQuantity(), after.getFrozenStock(), operator(userId));
        }
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);

        PaymentRecord pr = new PaymentRecord();
        pr.setOrderNo(orderNo);
        pr.setChannel(request.getChannel() == null ? "MOCK" : request.getChannel());
        pr.setTradeNo(generateTradeNo());
        pr.setAmount(order.getPayAmount());
        pr.setStatus(1);
        pr.setPayTime(LocalDateTime.now());
        paymentRecordMapper.insert(pr);

        eventPublisher.publishEvent(new OrderEvent(userId, "ORDER_PAID",
                "订单已支付", "订单 " + orderNo + " 支付成功", orderNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, String orderNo) {
        Order order = ownedOrder(userId, orderNo);
        if (order.getStatus() == OrderStatus.CANCELLED.code()) {
            return;
        }
        transition(order, OrderStatus.CANCELLED, operator(userId), "用户取消");

        for (OrderItem item : itemsOf(orderNo)) {
            int rows = stockMapper.unlockStock(item.getProductId(), item.getQuantity());
            if (rows == 0) {
                throw new BizException("库存异常，取消失败");
            }
            ProductStock after = stockMapper.selectOne(new LambdaQueryWrapper<ProductStock>()
                    .eq(ProductStock::getProductId, item.getProductId()));
            writeStockLog(item.getProductId(), orderNo, "UNLOCK", 0,
                    after.getStock(), after.getStock(),
                    after.getFrozenStock() + item.getQuantity(), after.getFrozenStock(), operator(userId));
        }
        order.setCancelTime(LocalDateTime.now());
        orderMapper.updateById(order);

        eventPublisher.publishEvent(new OrderEvent(userId, "ORDER_CANCELLED",
                "订单已取消", "订单 " + orderNo + " 已取消", orderNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(Long userId, String orderNo) {
        Order order = ownedOrder(userId, orderNo);
        transition(order, OrderStatus.FINISHED, operator(userId), "确认收货");
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);

        eventPublisher.publishEvent(new OrderEvent(userId, "ORDER_FINISHED",
                "订单已完成", "订单 " + orderNo + " 已完成", orderNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ship(String orderNo, ShipRequest request) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException("订单不存在");
        }
        transition(order, OrderStatus.SHIPPED, "admin:" + adminId(), "发货：" + request.getTrackingNo());
        order.setTrackingNo(request.getTrackingNo());
        order.setDeliverTime(LocalDateTime.now());
        orderMapper.updateById(order);

        eventPublisher.publishEvent(new OrderEvent(order.getUserId(), "ORDER_SHIPPED",
                "订单已发货", "订单 " + orderNo + " 已发货，物流单号 " + request.getTrackingNo(), orderNo));
    }

    // ====================== 查询 ======================
    @Override
    public PageResult<OrderVO> page(Long userId, long page, long size) {
        Page<Order> result = orderMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100)),
                new LambdaQueryWrapper<Order>().eq(Order::getUserId, userId)
                        .orderByDesc(Order::getCreateTime));
        List<OrderVO> vos = orderConverter.toVOList(result.getRecords());
        vos.forEach(vo -> vo.setStatusDesc(OrderStatus.of(vo.getStatus()).desc()));
        return PageResult.of(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public OrderDetailVO detail(Long userId, String orderNo) {
        Order order = ownedOrder(userId, orderNo);
        OrderVO base = orderConverter.toVO(order);

        OrderDetailVO vo = new OrderDetailVO();
        BeanUtils.copyProperties(base, vo);
        vo.setStatusDesc(OrderStatus.of(order.getStatus()).desc());
        vo.setItems(itemsOf(orderNo).stream().map(orderConverter::toItemVO).toList());
        vo.setStatusLogs(statusLogsOf(orderNo).stream().map(orderConverter::toLogVO).toList());
        return vo;
    }

    // ====================== 私有工具 ======================
    private Order ownedOrder(Long userId, String orderNo) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException("订单不存在");
        }
        return order;
    }

    private void transition(Order order, OrderStatus target, String operator, String remark) {
        OrderStatus from = OrderStatus.of(order.getStatus());
        if (!from.canTransitionTo(target)) {
            throw new BizException("非法状态流转: " + from.desc() + " -> " + target.desc());
        }
        order.setStatus(target.code());
        orderMapper.updateById(order);
        writeStatusLog(order.getOrderNo(), from.code(), target.code(), operator, remark);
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

    private List<CartItem> checkedCartItems(Long userId) {
        return cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getChecked, 1));
    }

    private List<OrderItem> itemsOf(String orderNo) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderNo, orderNo));
    }

    private List<OrderStatusLog> statusLogsOf(String orderNo) {
        return statusLogMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderNo, orderNo)
                .orderByAsc(OrderStatusLog::getCreateTime));
    }

    private List<CartItemVO> assembleCartItems(List<CartItem> items) {
        List<CartItemVO> vos = new ArrayList<>(items.size());
        for (CartItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            CartItemVO vo = new CartItemVO();
            vo.setId(item.getId());
            vo.setProductId(item.getProductId());
            vo.setQuantity(item.getQuantity());
            vo.setChecked(item.getChecked());
            if (product != null) {
                vo.setProductName(product.getName());
                vo.setProductImage(product.getMainImage());
                vo.setPrice(product.getPrice());
                vo.setSubTotal(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
            vos.add(vo);
        }
        return vos;
    }

    private BigDecimal freightOf(BigDecimal total) {
        return total.compareTo(appProperties.getOrder().getFreeFreightThreshold()) >= 0
                ? ZERO : appProperties.getOrder().getFreightAmount();
    }

    private String operator(Long userId) {
        return "user:" + userId;
    }

    private Long adminId() {
        Long id = UserContext.getId();
        return id != null ? id : 0L;
    }

    private String generateOrderNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "SO" + ts + ThreadLocalRandom.current().nextInt(100000, 1000000);
    }

    private String generateTradeNo() {
        return "TRADE" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 10000);
    }
}