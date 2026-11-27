package com.liyf.shop.notification.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.notification.entity.Notification;
import com.liyf.shop.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "32-通知")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "我的通知（最近 N 条）")
    public R<List<Notification>> list(@RequestParam(defaultValue = "20") long limit) {
        return R.ok(notificationService.list(UserContext.getId(), limit));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "未读通知数")
    public R<Long> unreadCount() {
        return R.ok(notificationService.unreadCount(UserContext.getId()));
    }
}