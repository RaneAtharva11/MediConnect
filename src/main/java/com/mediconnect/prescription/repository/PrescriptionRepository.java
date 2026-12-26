package com.mediconnect.prescription.repository;

import com.mediconnect.prescription.entity.Prescription;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;
import java.util.*;

public interface PrescriptionRepository extends Repository<Prescription, UUID> {
    Prescription save(Prescription prescription);
    boolean existsByAppointment_Id(UUID appointmentId);
    Optional<Prescription> findById(UUID id);
    Optional<Prescription> findByAppointment_IdAndAppointment_Slot_Doctor_User_Id(UUID visitId, UUID doctorUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Prescription> findByIdAndAppointment_Slot_Doctor_User_Id(UUID id, UUID doctorUserId);

    List<Prescription> findAllByAppointment_Patient_User_IdAndStatusOrderByIssuedAtDesc(
            UUID userId, Prescription.Status status);
}
