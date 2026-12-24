package com.mediconnect.appointment.entity;

import com.mediconnect.doctor.entity.DoctorSlot;
import com.mediconnect.patient.entity.PatientProfile;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "appointments")
public class Appointment {
    @Id @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private PatientProfile patient;

    // The slot already identifies the assigned doctor.
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false, unique = true, updatable = false)
    private DoctorSlot slot;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.CONFIRMED;

    @Column(nullable = false, updatable = false)
    private Instant bookedAt;
    private Instant cancelledAt;
    @Column(columnDefinition = "TEXT")
    private String cancellationReason;

    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;

    protected Appointment() {}

    public Appointment(PatientProfile patient, DoctorSlot slot, String reason) {
        this.patient = patient;
        this.slot = slot;
        this.reason = reason;
        bookedAt = Instant.now();
        slot.reserve(bookedAt);
    }

    public void cancel(String explanation) {
        requireConfirmed();
        Instant now = Instant.now();
        if (!now.isBefore(slot.getStartAt())) {
            throw new IllegalStateException("Cancellation requires a future visit");
        }
        slot.blockAfterCancellation();
        cancelledAt = now;
        cancellationReason = explanation;
        status = AppointmentStatus.CANCELLED;
    }

    public void finish(AppointmentStatus outcome) {
        requireConfirmed();
        if (outcome != AppointmentStatus.COMPLETED && outcome != AppointmentStatus.NO_SHOW) {
            throw new IllegalArgumentException("Expected COMPLETED or NO_SHOW");
        }
        Instant earliest = outcome == AppointmentStatus.NO_SHOW ? slot.getEndAt() : slot.getStartAt();
        if (Instant.now().isBefore(earliest)) {
            throw new IllegalStateException("Too early to record this outcome");
        }
        status = outcome;
    }

    private void requireConfirmed() {
        if (status != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Appointment already closed");
        }
    }

    public UUID getId() { return id; }
    public PatientProfile getPatient() { return patient; }
    public DoctorSlot getSlot() { return slot; }
    public String getReason() { return reason; }
    public AppointmentStatus getStatus() { return status; }
    public Instant getBookedAt() { return bookedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public String getCancellationReason() { return cancellationReason; }
}
