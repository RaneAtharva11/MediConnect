package com.mediconnect.doctor.repository;

import com.mediconnect.doctor.entity.DoctorSpecialization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoctorSpecializationRepository extends JpaRepository<DoctorSpecialization, UUID> {
    java.util.Optional<DoctorSpecialization> findByDoctor_IdAndSpecialization_Id(UUID doctorId, UUID specializationId);
    List<DoctorSpecialization> findAllByDoctor_Id(UUID doctorId);

    List<DoctorSpecialization> findAllBySpecialization_Id(UUID specializationId);

    boolean existsByDoctor_IdAndSpecialization_Id(UUID doctorId, UUID specializationId);
}
