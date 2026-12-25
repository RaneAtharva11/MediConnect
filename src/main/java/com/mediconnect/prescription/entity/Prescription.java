package com.mediconnect.prescription.entity;

import com.mediconnect.appointment.entity.Appointment;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "prescriptions")
public class Prescription {
    public enum Status { DRAFT, ISSUED, VOID }

    @Id @UuidGenerator
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", unique = true, updatable = false)
    private Appointment appointment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.DRAFT;

    @Column(columnDefinition = "TEXT")
    private String instructions;
    private Instant issuedAt;
    @CreationTimestamp
    private Instant createdAt;
    private Instant updatedAt = Instant.now();

    // Only the parent can add or change items. Never cascade deletion.
    @OneToMany(mappedBy = "prescription", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<PrescriptionItem> items = new ArrayList<>();

    protected Prescription() {}

    public Prescription(Appointment appointment, String instructions) {
        this.appointment = appointment;
        this.instructions = instructions;
    }

    public void add(String name, String dosage, String frequency, String duration, String directions) {
        requireDraft();
        items.add(new PrescriptionItem(this, name, dosage, frequency, duration, directions));
        updatedAt = Instant.now();
    }

    public void edit(UUID itemId, String name, String dosage, String frequency, String duration, String directions) {
        requireDraft();
        items.stream().filter(item -> item.getId().equals(itemId)).findFirst().orElseThrow()
                .edit(name, dosage, frequency, duration, directions);
        updatedAt = Instant.now();
    }

    public void issue() {
        requireDraft();
        if (items.isEmpty()) throw new IllegalStateException("At least one item is required");
        status = Status.ISSUED;
        issuedAt = Instant.now();
        updatedAt = issuedAt;
    }

    private void requireDraft() {
        if (status != Status.DRAFT) throw new IllegalStateException("Prescription is closed");
    }

    public UUID getId() { return id; }
    public Appointment getAppointment() { return appointment; }
    public Status getStatus() { return status; }
    public String getInstructions() { return instructions; }
    public Instant getIssuedAt() { return issuedAt; }
    public List<PrescriptionItem> getItems() { return List.copyOf(items); }
}
