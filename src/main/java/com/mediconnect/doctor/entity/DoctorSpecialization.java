package com.mediconnect.doctor.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "doctor_specializations", uniqueConstraints = @UniqueConstraint(
        name = "uk_doctor_specialization", columnNames = {"doctor_id", "specialization_id"}))
public class DoctorSpecialization {
    @Id
    @UuidGenerator
    private UUID id;

    // A link references existing records. Removing it must never delete either parent.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false, updatable = false)
    private DoctorProfile doctor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "specialization_id", nullable = false, updatable = false)
    private Specialization specialization;

    protected DoctorSpecialization() {
    }

    public DoctorSpecialization(DoctorProfile doctor, Specialization specialization) {
        this.doctor = doctor;
        this.specialization = specialization;
    }

    public UUID getId() {
        return id;
    }

    public DoctorProfile getDoctor() {
        return doctor;
    }

    public Specialization getSpecialization() {
        return specialization;
    }
}
