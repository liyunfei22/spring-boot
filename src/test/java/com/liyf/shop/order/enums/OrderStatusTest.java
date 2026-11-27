package com.liyf.shop.order.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 订单状态机转移规则。 */
class OrderStatusTest {

    @Test
    @DisplayName("合法流转")
    void legalTransitions() {
        assertThat(OrderStatus.PENDING_PAY.canTransitionTo(OrderStatus.PAID)).isTrue();
        assertThat(OrderStatus.PENDING_PAY.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.PAID.canTransitionTo(OrderStatus.SHIPPED)).isTrue();
        assertThat(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.FINISHED)).isTrue();
    }

    @Test
    @DisplayName("非法流转被拒")
    void illegalTransitions() {
        assertThat(OrderStatus.PAID.canTransitionTo(OrderStatus.PAID)).isFalse();
        assertThat(OrderStatus.PENDING_PAY.canTransitionTo(OrderStatus.FINISHED)).isFalse();
        assertThat(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.PAID)).isFalse();
        assertThat(OrderStatus.FINISHED.canTransitionTo(OrderStatus.SHIPPED)).isFalse();
    }
}