package com.mediconnect.consultation.repository;

import com.mediconnect.consultation.entity.ConsultationNote;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

public interface ConsultationNoteRepository extends Repository<ConsultationNote, UUID> {
    Optional<ConsultationNote> findByAppointment_Id(UUID appointmentId);
    ConsultationNote save(ConsultationNote record);
}
