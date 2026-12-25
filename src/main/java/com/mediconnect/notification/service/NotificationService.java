package com.mediconnect.notification.service;

import com.mediconnect.appointment.entity.Appointment;
import com.mediconnect.notification.dto.NotificationView;
import com.mediconnect.notification.entity.Notification;
import com.mediconnect.notification.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static com.mediconnect.notification.entity.Notification.Type.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class NotificationService {
    private final NotificationRepository inbox;

    public NotificationService(NotificationRepository inbox) {
        this.inbox = inbox;
    }

    // Join the caller's transaction so a failed booking leaves no messages.
    @Transactional(propagation = Propagation.MANDATORY)
    public void appointmentChanged(Appointment visit) {
        var type = switch (visit.getStatus()) {
            case CONFIRMED -> APPOINTMENT_CONFIRMED;
            case CANCELLED -> APPOINTMENT_CANCELLED;
            default -> throw new IllegalArgumentException("Unsupported appointment event");
        };
        String title = type == APPOINTMENT_CONFIRMED ? "Appointment confirmed" : "Appointment cancelled";
        String message = title + " for " + visit.getSlot().getStartAt() + " (UTC).";
        inbox.save(new Notification(visit.getPatient().getUser().getId(), type, title, message));
        inbox.save(new Notification(visit.getSlot().getDoctor().getUser().getId(), type, title, message));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void prescriptionIssued(UUID patientUserId) {
        inbox.save(new Notification(patientUserId, PRESCRIPTION_ISSUED, "Prescription issued",
                "Your new prescription is available in your prescription history."));
    }

    public List<NotificationView> list(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return inbox.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size))
                .stream().map(NotificationView::from).toList();
    }

    public long unread(UUID userId) {
        return inbox.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationView markRead(UUID userId, UUID id) {
        var notification = inbox.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        notification.markRead();
        return NotificationView.from(notification);
    }
}
