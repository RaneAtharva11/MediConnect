package com.mediconnect.consultation.entity;

import com.mediconnect.appointment.entity.Appointment;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "consultation_notes")
public class ConsultationNote {
    @Id @UuidGenerator
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", unique = true, updatable = false)
    private Appointment appointment;

    @Column(columnDefinition = "TEXT")
    private String diagnosis;
    @Column(columnDefinition = "TEXT")
    private String symptoms;
    @Column(columnDefinition = "TEXT")
    private String treatmentPlan;
    private LocalDate followUpDate;
    private Instant finalizedAt;
    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;

    protected ConsultationNote() {}

    public ConsultationNote(Appointment appointment) {
        this.appointment = appointment;
    }

    public void write(String diagnosis, String symptoms, String plan, LocalDate followUp, boolean publish) {
        if (finalizedAt != null) throw new IllegalStateException("Finalized note");
        this.diagnosis = diagnosis;
        this.symptoms = symptoms;
        treatmentPlan = plan;
        followUpDate = followUp;
        if (publish) finalizedAt = Instant.now();
    }

    public String getDiagnosis() { return diagnosis; }
    public String getSymptoms() { return symptoms; }
    public String getTreatmentPlan() { return treatmentPlan; }
    public LocalDate getFollowUpDate() { return followUpDate; }
    public Instant getFinalizedAt() { return finalizedAt; }
}
