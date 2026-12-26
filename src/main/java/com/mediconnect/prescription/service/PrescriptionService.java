package com.mediconnect.prescription.service;

import com.mediconnect.appointment.entity.*;
import com.mediconnect.appointment.repository.AppointmentRepository;
import com.mediconnect.doctor.entity.VerificationStatus;
import com.mediconnect.prescription.dto.PrescriptionDtos.*;
import com.mediconnect.prescription.entity.Prescription;
import com.mediconnect.prescription.repository.PrescriptionRepository;
import com.mediconnect.notification.service.NotificationService;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class PrescriptionService {
    private final AppointmentRepository appointments;
    private final PrescriptionRepository prescriptions;
    private final EntityManager em;
    private final NotificationService notifications;

    public PrescriptionService(AppointmentRepository appointments, PrescriptionRepository prescriptions,
                               EntityManager em, NotificationService notifications) {
        this.notifications = notifications;
        this.appointments = appointments;
        this.prescriptions = prescriptions;
        this.em = em;
    }

    private void checkVisit(Appointment visit) {
        var slot = visit.getSlot();
        if (slot.getDoctor().getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        var now = Instant.now();
        boolean inProgress = visit.getStatus() == AppointmentStatus.CONFIRMED
                && !now.isBefore(slot.getStartAt()) && now.isBefore(slot.getEndAt());
        if (!inProgress && visit.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ResponseStatusException(CONFLICT);
        }
    }

    public View create(UUID user, UUID appointmentId, String instructions) {
        // Lock the appointment because there is no prescription row to lock yet.
        var visit = appointments.findByIdAndSlot_Doctor_User_Id(appointmentId, user).orElseThrow();
        checkVisit(visit);
        if (prescriptions.existsByAppointment_Id(appointmentId)) throw new ResponseStatusException(CONFLICT);
        return View.from(prescriptions.save(new Prescription(visit, instructions)));
    }

    private Prescription forUpdate(UUID user, UUID id) {
        var p = prescriptions.findByIdAndAppointment_Slot_Doctor_User_Id(id, user).orElseThrow();
        checkVisit(p.getAppointment());
        return p;
    }

    public View add(UUID user, UUID id, ItemInput input) {
        var p = forUpdate(user, id);
        p.add(input.medicineName(), input.dosage(), input.frequency(), input.duration(), input.instructions());
        em.flush(); // Persist the new child so its generated UUID appears in the response.
        return View.from(p);
    }

    public View edit(UUID user, UUID id, UUID itemId, ItemInput input) {
        var p = forUpdate(user, id);
        p.edit(itemId, input.medicineName(), input.dosage(), input.frequency(), input.duration(), input.instructions());
        return View.from(p);
    }

    public View issue(UUID user, UUID id) {
        var p = forUpdate(user, id);
        if (p.getAppointment().getStatus() != AppointmentStatus.COMPLETED) {
            throw new ResponseStatusException(CONFLICT);
        }
        p.issue();
        notifications.prescriptionIssued(p.getAppointment().getPatient().getUser().getId());
        return View.from(p);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<View> forDoctor(UUID user, UUID visitId) {
        return prescriptions.findByAppointment_IdAndAppointment_Slot_Doctor_User_Id(visitId, user).map(View::from);
    }

    @Transactional(readOnly = true)
    public View read(UUID user, UUID id) {
        var p = prescriptions.findById(id).orElseThrow();
        var visit = p.getAppointment();
        boolean owner = visit.getPatient().getUser().getId().equals(user)
                && p.getStatus() == Prescription.Status.ISSUED;
        if (!owner && !visit.getSlot().getDoctor().getUser().getId().equals(user)) {
            throw new NoSuchElementException();
        }
        return View.from(p);
    }

    @Transactional(readOnly = true)
    public List<View> issued(UUID user) {
        return prescriptions.findAllByAppointment_Patient_User_IdAndStatusOrderByIssuedAtDesc(
                user, Prescription.Status.ISSUED).stream().map(View::from).toList();
    }
}
