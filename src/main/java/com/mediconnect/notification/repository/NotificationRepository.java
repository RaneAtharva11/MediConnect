package com.mediconnect.notification.repository;

import com.mediconnect.notification.entity.Notification;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;
import java.util.*;

public interface NotificationRepository extends Repository<Notification, UUID> {
    Notification save(Notification notification);
    List<Notification> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable page);
    long countByUserIdAndReadFalse(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);
}
