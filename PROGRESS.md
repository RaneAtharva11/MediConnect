# MediConnect - Development Progress

Last updated: 26 December 2026

## Current Phase

Phase 1 - React and WebRTC integrated locally

## Completed

- [x] Project idea and problem identification
- [x] Requirement gathering
- [x] Patient and Doctor role definition
- [x] Technology stack selection
- [x] System architecture design
- [x] Initial UI wireframes
- [x] Logical database schema design (14 tables)
- [x] Backend package structure created in IntelliJ IDEA
- [x] PostgreSQL database created
- [x] Java and Maven environment setup

## Batch checklist

- [x] Local startup confirmed by project owner on port 8081
- [x] Batch 1 - Users
- [x] Batch 2 - Patient profiles and allergies
- [x] Batch 3: Doctor profile and specializations
- [x] Batch 4: Doctor specialization mapping
- [x] Batch 5: Doctor availability and slots
- [x] Batch 6: Appointment management
- [x] Batch 7: Authentication and JWT security
- [x] Batch 8: Consultation sessions and notes (backend)
- [x] Batch 9: Medical documents and private storage (local backend)
- [x] Batch 10: Prescriptions and prescription items
- [x] Batch 11: Notifications
- [x] Batch 12: Remaining REST APIs and Postman workflow
- [x] Batch 13: React frontend, API integration and WebRTC consultations
- [ ] Batch 14: Testing and deployment preparation

## Development History

### 22 December 2026 - Batch 1 and 2 startup verification

- Batch 1 includes User, Role, AccountStatus, UserRepository and V1__create_users.sql.
- Batch 2 includes PatientProfile, PatientAllergy and their repositories. Completed the allergy mapping and corrected the migration name to V2__create_patient_table.sql.
- Maven test passed on JDK 26 targeting Java 21 with isolated PostgreSQL 18. Flyway applied V1 and V2 (users, patient_profiles, patient_allergies). Hibernate validated the schema.
- MediconnectApplicationTests started the real server and verified HTTP 200 from GET /login. This tests the default Spring Security page only.
- Normal spring-boot:run failed at PostgreSQL authentication for postgres. No migrations confirmed on the intended database.

- The project owner subsequently confirmed successful startup on localhost port 8081 and closed Batches 1 and 2. Full patient CRUD was not independently tested.

### 22 December 2026 - Batch 3

- Added DoctorProfile, VerificationStatus, Specialization, DoctorProfileRepository and SpecializationRepository.
- V3__create_doctor_profiles_and_specializations.sql creates doctor_profiles and specializations. PostgreSQL defaults verification to PENDING. JPA treats the status as read-only.
- Ran Maven tests on an isolated PostgreSQL 18 cluster. Flyway applied V1 through V3 and Hibernate validated the mappings. All five tests passed.
- DoctorRepositoryTests covered profile and specialization persistence, pending status, exact fees, patient rejection, duplicate licenses and negative fees. MediconnectApplicationTests verified HTTP 200 from /login.
- The role check runs in the Java constructor. Direct SQL bypasses it. Restricted verification and booking workflows remain outside this batch.

### 23 December 2026 - Batch 4

- Added DoctorSpecialization, DoctorSpecializationRepository and V4__create_doctor_specializations.sql. Each link has a UUID and a unique doctor/specialization pair.
- Extended DoctorRepositoryTests to verify lookups in both directions, duplicate rejection and deletion of a link without removing either parent.
- Maven offline tests passed on isolated PostgreSQL 18. Flyway applied V1 through V4. All eight tests passed, including HTTP startup.

### 23 December 2026 - Batch 5

- Added DoctorSlot, SlotStatus, DoctorSlotRepository, DoctorAvailabilityService and V5__create_doctor_slots.sql. V5 enables btree_gist for per-doctor overlap prevention. Adjacent slots are allowed.
- Extended DoctorRepositoryTests with five tests covering time validation, overlap rules, visibility, ownership and booked slot protection. All 13 Maven tests passed on isolated PostgreSQL 18 with V1 through V5 applied.
- The service expects a trusted user ID for schedule changes. Authentication and HTTP endpoints are pending. Concurrent booking was not tested.

### 24 December 2026 - Batch 6

