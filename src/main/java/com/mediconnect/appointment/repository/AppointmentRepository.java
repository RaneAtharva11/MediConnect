package com.mediconnect.appointment.repository;

import com.mediconnect.appointment.entity.Appointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Keep historical visits. No delete operation is exposed here.
public interface AppointmentRepository extends Repository<Appointment, UUID> {
    Appointment save(Appointment appointment);

    // Serialize session and note changes even before their first row exists.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select a from Appointment a where a.id = :id
            and (a.patient.user.id = :userId or a.slot.doctor.user.id = :userId)
            """)
    Optional<Appointment> lockForParticipant(UUID id, UUID userId);
    boolean existsBySlot_Id(UUID slotId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Appointment> findByIdAndPatient_User_Id(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Appointment> findByIdAndSlot_Doctor_User_Id(UUID id, UUID userId);

    @Query("""
            select a from Appointment a join fetch a.slot s
            where a.patient.user.id = :userId or s.doctor.user.id = :userId
            order by s.startAt desc
            """)
    List<Appointment> findForParticipant(UUID userId);
}
