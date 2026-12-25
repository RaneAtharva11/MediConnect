package com.mediconnect.notification.controller;

import com.mediconnect.notification.dto.NotificationView;
import com.mediconnect.notification.service.NotificationService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    // Spring Security supplies the authenticated user's UUID as the principal name.
    @GetMapping
    public List<NotificationView> list(Principal actor, @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return notifications.list(UUID.fromString(actor.getName()), page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(Principal actor) {
        return Map.of("unreadCount", notifications.unread(UUID.fromString(actor.getName())));
    }

    @PatchMapping("/{id}/read")
    public NotificationView markRead(Principal actor, @PathVariable UUID id) {
        return notifications.markRead(UUID.fromString(actor.getName()), id);
    }
}
