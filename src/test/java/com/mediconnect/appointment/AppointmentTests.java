package com.mediconnect.appointment;

import com.mediconnect.appointment.entity.AppointmentStatus;
import com.mediconnect.appointment.service.AppointmentService;
import com.mediconnect.document.service.DocumentService;
import com.mediconnect.document.entity.MedicalDocument.Type;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import java.nio.file.*;
import java.net.http.*;
import java.util.Base64;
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
    @Autowired DocumentService documents;
    @org.junit.jupiter.api.io.TempDir static Path storage;

    @DynamicPropertySource
    static void isolateStorage(DynamicPropertyRegistry props) {
        String key = Base64.getEncoder().encodeToString(new java.security.SecureRandom().generateSeed(32));
        props.add("STORAGE_ENCRYPTION_KEY", () -> key);
        props.add("STORAGE_BUCKET", () -> "");
        props.add("STORAGE_ENDPOINT", () -> "");
        props.add("storage.directory", () -> storage.toString());
    }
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
            db.update("DELETE FROM notifications WHERE user_id IN (?,?,?)", doctor, patient, other);
            db.update("""
                    DELETE FROM prescription_items WHERE prescription_id IN
                    (SELECT p.id FROM prescriptions p JOIN appointments a ON a.id=p.appointment_id WHERE a.slot_id=?)
                    """, slot);
            db.update("DELETE FROM prescriptions WHERE appointment_id IN (SELECT id FROM appointments WHERE slot_id=?)", slot);
            db.update("DELETE FROM medical_documents WHERE uploaded_by IN (?,?,?)", doctor, patient, other);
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

    private MockMultipartFile image() throws Exception {
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, 1), "png", out);
        return new MockMultipartFile("file", "../sample.png", "image/png", out.toByteArray());
    }

    @Test
    void doctorAccessIsScopedToTheLinkedVisit() throws Exception {
        var visit = visits.book(patient, slot, null);
        var profile = db.queryForObject("SELECT id FROM patient_profiles WHERE user_id=?", UUID.class, patient);
        var file = image();
        var doc = documents.upload(doctor, profile, visit, Type.REPORT, file);
        assertEquals(doctor, doc.uploadedBy());
        assertEquals("sample.png", doc.documentName());
        assertArrayEquals(file.getBytes(), documents.download(patient, doc.id()).data());
        assertEquals(doc.id(), documents.metadata(doctor, doc.id()).id());
        assertThrows(ResponseStatusException.class, () -> documents.download(other, doc.id()));
        assertThrows(ResponseStatusException.class, () -> documents.upload(doctor, other, visit, Type.REPORT, file));
        assertThrows(ResponseStatusException.class, () -> documents.upload(other, null, visit, Type.REPORT, file));
        visits.cancel(patient, visit, null);
        assertThrows(ResponseStatusException.class, () -> documents.download(doctor, doc.id()));
        assertEquals(1, documents.list(patient).size());
    }

    @Test
    void rejectsSpoofedContentAndCleansUpRolledBackObjects() throws Exception {
        var fake = new MockMultipartFile("file", "fake.pdf", "application/pdf", new byte[]{1, 2});
        assertThrows(ResponseStatusException.class, () -> documents.upload(patient, null, null, Type.REPORT, fake));
        var file = image();
        tx.executeWithoutResult(t -> {
            var doc = documents.upload(patient, null, null, Type.XRAY, file);
            assertEquals(1, documents.list(patient).size());
            t.setRollbackOnly();
        });
        assertTrue(documents.list(patient).isEmpty());
    }

    @Test
    void privateUploadAndDownloadOverHttp() throws Exception {
        var file = image();
        String base = "http://127.0.0.1:" + port + "/api/v1/";
        String auth = "Bearer " + tokens.issue(users.findById(patient).orElseThrow());
        var payload = HttpRequest.BodyPublishers.concat(
                HttpRequest.BodyPublishers.ofString("--abc\r\nContent-Disposition: form-data; name=\"file\"; filename=\"sample.png\"\r\nContent-Type: image/png\r\n\r\n"),
                HttpRequest.BodyPublishers.ofByteArray(file.getBytes()),
                HttpRequest.BodyPublishers.ofString("\r\n--abc--\r\n"));
        try (var client = HttpClient.newHttpClient()) {
            var upload = HttpRequest.newBuilder(java.net.URI.create(base + "patients/me/documents?documentType=REPORT"))
                    .header("Authorization", auth).header("Content-Type", "multipart/form-data; boundary=abc")
                    .POST(payload).build();
            var result = client.send(upload, HttpResponse.BodyHandlers.ofString());
            assertEquals(201, result.statusCode());
            assertFalse(result.body().contains("storageKey"));
            var id = UUID.fromString(json.readTree(result.body()).get("id").asString());
            var key = db.queryForObject("SELECT storage_key FROM medical_documents WHERE id=?", String.class, id);
            var path = storage.resolve(key + ".bin");
            assertFalse(java.util.Arrays.equals(file.getBytes(), Files.readAllBytes(path)));
            var get = HttpRequest.newBuilder(java.net.URI.create(base + "documents/" + id + "/download"));
            var handler = HttpResponse.BodyHandlers.ofByteArray();
            assertEquals(401, client.send(get.build(), handler).statusCode());
            assertArrayEquals(file.getBytes(), client.send(get.setHeader("Authorization", auth).build(), handler).body());
            get.setHeader("Authorization", "Bearer " + tokens.issue(users.findById(doctor).orElseThrow()));
            assertEquals(404, client.send(get.build(), handler).statusCode());
        }
    }

    private String apiRequest(UUID user, String method, String path, String body, int expected) throws Exception {
        var request = HttpRequest.newBuilder(java.net.URI.create("http://127.0.0.1:" + port + "/api/v1/" + path))
                .header("Authorization", "Bearer " + tokens.issue(users.findById(user).orElseThrow()))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(expected, response.statusCode(), method + " " + path);
            return response.body();
        }
    }

    @Test
    void notificationInboxIsPrivateAndReadTimeIsStable() throws Exception {
        var visit = visits.book(patient, slot, "private reason");
        var inbox = apiRequest(patient, "GET", "notifications", null, 200);
        assertFalse(inbox.contains("private reason"));
        var first = json.readTree(inbox).get(0);
        assertEquals("APPOINTMENT_CONFIRMED", first.get("notificationType").asString());
        assertFalse(first.get("isRead").asBoolean());
        assertEquals("[]", apiRequest(other, "GET", "notifications", null, 200));
        String read = "notifications/" + first.get("id").asString() + "/read";
        apiRequest(doctor, "PATCH", read, null, 404);
        assertEquals("{\"unreadCount\":1}", apiRequest(patient, "GET", "notifications/unread-count", null, 200));
        var result = apiRequest(patient, "PATCH", read, null, 200);
        assertTrue(json.readTree(result).get("isRead").asBoolean());
        assertEquals(result, apiRequest(patient, "PATCH", read, null, 200));
        assertEquals("{\"unreadCount\":0}", apiRequest(patient, "GET", "notifications/unread-count", null, 200));
        visits.cancel(patient, visit, "private explanation");
        for (var user : java.util.List.of(patient, doctor)) {
            var latest = apiRequest(user, "GET", "notifications?size=1", null, 200);
            assertFalse(latest.contains("private explanation"));
            assertEquals(1, json.readTree(latest).size());
            assertTrue(latest.contains("APPOINTMENT_CANCELLED"));
            assertTrue(apiRequest(user, "GET", "notifications?page=1&size=1", null, 200)
                    .contains("APPOINTMENT_CONFIRMED"));
        }
        apiRequest(patient, "GET", "notifications?size=101", null, 400);
    }

    private static final String ITEM = """
            {"medicineName":"Synthetic item","dosage":"Test amount","frequency":"Test schedule","duration":"Test period"}
            """;

    @Test
    void prescriptionLifecycleAndVisibility() throws Exception {
        var visit = currentVisit();
        String create = "appointments/" + visit + "/prescriptions";
        apiRequest(patient, "POST", create, "{}", 404);
        var draft = json.readTree(apiRequest(doctor, "POST", create, "{}", 201));
        String path = "prescriptions/" + draft.get("id").asString();
        apiRequest(doctor, "POST", create, "{}", 409);
        apiRequest(patient, "GET", path, null, 404);
        assertEquals("[]", apiRequest(patient, "GET", "patients/me/prescriptions", null, 200));
        apiRequest(doctor, "POST", path + "/items", "{}", 400);
        var added = json.readTree(apiRequest(doctor, "POST", path + "/items", ITEM, 201));
        String item = path + "/items/" + added.get("items").get(0).get("id").asString();
        apiRequest(doctor, "PATCH", item, "{\"dosage\":\"Revised test amount\"}", 200);
        apiRequest(doctor, "POST", path + "/issue", null, 409);
        visits.finish(doctor, visit, AppointmentStatus.COMPLETED);
        apiRequest(patient, "POST", path + "/issue", null, 404);
        apiRequest(doctor, "POST", path + "/issue", null, 200);
        apiRequest(doctor, "PATCH", item, ITEM, 409);
        apiRequest(doctor, "POST", path + "/items", ITEM, 409);
        apiRequest(doctor, "POST", path + "/issue", null, 409);
        apiRequest(other, "GET", path, null, 404);
        var issued = json.readTree(apiRequest(patient, "GET", path, null, 200));
        assertEquals("ISSUED", issued.get("status").asString());
        var alerts = json.readTree(apiRequest(patient, "GET", "notifications", null, 200));
        assertEquals(2, alerts.size());
        assertEquals("PRESCRIPTION_ISSUED", alerts.get(0).get("notificationType").asString());
        assertFalse(apiRequest(doctor, "GET", "notifications", null, 200).contains("PRESCRIPTION_ISSUED"));
        assertEquals("Revised test amount", issued.get("items").get(0).get("dosage").asString());
        assertEquals(1, json.readTree(apiRequest(patient, "GET", "patients/me/prescriptions", null, 200)).size());
    }

    @Test
    void noEmptyPrescriptionOrUnverifiedAuthor() throws Exception {
        var visit = currentVisit();
        visits.finish(doctor, visit, AppointmentStatus.COMPLETED);
        var draft = json.readTree(apiRequest(doctor, "POST", "appointments/" + visit + "/prescriptions", null, 201));
        String path = "prescriptions/" + draft.get("id").asString();
        apiRequest(doctor, "POST", path + "/issue", null, 409);
        db.update("UPDATE doctor_profiles SET verification_status='REJECTED' WHERE user_id=?", doctor);
        apiRequest(doctor, "POST", path + "/items", ITEM, 403);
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
        assertEquals(0, db.queryForObject("SELECT count(*) FROM notifications WHERE user_id IN (?,?)",
                Integer.class, patient, doctor));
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
