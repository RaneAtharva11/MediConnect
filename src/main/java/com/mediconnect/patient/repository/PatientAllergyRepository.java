package com.mediconnect.patient.repository;



import com.mediconnect.patient.entity.PatientAllergy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PatientAllergyRepository
        extends JpaRepository<PatientAllergy, UUID> {

    List<PatientAllergy> findAllByPatient_IdOrderByCreatedAtDesc(
            UUID patientId
    );

    boolean existsByPatient_IdAndAllergenIgnoreCase(
            UUID patientId,
            String allergen
    );
}