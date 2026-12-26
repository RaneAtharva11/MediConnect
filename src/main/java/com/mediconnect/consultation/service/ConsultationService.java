package com.mediconnect.consultation.service;

import com.mediconnect.appointment.entity.*;
import com.mediconnect.appointment.repository.AppointmentRepository;
import com.mediconnect.consultation.dto.ConsultationDtos.*;
import com.mediconnect.consultation.entity.*;
import com.mediconnect.consultation.repository.*;
import com.mediconnect.doctor.entity.VerificationStatus;
import com.mediconnect.security.JwtService;
import com.mediconnect.user.entity.AccountStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static com.mediconnect.consultation.entity.ConsultationSession.Status.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class ConsultationService {
    private final AppointmentRepository appointments;
    private final ConsultationSessionRepository sessions;
    private final ConsultationNoteRepository notes;
    private final JwtService tokens;
    private final int graceMinutes;

    public ConsultationService(AppointmentRepository appointments, ConsultationSessionRepository sessions,
                               ConsultationNoteRepository notes, JwtService tokens,
                               @Value("${consultation.join-grace-minutes:0}") int graceMinutes) {
        this.appointments = appointments;
        this.sessions = sessions;
        this.notes = notes;
        this.tokens = tokens;
        this.graceMinutes = graceMinutes;
    }

    private Appointment participant(UUID id, UUID user) {
        return appointments.lockForParticipant(id, user)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private boolean doctor(Appointment visit, UUID user) {
        return visit.getSlot().getDoctor().getUser().getId().equals(user);
    }

    private Appointment assignedDoctor(UUID id, UUID user) {
        var visit = participant(id, user);
        if (!doctor(visit, user) || visit.getSlot().getDoctor().getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return visit;
    }

    private Instant checkWindow(Appointment visit) {
        var slot = visit.getSlot();
        var now = Instant.now();
        var until = slot.getEndAt().plus(graceMinutes, ChronoUnit.MINUTES);
        if (visit.getStatus() != AppointmentStatus.CONFIRMED || now.isBefore(slot.getStartAt())
                || !now.isBefore(until)) throw new ResponseStatusException(CONFLICT);
        if (slot.getDoctor().getVerificationStatus() != VerificationStatus.VERIFIED
                || slot.getDoctor().getUser().getAccountStatus() != AccountStatus.ACTIVE
                || visit.getPatient().getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return until;
    }

    public Join join(UUID id, UUID user) {
        var visit = participant(id, user);
        var until = checkWindow(visit);
        var session = sessions.findByAppointment_Id(id)
                .orElseGet(() -> sessions.save(new ConsultationSession(visit)));
        if (session.getStatus() == FAILED) session.retry();
        if (session.getStatus() == ENDED) throw new ResponseStatusException(CONFLICT);
        var expiry = Instant.now().plusSeconds(120);
        if (until.isBefore(expiry)) expiry = until;
        expiry = expiry.truncatedTo(ChronoUnit.SECONDS);
        String room = session.getRoomId();
        return new Join(room, tokens.issueRoomToken(user, room, expiry), expiry);
    }

    private ConsultationSession session(UUID id) {
        return sessions.findByAppointment_Id(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public record Admission(String room, boolean doctor, Instant until) {}

    public Admission authorizeSocket(UUID id, UUID user, String ticket) {
        var visit = participant(id, user);
        var until = checkWindow(visit);
        var session = session(id);
        if ((session.getStatus() != WAITING && session.getStatus() != ACTIVE)
                || !tokens.allowsRoom(ticket, user, session.getRoomId())) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return new Admission(session.getRoomId(), doctor(visit, user), until);
    }

    public ConsultationSession.Status socketStatus(UUID id, UUID user, String room) {
        var visit = participant(id, user);
        var session = session(id);
        // Retrying a failed call rotates the room, even for the same appointment.
        if (!session.getRoomId().equals(room)) return FAILED;
        if (session.getStatus() == WAITING || session.getStatus() == ACTIVE) checkWindow(visit);
        return session.getStatus();
    }

    public Session connected(UUID id, UUID user, String token) {
        var visit = participant(id, user);
        checkWindow(visit);
        var session = session(id);
        if (!tokens.allowsRoom(token, user, session.getRoomId())) throw new ResponseStatusException(FORBIDDEN);
        session.connected(doctor(visit, user));
        return view(session);
    }

    public Session metadata(UUID id, UUID user) {
        participant(id, user);
        return view(session(id));
    }

    public Session end(UUID id, UUID user, boolean failed) {
        var visit = assignedDoctor(id, user);
        if (visit.getStatus() != AppointmentStatus.CONFIRMED) throw new ResponseStatusException(CONFLICT);
        var session = session(id);
        session.close(failed);
        // Only an explicit, successful end closes the appointment.
        if (!failed) visit.finish(AppointmentStatus.COMPLETED);
        return view(session);
    }

    private Session view(ConsultationSession s) {
        return new Session(s.getStatus(), s.getStartedAt(), s.getEndedAt());
    }

    public Note write(UUID id, UUID user, WriteNote input) {
        var visit = assignedDoctor(id, user);
        var state = session(id).getStatus();
        boolean completed = state == ENDED && visit.getStatus() == AppointmentStatus.COMPLETED;
        if (!completed && (state != ACTIVE || input.finalizeAndShare()
                || visit.getStatus() != AppointmentStatus.CONFIRMED)) throw new ResponseStatusException(CONFLICT);
        var note = notes.findByAppointment_Id(id).orElseGet(() -> notes.save(new ConsultationNote(visit)));
        note.write(input.diagnosis(), input.symptoms(), input.treatmentPlan(),
                input.followUpDate(), input.finalizeAndShare());
        return view(note);
    }

    public Note read(UUID id, UUID user) {
        var visit = participant(id, user);
        var note = notes.findByAppointment_Id(id)
                .filter(n -> doctor(visit, user) || n.getFinalizedAt() != null)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return view(note);
    }

    private Note view(ConsultationNote n) {
        return new Note(n.getDiagnosis(), n.getSymptoms(), n.getTreatmentPlan(),
                n.getFollowUpDate(), n.getFinalizedAt());
    }
}
