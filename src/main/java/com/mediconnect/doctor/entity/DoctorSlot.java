package com.mediconnect.doctor.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "doctor_slots")
public class DoctorSlot {
    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false, updatable = false)
    private DoctorProfile doctor;

    @Column(name = "start_at", nullable = false, updatable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false, updatable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SlotStatus status = SlotStatus.AVAILABLE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DoctorSlot() {
    }

    public DoctorSlot(DoctorProfile doctor, Instant startAt, Instant endAt) {
        if (doctor == null || startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new IllegalArgumentException("A slot requires a doctor and a positive duration");
        }
        this.doctor = doctor;
        this.startAt = startAt;
        this.endAt = endAt;
    }

    public void reserve(Instant now) {
        if (status != SlotStatus.AVAILABLE || !startAt.isAfter(now)) {
            throw new IllegalStateException("Slot unavailable");
        }
        status = SlotStatus.BOOKED;
    }

    public void blockAfterCancellation() {
        if (status != SlotStatus.BOOKED) {
            throw new IllegalStateException("Expected a booked slot");
        }
        status = SlotStatus.BLOCKED;
    }

    public void setBlocked(boolean blocked) {
        // A booking can only be released by the appointment workflow.
        if (status == SlotStatus.BOOKED) {
            throw new IllegalStateException("Cannot change a booked slot");
        }
        status = blocked ? SlotStatus.BLOCKED : SlotStatus.AVAILABLE;
    }

    public UUID getId() { return id; }
    public DoctorProfile getDoctor() { return doctor; }
    public Instant getStartAt() { return startAt; }
    public Instant getEndAt() { return endAt; }
    public SlotStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