- Added Appointment, AppointmentStatus, AppointmentRepository, AppointmentService and V6__create_appointments.sql. Updated DoctorSlot, DoctorSlotRepository and DoctorAvailabilityService to coordinate reservation and cancellation.
- Booking confirms immediately. Only the owning patient can cancel before the start. Cancelled slots remain blocked because the retained appointment owns the unique slot ID. Reusing that time would require a scheduling policy and schema change.
- Assigned doctors can record completion from the start or a no-show from the end. Both are terminal.
- AppointmentTests covered concurrent booking with one winner, rollback, eligibility, participant access, cancellation and completion. All 18 tests passed on isolated PostgreSQL 18 with migrations V1 through V6. Successful no-show recording was not separately tested.
- Services require trusted user IDs. HTTP endpoints, authentication and notifications remain in later batches.

### 24 December 2026 - Batch 7

- Added AuthRequests, AuthController and AuthService for role-specific registration, BCrypt login, account summaries and all-device logout. Updated User, UserRepository and PatientProfile. V7__add_token_version.sql adds users.token_version for revocation.
- Configured SecurityConfig, CorsConfig, CustomUserDetailsService and JwtService. Spring Security OAuth2 Resource Server and JOSE in pom.xml provide bearer filtering and JWT support. Removed the empty custom filter.
- POST /api/v1/auth/register/patient or /doctor (under /api/v1/auth/register), /api/v1/auth/login and /api/v1/auth/logout. GET /api/v1/patients/me or /api/v1/doctors/me with a Bearer access token. The generated login page is retired.
- JWT_SECRET accepts a Base64-encoded random key of at least 32 bytes. Without it the process generates a temporary key. JWT_ACCESS_TOKEN_MINUTES defaults to 15. CORS_ALLOWED_ORIGINS defaults to http://localhost:5173. Registration and login share a local limit of 20 requests per IP per minute.
- MediconnectApplicationTests now exercises both roles over HTTP. Fixed 401 masking invalid registration input. All 19 Maven tests passed on isolated PostgreSQL 18 with migrations V1 through V7, including duplicate registration, wrong password, modified tokens, logout, suspension and role restrictions.
- Password recovery, refresh tokens, distributed throttling and wiring the remaining protected business APIs are pending. Full medical profiles are outside the account summaries.

### 24 December 2026 - Batch 8

- V8__create_consultations.sql adds consultation_sessions and consultation_notes. Added entities, repositories, ConsultationDtos, ConsultationService and ConsultationController. AppointmentRepository locks participant visits and JwtService issues separate room credentials.
- Under /api/v1/appointments/{id}, POST /consultation/join issues a room token valid for up to 120 seconds during the slot (consultation.join-grace-minutes defaults to 0). Each participant POSTs their roomToken to /consultation/connected. GET /consultation returns status. Assigned doctors POST /consultation/end or /consultation/end?failed=true. Retry after failure rotates the room.
- POST /notes replaces a draft. Only after completion can the doctor set finalizeAndShare to true. GET /notes hides drafts from patients. Finalized notes cannot be edited through the service.
- All 23 Maven tests passed on isolated PostgreSQL 18 with migrations V1 through V8. AppointmentTests covers HTTP join authorization, token separation, timing, failure/retry, completion and note permissions.
- Connection confirmations are client reports. WebRTC media, signaling, disconnect detection and clinical amendment history remain pending.

### 24 December 2026 - Batch 9

- V9__create_medical_documents.sql adds metadata and private storage keys. Added MedicalDocument, MedicalDocumentRepository, DocumentInfo, CheckedFile, DocumentService, DocumentController and PrivateStorage. Updated SecurityConfig and pom.xml for role checks, PDFBox and AWS S3.
- PDF, JPEG and PNG files up to 5 MiB are encrypted with AES-GCM. See DOCUMENTS.md for STORAGE_ENCRYPTION_KEY and Postman setup. Only the owner and the verified doctor assigned to a linked confirmed or completed visit can access a document.
- All 26 Maven tests passed against isolated PostgreSQL 18 with V1 through V9. AppointmentTests covers synthetic PNG upload and download, permissions, cancellation, fake PDF rejection and metadata rollback.
- Live S3, preview rendering and valid PDF/JPEG uploads remain unverified. Production requires malware scanning, HTTPS, storage policy verification and recovery planning.

### 25 December 2026 - Batch 10

