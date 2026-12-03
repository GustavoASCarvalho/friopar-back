package com.friopar.back.notification;

import java.time.Instant;

public record AdminNotificationDto(
    Long id,
    String type,
    String message,
    String orderId,
    boolean read,
    Instant createdAt
) {
    public static AdminNotificationDto from(AdminNotification notification) {
        return new AdminNotificationDto(
            notification.getId(),
            notification.getType().name(),
            notification.getMessage(),
            notification.getOrderId(),
            notification.isRead(),
            notification.getCreatedAt()
        );
    }
}
