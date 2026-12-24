package com.mediconnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

// Start the real web server on a free port to avoid conflicts with IntelliJ.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class MediconnectApplicationTests {

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    private final HttpClient client = HttpClient.newHttpClient();
    private final String email = UUID.randomUUID() + "@example.invalid";
    private final String password = UUID.randomUUID().toString();

    @org.junit.jupiter.api.AfterEach
    void cleanup() {
        client.close();
        db.update("DELETE FROM patient_profiles WHERE user_id IN (SELECT id FROM users WHERE email=?)", email);
        db.update("DELETE FROM doctor_profiles WHERE user_id IN (SELECT id FROM users WHERE email=?)", email);
        db.update("DELETE FROM users WHERE email=?", email);
    }

    private String call(String path, String body, String token, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path));
        if (body != null) {
            request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        }
        if (token != null) request.header("Authorization", "Bearer " + token);
        var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), path);
        return response.body();
    }

    private String credentials() {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private String login() throws Exception {
        return json.readTree(call("auth/login", credentials(), null, 200)).get("accessToken").asString();
    }

    @Test
    void patientLoginAndLogout() throws Exception {
        call("patients/me", null, null, 401);
        String body = """
                {"email":"%s","password":"%s","fullName":"Test Patient","role":"DOCTOR"}
                """.formatted(email, password);
        call("auth/register/patient", body, null, 201);
        call("auth/register/patient", body, null, 409);
        assertTrue(db.queryForObject("SELECT password_hash FROM users WHERE email=?", String.class, email)
                .startsWith("$2"));
        call("auth/login", credentials().replace(password, "incorrect"), null, 401);
        String token = login();
        String account = call("patients/me", null, token, 200);
        assertTrue(account.contains("PATIENT"));
        assertFalse(account.contains("password"));
        call("doctors/me", null, token, 403);
        call("patients/me", null, token + "x", 401);
        call("auth/logout", "{}", token, 204);
        call("patients/me", null, token, 401);
        call("patients/me", null, login(), 200);
    }

    @Test
    void doctorStartsPendingAndSuspensionStopsAccess() throws Exception {
        String body = """
                {"email":"%s","password":"%s","fullName":"Test Doctor","licenseNumber":"%s",
                 "qualification":"Test","experienceYears":1,"consultationFee":100,"verificationStatus":"VERIFIED"}
                """.formatted(email, password, UUID.randomUUID());
        call("auth/register/doctor", credentials(), null, 400);
        call("auth/register/doctor", body, null, 201);
        assertEquals("PENDING", db.queryForObject("""
                SELECT verification_status FROM doctor_profiles d JOIN users u ON d.user_id=u.id
                WHERE u.email=?
                """, String.class, email));
        String token = login();
        call("doctors/me", null, token, 200);
        call("patients/me", null, token, 403);
        db.update("UPDATE users SET account_status='SUSPENDED' WHERE email=?", email);
        call("doctors/me", null, token, 401);
        call("auth/login", credentials(), null, 401);
    }
}
