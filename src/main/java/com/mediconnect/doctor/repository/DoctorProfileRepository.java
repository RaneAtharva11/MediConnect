package com.mediconnect.doctor.repository;

import com.mediconnect.doctor.entity.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.time.Instant;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, UUID> {
    @Query("""
            select d from DoctorProfile d join fetch d.user u
            where d.verificationStatus = VERIFIED and u.accountStatus = ACTIVE and u.role = DOCTOR
              and locate(lower(:name), lower(u.fullName)) > 0
              and (:specialty = '' or exists (select ds.id from DoctorSpecialization ds
                   where ds.doctor = d and lower(ds.specialization.name) = lower(:specialty)))
              and (:filterDate = false or exists (select s.id from DoctorSlot s where s.doctor = d
                   and s.status = AVAILABLE and s.startAt > :now and s.startAt >= :start and s.startAt < :endTime))
            order by u.fullName, d.id
            """)
    List<DoctorProfile> search(String name, String specialty, boolean filterDate, Instant now,
                               Instant start, Instant endTime, Pageable page);
    Optional<DoctorProfile> findByUser_Id(UUID userId);

    boolean existsByLicenseNumber(String licenseNumber);
}
