package com.mediconnect.doctor.repository;

import com.mediconnect.doctor.entity.DoctorSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorSlotRepository extends JpaRepository<DoctorSlot, UUID> {
    List<DoctorSlot> findByDoctor_User_IdOrderByStartAt(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DoctorSlot s where s.id = :id")
    Optional<DoctorSlot> lockForBooking(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DoctorSlot> findByIdAndDoctor_User_Id(UUID id, UUID userId);

    @Query("""
            select s from DoctorSlot s
            where s.doctor.id = :doctorId
              and s.doctor.verificationStatus = VERIFIED
              and s.doctor.user.accountStatus = ACTIVE
              and s.status = AVAILABLE and s.startAt > :now
            order by s.startAt
            """)
    List<DoctorSlot> findBookable(UUID doctorId, Instant now);
}
