package com.mediconnect.patient.repository;



import com.mediconnect.patient.entity.PatientAllergy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PatientAllergyRepository
        extends JpaRepository<PatientAllergy, UUID> {
    java.util.Optional<PatientAllergy> findByIdAndPatient_Id(UUID id, UUID patientId);

    List<PatientAllergy> findAllByPatient_IdOrderByCreatedAtDesc(
            UUID patientId
    );

    boolean existsByPatient_IdAndAllergenIgnoreCase(
            UUID patientId,
            String allergen
    );
}
