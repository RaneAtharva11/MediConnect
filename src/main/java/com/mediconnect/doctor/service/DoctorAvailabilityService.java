package com.mediconnect.doctor.service;

import com.mediconnect.appointment.repository.AppointmentRepository;
import com.mediconnect.doctor.entity.DoctorSlot;
import com.mediconnect.doctor.repository.DoctorProfileRepository;
import com.mediconnect.doctor.repository.DoctorSlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@Transactional
public class DoctorAvailabilityService {
    private final DoctorProfileRepository doctors;
    private final DoctorSlotRepository slots;
    private final AppointmentRepository appointments;

    public DoctorAvailabilityService(DoctorProfileRepository doctors, DoctorSlotRepository slots,
                                     AppointmentRepository appointments) {
        this.appointments = appointments;
        this.doctors = doctors;
        this.slots = slots;
    }

    // The caller must supply the authenticated user's ID, never a request body ID.
    public DoctorSlot create(UUID userId, Instant start, Instant end) {
        var doctor = doctors.findByUser_Id(userId).orElseThrow();
        var slot = new DoctorSlot(doctor, start, end);
        requireFuture(slot);
        return slots.saveAndFlush(slot);
    }

    public void setBlocked(UUID userId, UUID slotId, boolean blocked) {
        // Lock until commit so a concurrent booking cannot be overwritten.
        var slot = slots.findByIdAndDoctor_User_Id(slotId, userId)
                .orElseThrow(() -> new NoSuchElementException("Slot not found for this doctor"));
        requireFuture(slot);
        // A cancelled visit still owns its unique slot_id.
        if (!blocked && appointments.existsBySlot_Id(slotId)) {
            throw new IllegalStateException("Slot has appointment history");
        }
        slot.setBlocked(blocked);
    }

    @Transactional(readOnly = true)
    public List<DoctorSlot> findBookable(UUID doctorId) {
        return slots.findBookable(doctorId, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<DoctorSlot> own(UUID userId) {
        return slots.findByDoctor_User_IdOrderByStartAt(userId);
    }

    public void remove(UUID userId, UUID slotId) {
        var slot = slots.findByIdAndDoctor_User_Id(slotId, userId).orElseThrow();
        requireFuture(slot);
        if (slot.getStatus() == com.mediconnect.doctor.entity.SlotStatus.BOOKED
                || appointments.existsBySlot_Id(slotId)) throw new IllegalStateException("Reserved slot");
        slots.delete(slot);
    }

    private void requireFuture(DoctorSlot slot) {
        if (!slot.getStartAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("Slot must start in the future");
        }
    }
}
