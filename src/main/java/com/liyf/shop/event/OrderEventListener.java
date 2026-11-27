package com.liyf.shop.event;

import com.liyf.shop.notification.entity.Notification;
import com.liyf.shop.notification.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 事务提交后再异步写站内通知：回滚不发通知，通知写失败也不影响订单主流程。
 */
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final NotificationMapper notificationMapper;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderEvent(OrderEvent event) {
        Notification n = new Notification();
        n.setUserId(event.userId());
        n.setType(event.type());
        n.setTitle(event.title());
        n.setContent(event.content());
        n.setBizNo(event.bizNo());
        n.setReadFlag(0);
        notificationMapper.insert(n);
    }
}