package com.mediconnect.prescription.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.util.UUID;

@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {
    @Id @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", updatable = false)
    private Prescription prescription;

    @Column(nullable = false, length = 200)
    private String medicineName;
    @Column(nullable = false, length = 100)
    private String dosage;
    @Column(nullable = false, length = 100)
    private String frequency;
    @Column(nullable = false, length = 100)
    private String duration;
    @Column(columnDefinition = "TEXT")
    private String instructions;

    protected PrescriptionItem() {}

    PrescriptionItem(Prescription prescription, String name, String dosage, String frequency,
                     String duration, String directions) {
        this.prescription = prescription;
        edit(name, dosage, frequency, duration, directions);
    }

    // PATCH leaves omitted fields unchanged. Empty instructions clear optional directions.
    void edit(String name, String dosage, String frequency, String duration, String directions) {
        if (name != null) medicineName = name.strip();
        if (dosage != null) this.dosage = dosage.strip();
        if (frequency != null) this.frequency = frequency.strip();
        if (duration != null) this.duration = duration.strip();
        if (directions != null) instructions = directions.strip();
        for (String value : new String[]{medicineName, this.dosage, this.frequency, this.duration}) {
            if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing item field");
        }
    }

    public UUID getId() { return id; }
    public String getMedicineName() { return medicineName; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getDuration() { return duration; }
    public String getInstructions() { return instructions; }
}
