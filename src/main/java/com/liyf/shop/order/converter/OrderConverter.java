package com.liyf.shop.order.converter;

import com.liyf.shop.order.entity.Order;
import com.liyf.shop.order.entity.OrderItem;
import com.liyf.shop.order.entity.OrderStatusLog;
import com.liyf.shop.order.vo.OrderItemVO;
import com.liyf.shop.order.vo.OrderStatusLogVO;
import com.liyf.shop.order.vo.OrderVO;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/** 订单相关实体 → VO（statusDesc 由 service 单独填）。 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderConverter {

    OrderVO toVO(Order order);

    List<OrderVO> toVOList(List<Order> orders);

    OrderItemVO toItemVO(OrderItem item);

    OrderStatusLogVO toLogVO(OrderStatusLog log);
}