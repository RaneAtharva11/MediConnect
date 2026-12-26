# MediConnect API workflow

Use a disposable local database and synthetic records. The collection creates records and leaves them available for inspection. It does not send email, upload documents or start WebRTC. For file testing see DOCUMENTS.md.

## Before running

1. Start MediconnectApplication in IntelliJ with the development database configured. Flyway applies V12, which adds two reset fields to users and seeds five specialties if missing.
2. Import postman/MediConnect.postman_collection.json into Postman Desktop or use the web app with Desktop Agent. The default baseUrl is http://localhost:8081/api/v1.
3. Run **one folder at a time**, in order, with one iteration, no delay and variable changes retained locally between runs. Remove any environment variables that shadow collection variables. Keep generated credentials and tokens local. Never share or export their populated values.

## 1. Register and prepare profiles

Run the first folder. It generates a unique runId and testPassword, registers synthetic users, logs them in, and saves the tokens and profile IDs. The doctor must be PENDING. Both roles have separate tokens.

Only on your own disposable test database, a trusted database operator can simulate verification for this specific synthetic doctor. Substitute the generated runId from the collection variables in both places below. Check the database name and expect exactly one returned row.

```sql
UPDATE doctor_profiles AS d
SET verification_status = 'VERIFIED'
FROM users AS u
WHERE d.user_id = u.id AND u.role = 'DOCTOR'
  AND u.email = 'doctor-<runId>@example.invalid'
  AND d.license_number = 'TEST-<runId>'
  AND d.verification_status = 'PENDING'
RETURNING d.id, d.verification_status;
```

The returned ID should equal doctorId. This simulation is only for synthetic accounts. Professional verification remains an external trusted process.

## 2. Create availability and book

Run the second folder promptly as a group. The slot begins 60 seconds after its creation request and lasts 30 minutes. The collection saves slotId, then POST /appointments returns appointmentId with HTTP 201. GET /patients/me/appointments and GET /doctors/me/appointments can recover that ID later.

Search accepts name, specialization (exact name, case insensitive), date (YYYY-MM-DD), zone (default UTC), page and size. Example: GET /doctors?specialization=Cardiology&date=2030-01-02&zone=Asia%2FKolkata. Only verified, active doctors appear.

## 3. Consult and issue

Wait until the UTC startAt variable before running folder 3. Complete the join and connected requests together because room tokens expire within two minutes. The connection requests simulate client acknowledgments. Ending the consultation completes the visit. Do not also call the standalone completion route. This folder shares a note, issues a synthetic prescription and reads notifications.

For a visit without a consultation session, the assigned verified doctor can POST /appointments/{appointmentId}/complete after the start or /no-show after the end. Both return 204. A visit with a session uses the consultation lifecycle.

## 4. Cancellation

Run the last folder to book and cancel another visit, create and delete an unused slot and unlink the specialty. The first visit remains intact.

If the 15-minute access tokens expire, resend both Login requests from folder 1 without rerunning registration. If you start a new full run, repeat verification for the new test account. Clear your local collection credentials after testing.

## Password recovery (separate)

The backend needs Spring Mail SMTP configuration, RESET_FROM and an HTTPS RESET_URL for the reset page. Without a sender or these settings, forgot-password returns 503. The frontend page is pending. Use a private test mail sink for manual testing.

- POST /auth/forgot-password with JSON containing email. A configured request returns 202. The email link contains a token in the URL fragment.
- POST /auth/reset-password with JSON containing token and newPassword. A successful reset returns 204 and invalidates old access tokens. Tokens expire after 15 minutes and can be used once.

## Automated verification

Run `.\mvnw.cmd "-Dtest=WorkflowTests" test` from the Maven project folder using an isolated PostgreSQL test database. The test replays collection HTTP requests on a random port, substitutes variables in Java, verifies only its own synthetic doctor, shifts its slot into the active window, and cleans up test records. It uses a mocked mail sender. It does not run the Postman UI.