- V10__create_prescriptions.sql creates prescriptions and prescription_items. Added Prescription, PrescriptionItem, PrescriptionRepository, PrescriptionDtos, PrescriptionService and PrescriptionController.
- The assigned verified doctor can draft during a confirmed slot or after completion. Issuance requires a completed appointment and at least one item. The API locks the record for edits and issuance and prevents changes after issue. Patients see only their issued records through GET /api/v1/patients/me/prescriptions or by ID.
- AppointmentTests now covers the HTTP lifecycle, visibility, validation, partial edits, duplicate drafts, premature or empty issuance, verification and rejected post-issue edits. All 28 Maven tests passed on isolated PostgreSQL 18 with migrations V1 through V10.
- VOID is reserved. Audited amendments, replacement and void workflows are pending. Concurrent prescription edits were not separately stress-tested.

### 25 December 2026 - Batch 11

- V11__create_notifications.sql adds the last of the 14 planned application tables. Added Notification, NotificationRepository, NotificationView, NotificationService and NotificationController.
- AppointmentService sends confirmation and cancellation notices to both participants. PrescriptionService notifies only the patient on issuance. Writes share the originating transaction and omit clinical details.
- GET /api/v1/notifications?page=0&size=20 lists the signed-in user's newest messages first. GET /api/v1/notifications/unread-count returns the unread count. PATCH /api/v1/notifications/{id}/read preserves the first read time.
- All 29 Maven tests passed against isolated PostgreSQL 18 with V1 through V11 applied. AppointmentTests covers ownership, pagination, read timestamps, rollback and the recipient rules. No historical backfill, email, SMS or live push.

### 25 December 2026 - Batch 12

- Added patient profiles and allergy management, doctor profile editing, specialty mapping, verified doctor discovery, slot management, appointment booking, participant history, cancellation, completion and no-show routes. Added ApiErrors for common validation, missing record and conflict responses.
- Added PasswordRecovery using Spring Mail and single-use token digests. V12 seeds five specialties and adds reset fields to users without adding a table. SMTP and a trusted HTTPS reset page are needed for live delivery.
- POSTMAN.md and postman/MediConnect.postman_collection.json cover 47 requests. WorkflowTests replays them over HTTP with synthetic verification and a simulated slot start. Reset tests use mocked mail. All 31 tests passed on isolated PostgreSQL 18 with V1 through V12. Collection scripts were checked separately with simulated Postman variables in Node.
- Manual Postman UI execution, production doctor verification, live mail delivery, browser media and frontend integration remain unverified.

### 26 December 2026 - Batch 13

- Added the React and TypeScript client in frontend with Vite, React Router, TanStack Query, Tailwind CSS, Lucide icons and locally bundled DM Sans. Auth, Overview, Profile, Schedule, Visits, Documents and Prescriptions provide patient and doctor screens. The shared api.ts client uses the existing REST contracts. See frontend/README.md for local commands, routes and study notes.
- Room.tsx and peer.ts handle camera and microphone permissions, WebRTC offer/answer, ICE, media controls, leave, rejoin and doctor-led completion. The doctor can save draft notes during a call, then finalize notes and issue a prescription after completion.
- Added the Spring WebSocket starter, SignalingConfig and SignalingHandler for /ws/signaling. ConsultationService checks the appointment participant, join window and room ticket. SecurityConfig allows the upgrade and signaling authenticates the first message. JwtService adds a role hint for routing. The server checks both account and room access during the call. Media travels through WebRTC.
- DocumentController, DocumentService, MedicalDocumentRepository, PrescriptionController, PrescriptionService and PrescriptionRepository support two additional doctor reads for a visit's documents and prescription. No schema changes. Flyway applied V1 through V12 to temporary PostgreSQL 18.
- Verification passed with the production frontend build and 31 Maven tests. frontend/tests/local.ps1 and workflow.mjs exercised 55 distinct successful REST operations through two headless Chrome contexts. Coverage included registration, profiles, slot management, booking, both upload roles, PNG preview and download, notifications, notes, prescriptions, cancellation, non-video outcomes and password recovery through a loopback test inbox.
- Chrome simulated camera and microphone tracks. Both peers received audio and video. The automated run checked invalid room-ticket rejection, controls, media cleanup on leave, rejoin and completion. Desktop and phone layouts were inspected. The tests ran against an isolated application and database.
- Physical camera and microphone testing on separate devices, external STUN/TURN, HTTPS/WSS, live email, S3, manual Postman execution and production security review remain open. Signaling currently runs in one server process. Doctor verification remains external to the two-role portal.

## Next steps

Batch 14 covers testing and deployment preparation after approval. Start with real-device calls on separate networks, including TURN fallback. Keep the local database settings and storage secrets out of Git.
