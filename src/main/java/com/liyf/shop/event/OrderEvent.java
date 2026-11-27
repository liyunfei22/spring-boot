package com.liyf.shop.event;

/** 订单领域事件。由事务内 publish，监听器在 AFTER_COMMIT 后异步落通知。 */
public record OrderEvent(Long userId, String type, String title, String content, String bizNo) {
}