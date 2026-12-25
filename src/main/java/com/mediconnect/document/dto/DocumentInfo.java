package com.mediconnect.document.dto;

import com.mediconnect.document.entity.MedicalDocument;
import java.time.Instant;
import java.util.UUID;

// Never expose storage keys, filesystem paths or JPA relationships.
public record DocumentInfo(UUID id, UUID uploadedBy, UUID appointmentId, String documentName,
                           MedicalDocument.Type documentType, String mimeType, long fileSize, Instant uploadedAt) {
    public static DocumentInfo from(MedicalDocument doc) {
        return new DocumentInfo(doc.getId(), doc.getUploadedBy(), doc.getAppointmentId(),
                doc.getDocumentName(), doc.getDocumentType(), doc.getMimeType(), doc.getFileSize(), doc.getUploadedAt());
    }
}
