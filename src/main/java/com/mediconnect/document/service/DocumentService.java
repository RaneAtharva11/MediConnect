package com.mediconnect.document.service;

import com.mediconnect.appointment.entity.Appointment;
import com.mediconnect.appointment.entity.AppointmentStatus;
import com.mediconnect.appointment.repository.AppointmentRepository;
import com.mediconnect.doctor.entity.VerificationStatus;
import com.mediconnect.document.dto.DocumentInfo;
import com.mediconnect.document.entity.MedicalDocument;
import com.mediconnect.document.repository.MedicalDocumentRepository;
import com.mediconnect.document.storage.PrivateStorage;
import com.mediconnect.patient.entity.PatientProfile;
import com.mediconnect.patient.repository.PatientProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class DocumentService {
    private final MedicalDocumentRepository documents;
    private final PatientProfileRepository patients;
    private final AppointmentRepository appointments;
    private final PrivateStorage storage;

    public DocumentService(MedicalDocumentRepository documents, PatientProfileRepository patients,
                           AppointmentRepository appointments, PrivateStorage storage) {
        this.documents = documents;
        this.patients = patients;
        this.appointments = appointments;
        this.storage = storage;
    }

    public List<DocumentInfo> list(UUID user) {
        return documents.findAllByPatient_User_IdOrderByUploadedAtDesc(user).stream()
                .map(DocumentInfo::from).toList();
    }

    private boolean eligible(Appointment visit) {
        return visit.getStatus() == AppointmentStatus.CONFIRMED
                || visit.getStatus() == AppointmentStatus.COMPLETED;
    }

    private PatientProfile assignedPatient(UUID doctor, UUID patientId, UUID visitId) {
        if (visitId == null) throw new ResponseStatusException(NOT_FOUND);
        return appointments.findByIdAndSlot_Doctor_User_Id(visitId, doctor)
                .filter(this::eligible)
                .filter(a -> a.getSlot().getDoctor().getVerificationStatus() == VerificationStatus.VERIFIED)
                .map(Appointment::getPatient).filter(p -> p.getId().equals(patientId))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @Transactional
    public List<DocumentInfo> shared(UUID actor, UUID visitId) {
        var visit = appointments.findByIdAndSlot_Doctor_User_Id(visitId, actor)
                .filter(this::eligible)
                .filter(a -> a.getSlot().getDoctor().getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return documents.findAllByAppointmentIdAndPatient_IdOrderByUploadedAtDesc(visitId, visit.getPatient().getId())
                .stream().map(DocumentInfo::from).toList();
    }

    @Transactional
    public DocumentInfo upload(UUID actor, UUID patientId, UUID visitId, MedicalDocument.Type type,
                               MultipartFile file) {
        PatientProfile patient;
        if (patientId == null) {
            patient = patients.findByUser_Id(actor).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
            if (visitId != null) {
                appointments.findByIdAndPatient_User_Id(visitId, actor).filter(this::eligible)
                        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
            }
        } else {
            patient = assignedPatient(actor, patientId, visitId);
        }
        var checked = CheckedFile.validate(file);
        var key = UUID.randomUUID().toString();
        // Object storage cannot participate in the SQL transaction.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.discard(key);
            }
        });
        storage.put(key, checked.data());
        var saved = documents.save(new MedicalDocument(patient, actor, visitId, checked.name(),
                type, key, checked.mime(), checked.data().length));
        return DocumentInfo.from(saved);
    }

    // Recheck the care relationship on every request, even for the original uploader.
    private MedicalDocument authorized(UUID actor, UUID id) {
        var doc = documents.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!doc.getPatient().getUser().getId().equals(actor)) {
            assignedPatient(actor, doc.getPatient().getId(), doc.getAppointmentId());
        }
        return doc;
    }

    @Transactional
    public DocumentInfo metadata(UUID actor, UUID id) {
        return DocumentInfo.from(authorized(actor, id));
    }

    public record Download(DocumentInfo info, byte[] data) {}

    @Transactional
    public Download download(UUID actor, UUID id) {
        var doc = authorized(actor, id);
        return new Download(DocumentInfo.from(doc), storage.read(doc.getStorageKey()));
    }
}
