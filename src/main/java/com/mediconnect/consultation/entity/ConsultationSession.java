package com.mediconnect.consultation.entity;

import com.mediconnect.appointment.entity.Appointment;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultation_sessions")
public class ConsultationSession {
    public enum Status { WAITING, ACTIVE, ENDED, FAILED }

    @Id @UuidGenerator
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", unique = true, updatable = false)
    private Appointment appointment;

    @Column(unique = true, nullable = false)
    private String roomId;
    @Enumerated(EnumType.STRING)
    private Status status;
    private boolean patientConnected;
    private boolean doctorConnected;
    private Instant startedAt;
    private Instant endedAt;
    @CreationTimestamp
    private Instant createdAt;

    protected ConsultationSession() {}

    public ConsultationSession(Appointment appointment) {
        this.appointment = appointment;
        retry();
    }

    public void retry() {
        if (status != null && status != Status.FAILED) throw new IllegalStateException();
        // A fresh room invalidates credentials from a failed connection attempt.
        roomId = UUID.randomUUID().toString();
        status = Status.WAITING;
        patientConnected = doctorConnected = false;
        startedAt = endedAt = null;
    }

    public void connected(boolean doctor) {
        if (status != Status.WAITING && status != Status.ACTIVE) throw new IllegalStateException();
        if (doctor) doctorConnected = true;
        else patientConnected = true;
        if (status == Status.WAITING && doctorConnected && patientConnected) {
            startedAt = Instant.now();
            status = Status.ACTIVE;
        }
    }

    public void close(boolean failed) {
        if (status != Status.ACTIVE && !(failed && status == Status.WAITING)) {
            throw new IllegalStateException("Invalid session transition");
        }
        status = failed ? Status.FAILED : Status.ENDED;
        endedAt = Instant.now();
    }

    public String getRoomId() { return roomId; }
    public Status getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
}
