package com.mediconnect.appointment;

import com.mediconnect.appointment.entity.AppointmentStatus;
import com.mediconnect.appointment.service.AppointmentService;
import com.mediconnect.consultation.service.ConsultationService;
import com.mediconnect.consultation.dto.ConsultationDtos.WriteNote;
import org.springframework.web.server.ResponseStatusException;
import static com.mediconnect.consultation.entity.ConsultationSession.Status.*;
import com.mediconnect.doctor.service.DoctorAvailabilityService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class AppointmentTests {
    @org.springframework.beans.factory.annotation.Value("${local.server.port}") int port;
    @Autowired com.mediconnect.security.JwtService tokens;
    @Autowired com.mediconnect.user.repository.UserRepository users;
    @Autowired tools.jackson.databind.ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired AppointmentService visits;
    @Autowired ConsultationService calls;
    @Autowired DoctorAvailabilityService schedule;
    @Autowired TransactionTemplate tx;

    private final UUID doctor = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final UUID slot = UUID.randomUUID();

    // Commit synthetic fixtures so independent booking transactions can see them.
    @BeforeEach
    void setup() {
        tx.executeWithoutResult(t -> {
            for (UUID id : new UUID[]{doctor, patient, other}) {
                db.update("""
                        INSERT INTO users(id, full_name, email, password_hash, role)
                        VALUES (?, 'Test', ?, 'disabled', ?)
                        """, id, id + "@example.invalid", id.equals(doctor) ? "DOCTOR" : "PATIENT");
            }
            db.update("INSERT INTO patient_profiles(id,user_id) VALUES (?,?),(?,?)",
                    UUID.randomUUID(), patient, UUID.randomUUID(), other);
            UUID profile = UUID.randomUUID();
            db.update("""
                    INSERT INTO doctor_profiles(id,user_id,license_number,qualification,
                      experience_years,consultation_fee,verification_status)
                    VALUES (?,?,?,'Test',1,0,'VERIFIED')
                    """, profile, doctor, profile.toString());
            db.update("""
                    INSERT INTO doctor_slots(id,doctor_id,start_at,end_at)
                    VALUES (?,?,now()+interval '1 hour',now()+interval '2 hours')
                    """, slot, profile);
        });
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(t -> {
            db.update("DELETE FROM consultation_notes WHERE appointment_id IN (SELECT id FROM appointments WHERE slot_id=?)", slot);
            db.update("DELETE FROM consultation_sessions WHERE appointment_id IN (SELECT id FROM appointments WHERE slot_id=?)", slot);
            db.update("DELETE FROM appointments WHERE slot_id=?", slot);
            db.update("DELETE FROM doctor_slots WHERE id=?", slot);
            db.update("DELETE FROM doctor_profiles WHERE user_id=?", doctor);
            db.update("DELETE FROM patient_profiles WHERE user_id IN (?,?)", patient, other);
            db.update("DELETE FROM users WHERE id IN (?,?,?)", doctor, patient, other);
        });
    }

    private String slotStatus() {
        return db.queryForObject("SELECT status FROM doctor_slots WHERE id=?", String.class, slot);
    }

    private UUID currentVisit() {
        var id = visits.book(patient, slot, null);
        db.update("UPDATE doctor_slots SET start_at=now()-interval '1 minute' WHERE id=?", slot);
        return id;
    }

    @Test
    void joinOverHttpRequiresApiTokenAndParticipantIdentity() throws Exception {
        var id = currentVisit();
        var uri = java.net.URI.create("http://127.0.0.1:" + port
                + "/api/v1/appointments/" + id + "/consultation/join");
        var request = java.net.http.HttpRequest.newBuilder(uri)
                .POST(java.net.http.HttpRequest.BodyPublishers.noBody());
        var body = java.net.http.HttpResponse.BodyHandlers.ofString();
        try (var client = java.net.http.HttpClient.newHttpClient()) {
            assertEquals(401, client.send(request.build(), body).statusCode());
            request.setHeader("Authorization", "Bearer " + tokens.issue(users.findById(other).orElseThrow()));
            assertEquals(404, client.send(request.build(), body).statusCode());
            request.setHeader("Authorization", "Bearer " + tokens.issue(users.findById(patient).orElseThrow()));
            var result = client.send(request.build(), body);
            assertEquals(200, result.statusCode());
            var roomToken = json.readTree(result.body()).get("roomToken").asString();
            request.setHeader("Authorization", "Bearer " + roomToken);
            assertEquals(401, client.send(request.build(), body).statusCode());
        }
    }

    @Test
    void rejectsEarlyCancelledAndUnrelatedJoins() {
        var id = visits.book(patient, slot, null);
        assertThrows(ResponseStatusException.class, () -> calls.join(id, patient));
        visits.cancel(patient, id, null);
        db.update("UPDATE doctor_slots SET start_at=now()-interval '1 minute' WHERE id=?", slot);
        assertThrows(ResponseStatusException.class, () -> calls.join(id, doctor));
        assertThrows(ResponseStatusException.class, () -> calls.join(id, other));
    }

    @Test
    void failedConnectionDoesNotCompleteVisitAndRetryRotatesRoom() {
        var id = currentVisit();
        var ticket = calls.join(id, patient);
        assertThrows(ResponseStatusException.class, () -> calls.join(id, other));
        assertThrows(ResponseStatusException.class, () -> calls.connected(id, doctor, ticket.roomToken()));
        assertThrows(IllegalStateException.class, () -> calls.end(id, doctor, false));
        assertEquals(FAILED, calls.end(id, doctor, true).status());
        assertEquals(AppointmentStatus.CONFIRMED, visits.listForUser(patient).getFirst().getStatus());
        assertNotEquals(ticket.roomId(), calls.join(id, patient).roomId());
        assertThrows(ResponseStatusException.class, () -> calls.connected(id, patient, ticket.roomToken()));
    }

    @Test
    void onlySharedFinalNotesReachPatient() {
        var id = currentVisit();
        var p = calls.join(id, patient);
        var d = calls.join(id, doctor);
        assertEquals(p.roomId(), d.roomId());
        assertEquals(WAITING, calls.connected(id, patient, p.roomToken()).status());
        assertEquals(ACTIVE, calls.connected(id, doctor, d.roomToken()).status());
        var draft = new WriteNote("Synthetic draft", null, null, null, false);
        var publish = new WriteNote("Synthetic final", null, null, null, true);
        assertThrows(ResponseStatusException.class, () -> calls.write(id, patient, draft));
        calls.write(id, doctor, draft);
        assertThrows(ResponseStatusException.class, () -> calls.read(id, patient));
        assertThrows(ResponseStatusException.class, () -> calls.write(id, doctor, publish));
        assertThrows(ResponseStatusException.class, () -> calls.end(id, patient, false));
        assertEquals(ENDED, calls.end(id, doctor, false).status());
        assertEquals(AppointmentStatus.COMPLETED, visits.listForUser(patient).getFirst().getStatus());
        calls.write(id, doctor, publish);
        assertEquals("Synthetic final", calls.read(id, patient).diagnosis());
        assertThrows(ResponseStatusException.class, () -> calls.read(id, other));
        assertThrows(IllegalStateException.class, () -> calls.write(id, doctor, draft));
        assertThrows(ResponseStatusException.class, () -> calls.join(id, patient));
    }

    @Test
    void simultaneousBookingsHaveOneWinner() throws Exception {
        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> attempt(patient, gate));
            var b = pool.submit(() -> attempt(other, gate));
            assertNotEquals(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        }
        assertEquals(1, visits.listForUser(doctor).size());
        assertEquals("BOOKED", slotStatus());
    }

    private boolean attempt(UUID user, CyclicBarrier gate) throws Exception {
        gate.await(5, TimeUnit.SECONDS);
        try {
            visits.book(user, slot, null);
            return true;
        } catch (IllegalStateException e) {
            assertEquals("Slot unavailable", e.getMessage());
            return false;
        }
    }

    @Test
    void cancellationPreservesHistoryAndOwnership() {
        var id = visits.book(patient, slot, "Test");
        assertTrue(visits.listForUser(other).isEmpty());
        assertThrows(NoSuchElementException.class, () -> visits.cancel(other, id, null));
        assertThrows(IllegalStateException.class, () -> visits.finish(doctor, id, AppointmentStatus.COMPLETED));
        visits.cancel(patient, id, "Unavailable");
        var saved = visits.listForUser(patient).getFirst();
        assertEquals(AppointmentStatus.CANCELLED, saved.getStatus());
        assertNotNull(saved.getCancelledAt());
        assertEquals("Unavailable", saved.getCancellationReason());
        assertEquals("BLOCKED", slotStatus());
        assertThrows(IllegalStateException.class, () -> schedule.setBlocked(doctor, slot, false));
        assertThrows(IllegalStateException.class, () -> visits.book(other, slot, null));
    }

    @Test
    void rollbackRestoresAvailability() {
        tx.executeWithoutResult(t -> {
            visits.book(patient, slot, null);
            assertEquals(1, visits.listForUser(patient).size());
            t.setRollbackOnly();
        });
        assertEquals("AVAILABLE", slotStatus());
        assertTrue(visits.listForUser(patient).isEmpty());
    }

    @Test
    void checksDoctorAndPatientEligibility() {
        db.update("UPDATE doctor_profiles SET verification_status='PENDING' WHERE user_id=?", doctor);
        assertThrows(IllegalStateException.class, () -> visits.book(patient, slot, null));
        db.update("UPDATE doctor_profiles SET verification_status='VERIFIED' WHERE user_id=?", doctor);
        db.update("UPDATE users SET account_status='SUSPENDED' WHERE id=?", patient);
        assertThrows(IllegalStateException.class, () -> visits.book(patient, slot, null));
        assertEquals("AVAILABLE", slotStatus());
    }

    @Test
    void assignedDoctorCanClosePastVisitOnlyOnce() {
        var id = visits.book(patient, slot, null);
        db.update("""
                UPDATE doctor_slots SET start_at=now()-interval '2 hours',
                end_at=now()-interval '1 hour' WHERE id=?
                """, slot);
        assertThrows(NoSuchElementException.class, () -> visits.finish(other, id, AppointmentStatus.COMPLETED));
        assertThrows(IllegalStateException.class, () -> visits.cancel(patient, id, null));
        visits.finish(doctor, id, AppointmentStatus.COMPLETED);
        assertEquals(AppointmentStatus.COMPLETED, visits.listForUser(patient).getFirst().getStatus());
        assertThrows(IllegalStateException.class, () -> visits.finish(doctor, id, AppointmentStatus.NO_SHOW));
    }
}
