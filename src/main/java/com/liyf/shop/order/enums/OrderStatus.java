package com.liyf.shop.order.enums;

import com.liyf.shop.common.exception.BizException;

/** 订单状态机。非法流转会被拒并留痕（见 OrderServiceImpl 的状态校验 + status_log）。 */
public enum OrderStatus {

    PENDING_PAY(0, "待付款"),
    PAID(10, "已付款"),
    SHIPPED(20, "已发货"),
    FINISHED(30, "已完成"),
    CANCELLED(40, "已取消"),
    REFUNDED(50, "已退款");

    private final int code;
    private final String desc;

    OrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int code() {
        return code;
    }

    public String desc() {
        return desc;
    }

    public boolean canTransitionTo(OrderStatus target) {
        return switch (this) {
            case PENDING_PAY -> target == PAID || target == CANCELLED;
            case PAID -> target == SHIPPED || target == REFUNDED;
            case SHIPPED -> target == FINISHED;
            default -> false; // 终态不允许再流转
        };
    }

    public static OrderStatus of(int code) {
        for (OrderStatus s : values()) {
            if (s.code == code) {
                return s;
            }
        }
        throw new BizException("未知订单状态: " + code);
    }
}