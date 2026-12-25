package com.mediconnect.notification.dto;

import com.mediconnect.notification.entity.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationView(UUID id, String title, String message, Notification.Type notificationType,
                               boolean isRead, Instant createdAt, Instant readAt) {
    public static NotificationView from(Notification n) {
        return new NotificationView(n.getId(), n.getTitle(), n.getMessage(), n.getNotificationType(),
                n.isRead(), n.getCreatedAt(), n.getReadAt());
    }
}
