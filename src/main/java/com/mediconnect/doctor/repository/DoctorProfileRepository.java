package com.mediconnect.doctor.repository;

import com.mediconnect.doctor.entity.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, UUID> {
    Optional<DoctorProfile> findByUser_Id(UUID userId);

    boolean existsByLicenseNumber(String licenseNumber);
}
