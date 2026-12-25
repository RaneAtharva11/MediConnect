package com.mediconnect.document.entity;

import com.mediconnect.patient.entity.PatientProfile;
import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "medical_documents")
public class MedicalDocument {
    public enum Type { REPORT, XRAY, PRESCRIPTION, OTHER }

    @Id @UuidGenerator
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id")
    private PatientProfile patient;
    private UUID uploadedBy;
    private UUID appointmentId;
    private String documentName;
    @Enumerated(EnumType.STRING)
    private Type documentType;
    private String storageKey;
    private String mimeType;
    private long fileSize;
    private Instant uploadedAt;

    protected MedicalDocument() {}

    public MedicalDocument(PatientProfile patient, UUID actor, UUID appointmentId, String name,
                           Type type, String key, String mime, long size) {
        this.patient = patient;
        uploadedBy = actor;
        this.appointmentId = appointmentId;
        documentName = name;
        documentType = type;
        storageKey = key;
        mimeType = mime;
        fileSize = size;
        uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public PatientProfile getPatient() { return patient; }
    public UUID getUploadedBy() { return uploadedBy; }
    public UUID getAppointmentId() { return appointmentId; }
    public String getDocumentName() { return documentName; }
    public Type getDocumentType() { return documentType; }
    public String getStorageKey() { return storageKey; }
    public String getMimeType() { return mimeType; }
    public long getFileSize() { return fileSize; }
    public Instant getUploadedAt() { return uploadedAt; }
}
