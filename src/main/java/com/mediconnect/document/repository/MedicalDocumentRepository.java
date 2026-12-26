package com.mediconnect.document.repository;

import com.mediconnect.document.entity.MedicalDocument;
import org.springframework.data.repository.Repository;
import java.util.*;

public interface MedicalDocumentRepository extends Repository<MedicalDocument, UUID> {
    MedicalDocument save(MedicalDocument document);
    Optional<MedicalDocument> findById(UUID id);
    List<MedicalDocument> findAllByAppointmentIdAndPatient_IdOrderByUploadedAtDesc(UUID appointmentId, UUID patientId);
    List<MedicalDocument> findAllByPatient_User_IdOrderByUploadedAtDesc(UUID userId);
}
