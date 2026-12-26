package com.mediconnect;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.*;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "RESET_URL=https://example.invalid/reset", "RESET_FROM=test@example.invalid"})
class WorkflowTests {
    @MockitoBean MailSender mail;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Value("${local.server.port}") int port;
    private final HttpClient client = HttpClient.newHttpClient();
    private final Map<String,String> vars = new HashMap<>();
    private final String run = UUID.randomUUID().toString();

    @BeforeEach
    void prepare() {
        vars.put("runId", run);
        vars.put("testPassword", UUID.randomUUID().toString());
        var start = Instant.now().plusSeconds(600);
        vars.put("startAt", start.toString());
        vars.put("day", start.toString().substring(0,10));
        vars.put("endAt", start.plusSeconds(1800).toString());
        vars.put("nextStart", start.plusSeconds(3600).toString());
        vars.put("nextEnd", start.plusSeconds(5400).toString());
        vars.put("lastEnd", start.plusSeconds(7200).toString());
    }

    private String expand(String value) {
        for (var entry : vars.entrySet()) value = value.replace("{{" + entry.getKey() + "}}", entry.getValue());
        assertFalse(value.contains("{{"), "Missing collection variable");
        return value;
    }

    private JsonNode send(String method, String path, String body, String auth, int code) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + expand(path)));
        if (auth != null) req.header("Authorization", expand(auth));
        if (body != null) req.header("Content-Type","application/json");
        req.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(expand(body)));
        var response = client.send(req.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(code, response.statusCode(), method + " " + path);
        return response.body().isBlank() ? null : json.readTree(response.body());
    }

    @Test
    void collectionWorkflow() throws Exception {
        var collection = json.readTree(Files.readString(Path.of("postman/MediConnect.postman_collection.json")));
        for (var folder : collection.get("item")) {
            for (var item : folder.get("item")) replay(item);
        }
        assertEquals(1, db.queryForObject("SELECT count(*) FROM appointments WHERE id=? AND status='CANCELLED'",
                Integer.class, UUID.fromString(vars.get("secondVisit"))));
    }

    private void replay(JsonNode item) throws Exception {
        var name = item.get("name").asString();
        var request = item.get("request");
        if (name.equals("Verified profile")) {
            send("GET", "doctors/{{doctorId}}", null, "Bearer {{patientToken}}", 404);
            db.update("UPDATE doctor_profiles SET verification_status='VERIFIED' WHERE license_number=?", "TEST-" + run);
        }
        if (name.equals("Join patient")) {
            // Advance only this synthetic visit instead of waiting for a wall-clock boundary.
            db.update("UPDATE doctor_slots SET start_at=now()-interval '1 minute' WHERE id=?", UUID.fromString(vars.get("slotId")));
        }
        String auth = null;
        for (var h : request.get("header")) {
            if ("Authorization".equals(h.get("key").asString())) auth = h.get("value").asString();
        }
        var test = item.get("event").get(item.get("event").size()-1).at("/script/exec/0").asString();
        int expected = Integer.parseInt(test.substring(test.indexOf("HTTP ") + 5, test.indexOf("HTTP ") + 8));
        var result = send(request.get("method").asString(), request.get("url").asString().substring("{{baseUrl}}/".length()),
                request.has("body") ? request.at("/body/raw").asString() : null, auth, expected);
        switch (name) {
            case "Login patient" -> vars.put("patientToken", result.at("/accessToken").asString());
            case "Login doctor" -> vars.put("doctorToken", result.at("/accessToken").asString());
            case "Update patient" -> vars.put("patientId", result.at("/patientId").asString());
            case "Add allergy" -> vars.put("allergyId", result.at("/id").asString());
            case "Update doctor" -> vars.put("doctorId", result.at("/id").asString());
            case "Catalog" -> vars.put("specialtyId", result.at("/0/id").asString());
            case "Create slot" -> vars.put("slotId", result.at("/id").asString());
            case "Book appointment" -> vars.put("appointmentId", result.at("/appointmentId").asString());
            case "Join patient" -> vars.put("patientRoom", result.at("/roomToken").asString());
            case "Join doctor" -> vars.put("doctorRoom", result.at("/roomToken").asString());
            case "Draft prescription" -> vars.put("prescriptionId", result.at("/id").asString());
            case "Add item" -> vars.put("itemId", result.at("/items/0/id").asString());
            case "Inbox" -> vars.put("notificationId", result.at("/0/id").asString());
            case "Create second slot" -> vars.put("secondSlot", result.at("/id").asString());
            case "Book second visit" -> vars.put("secondVisit", result.at("/appointmentId").asString());
            case "Create unused slot" -> vars.put("unused", result.at("/id").asString());
            case "Search by name and available date", "Find slots", "Prescription history" -> assertEquals(1, result.size());
            case "Session" -> assertEquals("ACTIVE", result.get("status").asString());
            case "Issue" -> assertEquals("ISSUED", result.get("status").asString());
            case "Visit details" -> {
                assertEquals(vars.get("appointmentId"), result.get("appointmentId").asString());
                send("DELETE", "doctors/me/slots/{{slotId}}", null, "Bearer {{doctorToken}}", 409);
                send("POST", "appointments", "{\"slotId\":\"{{slotId}}\"}", "Bearer {{doctorToken}}", 403);
            }
        }
    }

    @Test
    void recoveryIsSingleUseAndInvalidatesLogin() throws Exception {
        String email = "patient-" + run + "@example.invalid";
        String credentials = "{\"email\":\"" + email + "\",\"password\":\"{{testPassword}}\"}";
        send("POST", "auth/register/patient", json.writeValueAsString(Map.of(
                "fullName", "Test", "email", email, "password", vars.get("testPassword"))), null, 201);
        var login = send("POST","auth/login",credentials,null,200);
        send("POST","auth/forgot-password","{\"email\":\"" + email + "\"}",null,202);
        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        String token = captor.getValue().getText().split("#token=")[1];
        var body = json.writeValueAsString(Map.of("token", token, "newPassword", UUID.randomUUID().toString()));
        send("POST","auth/reset-password",body,null,204);
        send("POST","auth/reset-password",body,null,400);
        send("GET","patients/me",null,"Bearer " + login.get("accessToken").asString(),401);
    }

    @AfterEach
    void cleanup() {
        client.close();
        // All rows below belong to the unique synthetic accounts created by this run.
        String email = "patient-" + run + "@example.invalid";
        String doctor = "doctor-" + run + "@example.invalid";
        String patient = "SELECT id FROM patient_profiles WHERE user_id IN (SELECT id FROM users WHERE email=?)";
        String visits = "SELECT id FROM appointments WHERE patient_id IN (" + patient + ")";
        db.update("DELETE FROM prescription_items WHERE prescription_id IN (SELECT id FROM prescriptions WHERE appointment_id IN (" + visits + "))", email);
        for (String table : List.of("prescriptions", "consultation_notes", "consultation_sessions")) {
            db.update("DELETE FROM " + table + " WHERE appointment_id IN (" + visits + ")", email);
        }
        db.update("DELETE FROM appointments WHERE patient_id IN (" + patient + ")", email);
        db.update("DELETE FROM patient_allergies WHERE patient_id IN (" + patient + ")", email);
        db.update("DELETE FROM patient_profiles WHERE id IN (" + patient + ")", email);
        for (String table : List.of("doctor_specializations", "doctor_slots")) {
            db.update("DELETE FROM " + table + " WHERE doctor_id IN (SELECT id FROM doctor_profiles WHERE license_number=?)", "TEST-" + run);
        }
        db.update("DELETE FROM doctor_profiles WHERE license_number=?", "TEST-" + run);
        db.update("DELETE FROM notifications WHERE user_id IN (SELECT id FROM users WHERE email IN (?,?))", email, doctor);
        db.update("DELETE FROM users WHERE email IN (?,?)", email, doctor);
    }
}
