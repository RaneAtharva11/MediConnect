package com.mediconnect.patient.repository;



import com.mediconnect.patient.entity.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PatientProfileRepository
        extends JpaRepository<PatientProfile, UUID> {

    Optional<PatientProfile> findByUser_Id(UUID userId);

    boolean existsByUser_Id(UUID userId);
}