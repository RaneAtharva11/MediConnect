# MediConnect - Development Progress

Last updated: 24 December 2026

## Current Phase

Phase 1 - Backend Foundation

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
- [ ] Batch 7: Authentication and JWT security
- [ ] Batch 8: Consultation sessions and notes
- [ ] Batch 9: Medical documents and private storage
- [ ] Batch 10: Prescriptions and prescription items
- [ ] Batch 11: Notifications
- [ ] Batch 12: Complete remaining REST APIs
- [ ] Batch 13: React frontend and API integration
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

## Next steps

Confirm V6 on the development database. Batch 7 covers authentication and JWT security after approval.
