package com.mediconnect.consultation.repository;

import com.mediconnect.consultation.entity.ConsultationSession;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

public interface ConsultationSessionRepository extends Repository<ConsultationSession, UUID> {
    Optional<ConsultationSession> findByAppointment_Id(UUID appointmentId);
    ConsultationSession save(ConsultationSession record);
}
