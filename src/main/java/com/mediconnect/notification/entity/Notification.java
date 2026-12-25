package com.mediconnect.notification.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {
    public enum Type { APPOINTMENT_CONFIRMED, APPOINTMENT_CANCELLED, PRESCRIPTION_ISSUED }

    @Id @UuidGenerator
    private UUID id;
    @Column(nullable = false, updatable = false)
    private UUID userId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Type notificationType;
    @Column(name = "is_read", nullable = false)
    private boolean read;
    private Instant createdAt;
    private Instant readAt;

    protected Notification() {}

    public Notification(UUID userId, Type type, String title, String message) {
        this.userId = userId;
        this.notificationType = type;
        this.title = title;
        this.message = message;
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void markRead() {
        // Repeating the same request must preserve the original read time.
        if (!read) {
            read = true;
            readAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Type getNotificationType() { return notificationType; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}
