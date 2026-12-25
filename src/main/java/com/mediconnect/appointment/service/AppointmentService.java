package com.mediconnect.appointment.service;

import com.mediconnect.appointment.entity.Appointment;
import com.mediconnect.appointment.entity.AppointmentStatus;
import com.mediconnect.appointment.repository.AppointmentRepository;
import com.mediconnect.doctor.entity.VerificationStatus;
import com.mediconnect.doctor.repository.DoctorSlotRepository;
import com.mediconnect.patient.repository.PatientProfileRepository;
import com.mediconnect.notification.service.NotificationService;
import com.mediconnect.user.entity.AccountStatus;
import com.mediconnect.user.entity.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AppointmentService {
    private final PatientProfileRepository patients;
    private final DoctorSlotRepository slots;
    private final AppointmentRepository appointments;
    private final NotificationService notifications;

    public AppointmentService(PatientProfileRepository patients, DoctorSlotRepository slots,
                              AppointmentRepository appointments, NotificationService notifications) {
        this.notifications = notifications;
        this.patients = patients;
        this.slots = slots;
        this.appointments = appointments;
    }

    // User IDs must come from the authenticated principal when the API is connected.
    public UUID book(UUID userId, UUID slotId, String reason) {
        var patient = patients.findByUser_Id(userId).orElseThrow();
        if (patient.getUser().getRole() != Role.PATIENT ||
                patient.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Active patient required");
        }

        // Read availability only after obtaining the lock. A second request waits here.
        var slot = slots.lockForBooking(slotId).orElseThrow();
        var doctor = slot.getDoctor();
        if (doctor.getVerificationStatus() != VerificationStatus.VERIFIED ||
                doctor.getUser().getRole() != Role.DOCTOR ||
                doctor.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Doctor unavailable");
        }
        var visit = appointments.save(new Appointment(patient, slot, reason));
        notifications.appointmentChanged(visit);
        return visit.getId();
    }

    public void cancel(UUID patientUserId, UUID appointmentId, String explanation) {
        var visit = appointments.findByIdAndPatient_User_Id(appointmentId, patientUserId).orElseThrow();
        visit.cancel(explanation);
        notifications.appointmentChanged(visit);
    }

    public void finish(UUID doctorUserId, UUID appointmentId, AppointmentStatus outcome) {
        appointments.findByIdAndSlot_Doctor_User_Id(appointmentId, doctorUserId)
                .orElseThrow().finish(outcome);
    }

    @Transactional(readOnly = true)
    public List<Appointment> listForUser(UUID userId) {
        return appointments.findForParticipant(userId);
    }
}
