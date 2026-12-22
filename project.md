# MediConnect --- Project Specification

> **Project type:** Patient-centric telemedicine web application\
> **Release:** Phase 1 --- Core MVP\
> **Document status:** Baseline project specification\
> **Backend:** Java + Spring Boot\
> **Frontend:** React.js\
> **Database:** PostgreSQL\
> **Primary user roles:** Patient and Doctor\
> **Working product name:** MediConnect

------------------------------------------------------------------------

## 1. Executive Summary

MediConnect is a secure, patient-centric telemedicine platform that
enables patients to discover verified doctors, book appointments, attend
remote consultations, and maintain access to their medical information
in one place.

Doctors can manage their professional profiles and availability, review
relevant patient-provided medical documents, conduct virtual
consultations, record consultation notes, and issue digital
prescriptions.

The Phase 1 release focuses on the essential end-to-end telemedicine
workflow. It deliberately supports only two application roles:

-   **Patient**
-   **Doctor**

There is no administrator role or administrator dashboard in Phase 1.
Doctor credentials may be reviewed and verified through a controlled
process outside the application. The application must not treat
self-declared doctor registration as proof of professional registration.

The product should feel like a modern, trustworthy healthcare SaaS
application: clear navigation, accessible interfaces, responsive
layouts, calm visual styling, and predictable workflows. Medical data
must be handled with stronger privacy and access controls than ordinary
profile data.

### 1.1 Product goals

1.  Allow patients and doctors to create accounts and securely sign in.
2.  Separate patient and doctor experiences using role-based
    authorization.
3.  Allow patients to discover doctors and book available appointment
    slots.
4.  Prevent double booking and preserve appointment history.
5.  Support authorized video/audio consultations.
6.  Allow patients and doctors to upload and access permitted medical
    documents.
7.  Allow doctors to record consultation notes and issue digital
    prescriptions.
8.  Provide clear appointment and prescription notifications.
9.  Establish a maintainable foundation for future enhancements without
    overengineering the MVP.

### 1.2 Success criteria for Phase 1

Phase 1 is functionally complete when:

-   A patient can register, sign in, manage their profile, search
    verified doctors, book an available slot, view appointments, and
    cancel according to policy.
-   A doctor can register, complete a professional profile, be marked
    verified through the controlled verification process, and manage
    availability.
-   A confirmed appointment can be used to authorize a consultation
    session for its patient and doctor.
-   A doctor can access the relevant patient's permitted information for
    an authorized appointment.
-   A patient or authorized doctor can upload and access medical
    documents subject to ownership and authorization rules.
-   A doctor can save consultation notes and issue a prescription
    containing one or more medicine items.
-   Both roles can view relevant in-app notifications.
-   Server-side authorization, validation, transaction handling, and
    database constraints prevent unauthorized access and inconsistent
    booking data.

------------------------------------------------------------------------

## 2. Product Vision, UX Direction, and Vibe

### 2.1 Product positioning

MediConnect should feel like a professional digital healthcare service,
not a generic admin template or a social network. The experience should
communicate:

-   Trust and clinical professionalism
-   Privacy and security
-   Clarity and ease of use
-   Calm, accessible visual hierarchy
-   Efficient workflows with minimal friction

### 2.2 Visual direction

Use a professional healthcare SaaS design:

-   White and very light blue/grey surfaces.
-   Blue as the primary action colour.
-   Teal as a restrained secondary accent.
-   Dark navy for headings and important text.
-   Subtle borders and shadows; avoid excessive gradients and decorative
    effects.
-   Consistent spacing, typography, button sizes, input styles, and card
    patterns.
-   Clear status labels for appointments, verification, and
    prescriptions.
-   Responsive layouts for desktop, tablet, and mobile.

The initial visual reference uses the product name **MediConnect**, a
blue/teal healthcare identity, dashboard sidebars, compact information
cards, appointment lists, doctor search results, a consultation room,
medical-record lists, prescription forms, and an availability calendar.

### 2.3 UX principles

1.  **Role clarity:** A patient should never see doctor-only actions,
    and a doctor should never see patient-only actions.
2.  **Progressive disclosure:** Show essential information first; reveal
    detailed clinical information only where appropriate.
3.  **Accessible interaction:** Use labels, keyboard-accessible
    controls, visible focus states, adequate contrast, and clear
    validation messages.
4.  **Responsive by default:** Do not assume users always have a desktop
    computer.
5.  **Safe defaults:** Medical documents are private; doctor accounts
    are not bookable until verified; appointments cannot be
    double-booked.
6.  **Honest system status:** Clearly distinguish requested, confirmed,
    cancelled, completed, and missed appointments.
7.  **No misleading medical claims:** The platform supports
    communication and record keeping; it does not independently diagnose
    patients.

------------------------------------------------------------------------

## 3. Scope

### 3.1 Included in Phase 1

#### Authentication and onboarding

-   Patient registration.
-   Doctor registration.
-   Login and logout.
-   Forgot-password and reset-password flow.
-   Role-aware routing and dashboard redirection.
-   Password hashing and secure authentication.
-   Doctor verification status.
-   Basic profile completion.

#### Patient features

-   Patient dashboard.
-   View and update patient profile.
-   Search and filter verified doctors by name and specialization.
-   View doctor profile, qualification, experience, consultation fee,
    and availability.
-   Book an available appointment slot.
-   View upcoming and past appointments.
-   Cancel an appointment according to the configured cancellation
    policy.
-   Join an authorized consultation.
-   Upload and view permitted medical documents.
-   View consultation history, consultation notes shared with the
    patient, and issued prescriptions.
-   View in-app notifications.

#### Doctor features

-   Doctor dashboard.
-   View and update professional profile.
-   Manage specializations.
-   Manage doctor verification status (status is assigned through a
    controlled backend process, not self-approved by the doctor).
-   Create, block, and manage appointment slots.
-   View upcoming and past appointments.
-   View relevant patient profile information and patient-shared medical
    documents for an authorized appointment.
-   Join an authorized consultation.
-   Record consultation notes.
-   Create, save, and issue digital prescriptions.
-   View in-app notifications.

#### Platform capabilities

-   Role-based access control.
-   REST API between React and Spring Boot.
-   PostgreSQL persistence.
-   Private medical-document storage.
-   Appointment and consultation lifecycle management.
-   In-app notifications.
-   Audit-friendly timestamps and status transitions.
-   Input validation and centralized error handling.

### 3.2 Explicitly out of scope for Phase 1

-   Administrator role and administrator dashboard.
-   Online payment processing.
-   Pharmacy ordering or medicine delivery.
-   Laboratory or hospital system integrations.
-   ABDM/ABHA integration.
-   AI diagnosis or automated treatment recommendations.
-   Patient-doctor instant chat.
-   Family/dependent profiles.
-   Advanced analytics and reporting.
-   Multi-clinic or multi-tenant management.
-   Native Android/iOS applications.
-   Automatic doctor credential verification through an external
    registry unless separately scoped.

These features may be considered in later releases, but must not delay
the Phase 1 core workflow.

### 3.3 Important product limitation

MediConnect is a software project and must not be represented as a
certified medical device or a substitute for professional medical
judgement. Real-world deployment requires appropriate clinical, legal,
privacy, security, and operational review. Remote consultation must be
used only where clinically appropriate.

------------------------------------------------------------------------

## 4. User Roles and Permissions

Only two roles exist in Phase 1.

### 4.1 Patient

A patient can:

-   Manage their own account and patient profile.
-   Search and view verified doctor profiles.
-   View available slots.
-   Create and cancel their own appointments.
-   Join consultations associated with their own eligible appointments.
-   Upload their own medical documents.
-   View their own medical documents, consultation history, notes made
    available to them, prescriptions, and notifications.

A patient cannot:

-   Access another patient's information.
-   Modify doctor credentials or verification status.
-   Create or modify doctor availability.
-   Create doctor-authored consultation notes or prescriptions.
-   Join another patient's consultation.

### 4.2 Doctor

A doctor can:

-   Manage their own account and professional profile.
-   Manage their own specializations, subject to validation.
-   Manage their own availability slots.
-   View appointments assigned to them.
-   Access relevant patient information and documents only when
    authorized for the appointment or another explicitly permitted care
    relationship.
-   Join consultations associated with their appointments.
-   Create consultation notes and prescriptions for their own authorized
    appointments.
-   Upload documents to a patient's record only when permitted and with
    the uploader recorded.
-   View their own notifications.

A doctor cannot:

-   Access unrelated patients' records.
-   Modify another doctor's profile or slots.
-   Change their own verification status to VERIFIED.
-   Issue prescriptions for appointments that do not belong to them.
-   Join another doctor's consultation.

### 4.3 Authorization rule

Frontend route guards improve user experience but are not security
controls. Every protected backend endpoint must independently validate
the authenticated user, role, resource ownership, appointment
relationship, and applicable status.

------------------------------------------------------------------------

## 5. Application Screens and Navigation

### 5.1 Common authentication screens

1.  **Login**
    -   Email
    -   Password
    -   Remember-me option only if implemented securely
    -   Forgot password
    -   Link to registration
2.  **Registration**
    -   Full name
    -   Email
    -   Phone number
    -   Password
    -   Confirm password
    -   Role selection: Patient or Doctor
    -   Acceptance of terms and privacy notice
3.  **Role-aware onboarding**
    -   Patient: basic patient profile completion.
    -   Doctor: professional details, license/registration number,
        qualifications, experience, and specialization.
    -   Doctor account remains PENDING until verification is completed.
4.  **Forgot/reset password**
    -   Request reset link.
    -   Use a single-use, expiring reset token.
    -   Do not reveal whether an email address is registered.

### 5.2 Patient navigation

Suggested sidebar:

-   Dashboard
-   Find a Doctor
-   Book Appointment
-   My Appointments
-   Medical Records
-   Prescriptions
-   Notifications
-   Profile
-   Logout

Patient dashboard content:

-   Greeting and profile summary.
-   Upcoming appointment.
-   Appointment count.
-   Medical-record count.
-   Unread notification count.
-   Quick actions: find doctor, upload document, view appointments.
-   Recent documents and recent prescriptions.

### 5.3 Doctor navigation

Suggested sidebar:

-   Dashboard
-   My Appointments
-   My Patients
-   Availability
-   Prescriptions
-   Notifications
-   Professional Profile
-   Logout

Doctor dashboard content:

-   Today's appointments.
-   Upcoming appointments.
-   Total patient count (derived from authorized appointment history).
-   Pending appointment actions.
-   Availability summary.
-   Quick actions: manage availability, view appointments.

### 5.4 Doctor discovery and booking

Doctor search should support:

-   Doctor name.
-   Specialization.
-   Verified-only results.
-   Availability date.
-   Doctor profile details.
-   Consultation fee display.

Booking flow:

1.  Patient selects a verified doctor.
2.  Patient selects a date and available slot.
3.  Patient enters a consultation reason.
4.  Backend validates slot ownership, availability, doctor verification,
    and booking rules.
5.  Backend reserves the slot and creates the appointment in one
    transaction.
6.  Patient and doctor receive in-app notifications.

### 5.5 Consultation room

The consultation screen should include:

-   Doctor/patient identity and appointment context.
-   Connection status.
-   Video area and optional self-view.
-   Microphone toggle.
-   Camera toggle.
-   End-call action.
-   Clear handling for permission denial, connection failure, and
    expired sessions.

The application should authorize access before issuing any room
credentials. A room ID alone must never grant access.

### 5.6 Medical records

The medical-record screen should support:

-   List and filter documents by type/date.
-   Upload supported document formats.
-   View document metadata.
-   Secure document preview/download.
-   Show uploader and upload timestamp.
-   Associate a document with an appointment when relevant.

### 5.7 Prescription screen

Doctor prescription form:

-   Medicine name.
-   Dosage.
-   Frequency.
-   Duration.
-   Medicine-specific instructions.
-   General prescription instructions.
-   Save as draft.
-   Issue prescription.

Patient prescription view:

-   Doctor identity.
-   Issue date.
-   Medicine list and instructions.
-   Downloadable PDF when generated.

------------------------------------------------------------------------

## 6. Technical Stack

### 6.1 Frontend

  -----------------------------------------------------------------------
  Technology                          Responsibility
  ----------------------------------- -----------------------------------
  React.js                            Component-based user interface

  JavaScript or TypeScript            Frontend application logic;
                                      TypeScript is recommended

  React Router                        Client-side routing

  Axios or Fetch                      HTTP communication with backend

  Tailwind CSS                        Styling and responsive layout

  React Hook Form (optional)          Form state and validation

  Zod (optional)                      Client-side schema validation
  -----------------------------------------------------------------------

Frontend requirements:

-   Use reusable components.
-   Keep API calls outside presentation components.
-   Use protected routes for role-aware navigation.
-   Do not store sensitive medical data unnecessarily in browser
    storage.
-   Treat all client-side validation as supplementary; backend
    validation is authoritative.

### 6.2 Backend

  Technology                           Responsibility
  ------------------------------------ ----------------------------------------------------
  Java 21 LTS (recommended baseline)   Backend language/runtime
  Spring Boot 3.x                      Application framework
  Spring Web                           REST APIs
  Spring Security                      Authentication and authorization
  Spring Data JPA                      Persistence layer
  Hibernate                            ORM implementation
  Bean Validation                      Request validation
  PostgreSQL driver                    Database connectivity
  Flyway                               Versioned database migrations
  BCrypt                               Password hashing
  JWT                                  Stateless access-token authentication, if selected

Use a currently supported compatible Spring Boot release and Java
version when implementation begins. Pin dependency versions in the build
file rather than using floating versions.

### 6.3 Database

**PostgreSQL** is the primary relational database.

Use:

-   UUID primary keys.
-   Foreign keys and unique constraints.
-   Check constraints for important invariants.
-   Transactions for multi-step operations.
-   Indexes for common filters and joins.
-   `TIMESTAMPTZ` for instants such as appointments and consultation
    sessions.
-   UTC storage and explicit timezone conversion at the application
    boundary.

### 6.4 Video and audio

Use **WebRTC** for real-time audio/video.

Supporting infrastructure may include:

-   WebSocket-based signaling.
-   STUN for connectivity discovery.
-   TURN for relaying media when direct peer connectivity fails.
-   A managed WebRTC provider or SFU if reliability and multi-party
    support become necessary.

WebRTC signaling and media transport are not the same thing. Spring Boot
may authorize the consultation and coordinate signaling, while WebRTC
carries the media. Do not attempt to store audio/video streams in
PostgreSQL.

### 6.5 Medical document storage

Use private object storage such as Amazon S3 or a compatible service.

PostgreSQL stores document metadata and a storage key, not public file
URLs or the file binary itself.

Requirements:

-   Private bucket/container.
-   Server-side authorization before upload and download.
-   Short-lived signed URLs or backend-mediated streaming.
-   File size and MIME-type validation.
-   Safe file-name handling.
-   Malware scanning before production use.
-   Encryption at rest and in transit.
-   No public access to medical files.

### 6.6 Supporting tools

-   Git and GitHub for version control.
-   Postman for API testing.
-   IntelliJ IDEA for backend development.
-   VS Code for frontend development.
-   Docker Compose for local PostgreSQL and supporting services.
-   Swagger/OpenAPI for API documentation.
-   JUnit and Mockito for backend tests.
-   React Testing Library and Vitest for frontend tests.

------------------------------------------------------------------------

## 7. High-Level Architecture

``` text
┌──────────────────────────────────────────────────────────────┐
│                         React Frontend                       │
│                                                              │
│  Authentication | Patient Portal | Doctor Portal             │
│  Doctor Search  | Appointments  | Medical Records             │
│  Consultation UI| Prescriptions | Notifications               │
└────────────────────────────┬─────────────────────────────────┘
                             │ HTTPS / REST
                             │ WebSocket signaling where needed
┌────────────────────────────▼─────────────────────────────────┐
│                    Spring Boot Backend                        │
│                                                              │
│  Auth & Security       User/Profile Management                │
│  Doctor Discovery      Availability & Appointments            │
│  Consultation          Medical Records                         │
│  Prescriptions         Notifications                           │
│                                                              │
│  Controllers → Services → Repositories                        │
└───────────────┬───────────────────────────────┬──────────────┘
                │                               │
        ┌───────▼────────┐              ┌───────▼─────────┐
        │  PostgreSQL    │              │ Private Object  │
        │  Relational DB │              │ Storage         │
        └────────────────┘              └─────────────────┘

        WebRTC media flows between participants through
        suitable STUN/TURN and/or managed media infrastructure.
```

### 7.1 Architectural style

Start with a **modular monolith** in Spring Boot.

Do not introduce microservices for the MVP. A modular monolith is easier
to build, test, deploy, and debug while still allowing clean separation
of business domains.

Suggested backend modules:

-   `auth`
-   `user`
-   `patient`
-   `doctor`
-   `appointment`
-   `consultation`
-   `medicalrecord`
-   `prescription`
-   `notification`

Each module should have clear responsibilities and avoid reaching into
another module's repository unnecessarily.

### 7.2 Request flow

Typical REST request:

1.  React sends an HTTPS request with the access token.
2.  Spring Security validates the token.
3.  The controller validates request shape and input.
4.  The service enforces business rules and authorization.
5.  The repository reads/writes PostgreSQL.
6.  The service returns a DTO.
7.  React updates the UI.

Never expose JPA entities directly as API responses. Use request and
response DTOs.

------------------------------------------------------------------------

## 8. Backend Directory Structure

The following is a suggested feature-oriented structure. It is a target
structure, not a requirement to create every file immediately.

``` text
mediconnect-backend/
├── pom.xml
├── Dockerfile
├── README.md
├── src/
│   ├── main/
│   │   ├── java/com/mediconnect/
│   │   │   ├── MediConnectApplication.java
│   │   │   ├── config/
│   │   │   │   ├── CorsConfig.java
│   │   │   │   ├── OpenApiConfig.java
│   │   │   │   └── StorageConfig.java
│   │   │   ├── security/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── JwtAuthenticationFilter.java
│   │   │   │   ├── JwtService.java
│   │   │   │   └── CustomUserDetailsService.java
│   │   │   ├── common/
│   │   │   │   ├── exception/
│   │   │   │   ├── response/
│   │   │   │   └── util/
│   │   │   ├── auth/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   └── dto/
│   │   │   ├── user/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   ├── patient/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   ├── repository/
│   │   │   │   ├── entity/
│   │   │   │   └── dto/
│   │   │   ├── doctor/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   ├── repository/
│   │   │   │   ├── entity/
│   │   │   │   └── dto/
│   │   │   ├── appointment/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   ├── repository/
│   │   │   │   ├── entity/
│   │   │   │   └── dto/
│   │   │   ├── consultation/
│   │   │   ├── medicalrecord/
│   │   │   ├── prescription/
│   │   │   └── notification/
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   │           ├── V1__create_users_and_profiles.sql
│   │           ├── V2__create_specializations_and_slots.sql
│   │           ├── V3__create_appointments.sql
│   │           ├── V4__create_consultations.sql
│   │           ├── V5__create_medical_records.sql
│   │           ├── V6__create_prescriptions.sql
│   │           └── V7__create_notifications.sql
│   └── test/
└── .env.example
```

------------------------------------------------------------------------

## 9. Frontend Directory Structure

``` text
mediconnect-frontend/
├── public/
├── src/
│   ├── assets/
│   ├── components/
│   │   ├── common/
│   │   ├── forms/
│   │   ├── layout/
│   │   └── ui/
│   ├── features/
│   │   ├── auth/
│   │   │   ├── pages/
│   │   │   ├── components/
│   │   │   └── services/
│   │   ├── patient/
│   │   │   ├── pages/
│   │   │   └── components/
│   │   ├── doctor/
│   │   │   ├── pages/
│   │   │   └── components/
│   │   ├── appointments/
│   │   ├── consultation/
│   │   ├── medical-records/
│   │   ├── prescriptions/
│   │   └── notifications/
│   ├── hooks/
│   ├── layouts/
│   ├── routes/
│   ├── services/
│   │   ├── apiClient.js
│   │   └── authService.js
│   ├── context/
│   ├── utils/
│   ├── App.jsx
│   └── main.jsx
├── .env.example
├── package.json
└── README.md
```

Suggested route groups:

``` text
/public
  /login
  /register
  /forgot-password
  /reset-password

/patient
  /dashboard
  /doctors
  /doctors/:doctorId
  /appointments
  /medical-records
  /prescriptions
  /notifications
  /profile

/doctor
  /dashboard
  /appointments
  /patients/:patientId
  /availability
  /consultation/:appointmentId
  /prescriptions
  /notifications
  /profile
```

The backend remains the source of truth for access permissions, even
when routes are protected in React.

------------------------------------------------------------------------

## 10. Database Design

### 10.1 Database conventions

-   Database: PostgreSQL.
-   Primary keys: UUID.
-   Naming: `snake_case` for tables and columns.
-   Foreign keys: explicit and indexed where useful.
-   Timestamps: use `TIMESTAMPTZ` for real-world instants.
-   Store timestamps in UTC; render in the user's timezone.
-   Money: use `NUMERIC(10,2)`, never floating-point types.
-   Passwords: store only strong password hashes.
-   Medical files: store outside PostgreSQL; keep metadata and private
    storage keys in the database.
-   Use Flyway migrations as the schema source of truth.
-   Avoid Hibernate `ddl-auto=update` in shared or production
    environments.

### 10.2 Entity/table inventory

The initial logical design contains 14 tables:

  -------------------------------------------------------------------------------
                            \# Table                      Purpose
  ---------------------------- -------------------------- -----------------------
                             1 `users`                    Shared identity,
                                                          authentication, role,
                                                          account status

                             2 `patient_profiles`         Patient-specific
                                                          demographic and
                                                          emergency details

                             3 `doctor_profiles`          Doctor qualifications,
                                                          registration, fee,
                                                          verification

                             4 `specializations`          Master list of medical
                                                          specializations

                             5 `doctor_specializations`   Many-to-many
                                                          doctor/specialization
                                                          mapping

                             6 `doctor_slots`             Doctor's bookable
                                                          availability slots

                             7 `appointments`             Patient booking against
                                                          a doctor slot

                             8 `consultation_sessions`    Authorized video/audio
                                                          session metadata

                             9 `consultation_notes`       Doctor's notes for an
                                                          appointment

                            10 `medical_documents`        Medical-file metadata
                                                          and ownership

                            11 `patient_allergies`        Patient allergy entries

                            12 `prescriptions`            Prescription header and
                                                          issue status

                            13 `prescription_items`       Individual medicine
                                                          instructions

                            14 `notifications`            In-app notifications
                                                          for users
  -------------------------------------------------------------------------------

### 10.3 Table definitions

The following is the logical schema baseline. Exact column lengths, enum
strategy, deletion policy, and migration syntax should be finalized in
SQL migrations.

#### `users`

  -----------------------------------------------------------------------
  Column                  Type                    Constraints / notes
  ----------------------- ----------------------- -----------------------
  `id`                    UUID                    PK

  `full_name`             VARCHAR(120)            NOT NULL

  `email`                 VARCHAR(254)            NOT NULL, UNIQUE;
                                                  normalize consistently

  `password_hash`         VARCHAR(255)            NOT NULL

  `phone`                 VARCHAR(20)             Optional initially;
                                                  validate if supplied

  `role`                  VARCHAR(20)             NOT NULL; `PATIENT` or
                                                  `DOCTOR`

  `account_status`        VARCHAR(20)             NOT NULL;
                                                  e.g. `ACTIVE`,
                                                  `INACTIVE`, `SUSPENDED`

  `created_at`            TIMESTAMPTZ             NOT NULL

  `updated_at`            TIMESTAMPTZ             NOT NULL
  -----------------------------------------------------------------------

#### `patient_profiles`

  Column                      Type           Constraints / notes
  --------------------------- -------------- -----------------------------------
  `id`                        UUID           PK
  `user_id`                   UUID           NOT NULL, UNIQUE, FK → `users.id`
  `date_of_birth`             DATE           Optional until provided
  `gender`                    VARCHAR(30)    Optional
  `blood_group`               VARCHAR(5)     Optional
  `address`                   TEXT           Optional
  `emergency_contact_name`    VARCHAR(120)   Optional
  `emergency_contact_phone`   VARCHAR(20)    Optional
  `created_at`                TIMESTAMPTZ    NOT NULL
  `updated_at`                TIMESTAMPTZ    NOT NULL

#### `doctor_profiles`

  -----------------------------------------------------------------------
  Column                  Type                    Constraints / notes
  ----------------------- ----------------------- -----------------------
  `id`                    UUID                    PK

  `user_id`               UUID                    NOT NULL, UNIQUE, FK →
                                                  `users.id`

  `license_number`        VARCHAR(100)            NOT NULL, UNIQUE

  `qualification`         VARCHAR(150)            NOT NULL

  `experience_years`      INTEGER                 NOT NULL; CHECK \>= 0

  `bio`                   TEXT                    Optional

  `consultation_fee`      NUMERIC(10,2)           NOT NULL; CHECK \>= 0

  `profile_image_key`     VARCHAR(500)            Optional private
                                                  storage key

  `verification_status`   VARCHAR(20)             NOT NULL; `PENDING`,
                                                  `VERIFIED`, `REJECTED`

  `created_at`            TIMESTAMPTZ             NOT NULL

  `updated_at`            TIMESTAMPTZ             NOT NULL
  -----------------------------------------------------------------------

Doctor verification is not self-service. A trusted, restricted
operational process must set the verification status. No admin role is
exposed in the Phase 1 product.

#### `specializations`

  Column          Type           Constraints / notes
  --------------- -------------- ---------------------
  `id`            UUID           PK
  `name`          VARCHAR(100)   NOT NULL, UNIQUE
  `description`   TEXT           Optional

#### `doctor_specializations`

  Column                Type   Constraints / notes
  --------------------- ------ -------------------------------------
  `id`                  UUID   PK
  `doctor_id`           UUID   NOT NULL, FK → `doctor_profiles.id`
  `specialization_id`   UUID   NOT NULL, FK → `specializations.id`

Add `UNIQUE(doctor_id, specialization_id)`.

#### `doctor_slots`

  Column         Type          Constraints / notes
  -------------- ------------- --------------------------------------------
  `id`           UUID          PK
  `doctor_id`    UUID          NOT NULL, FK → `doctor_profiles.id`
  `start_at`     TIMESTAMPTZ   NOT NULL
  `end_at`       TIMESTAMPTZ   NOT NULL; CHECK `end_at > start_at`
  `status`       VARCHAR(20)   NOT NULL; `AVAILABLE`, `BOOKED`, `BLOCKED`
  `created_at`   TIMESTAMPTZ   NOT NULL
  `updated_at`   TIMESTAMPTZ   NOT NULL

Add `UNIQUE(doctor_id, start_at)`. Consider a PostgreSQL exclusion
constraint to prevent overlapping slots for the same doctor; a unique
start time alone does not prevent overlaps.

#### `appointments`

  Column                  Type          Constraints / notes
  ----------------------- ------------- ------------------------------------------
  `id`                    UUID          PK
  `patient_id`            UUID          NOT NULL, FK → `patient_profiles.id`
  `slot_id`               UUID          NOT NULL, UNIQUE, FK → `doctor_slots.id`
  `reason`                TEXT          Optional or required by product policy
  `status`                VARCHAR(20)   NOT NULL; see lifecycle below
  `booked_at`             TIMESTAMPTZ   NOT NULL
  `cancelled_at`          TIMESTAMPTZ   Optional
  `cancellation_reason`   TEXT          Optional
  `created_at`            TIMESTAMPTZ   NOT NULL
  `updated_at`            TIMESTAMPTZ   NOT NULL

The doctor is derived through
`appointments.slot_id → doctor_slots.doctor_id`. Do not store a second
doctor foreign key unless a deliberate denormalized design is introduced
with consistency enforcement.

Recommended statuses: `CONFIRMED`, `CANCELLED`, `COMPLETED`, `NO_SHOW`.
A `REQUESTED` state is only needed if doctor approval is part of the
booking workflow. For the initial instant-booking MVP, create the
appointment as `CONFIRMED` after successful atomic reservation.

#### `consultation_sessions`

  -----------------------------------------------------------------------
  Column                  Type                    Constraints / notes
  ----------------------- ----------------------- -----------------------
  `id`                    UUID                    PK

  `appointment_id`        UUID                    NOT NULL, UNIQUE, FK →
                                                  `appointments.id`

  `room_id`               VARCHAR(255)            NOT NULL, UNIQUE

  `status`                VARCHAR(20)             NOT NULL; `WAITING`,
                                                  `ACTIVE`, `ENDED`,
                                                  `FAILED`

  `started_at`            TIMESTAMPTZ             Optional

  `ended_at`              TIMESTAMPTZ             Optional

  `created_at`            TIMESTAMPTZ             NOT NULL
  -----------------------------------------------------------------------

A room ID is an identifier, not an access credential. Generate
short-lived, authorized room credentials after checking appointment
ownership, participant identity, appointment status, and allowed join
window.

#### `consultation_notes`

  Column             Type          Constraints / notes
  ------------------ ------------- ------------------------------------------
  `id`               UUID          PK
  `appointment_id`   UUID          NOT NULL, UNIQUE, FK → `appointments.id`
  `diagnosis`        TEXT          Doctor-entered assessment
  `symptoms`         TEXT          Patient-reported symptoms
  `treatment_plan`   TEXT          Doctor-entered plan
  `follow_up_date`   DATE          Optional
  `created_at`       TIMESTAMPTZ   NOT NULL
  `updated_at`       TIMESTAMPTZ   NOT NULL

For the MVP, one note record per appointment is sufficient. Clinical
notes should not be silently overwritten after finalization; future
iterations should add versioning/amendment history and audit records.

#### `medical_documents`

  -----------------------------------------------------------------------
  Column                  Type                    Constraints / notes
  ----------------------- ----------------------- -----------------------
  `id`                    UUID                    PK

  `patient_id`            UUID                    NOT NULL, FK →
                                                  `patient_profiles.id`

  `uploaded_by`           UUID                    NOT NULL, FK →
                                                  `users.id`

  `appointment_id`        UUID                    Optional, FK →
                                                  `appointments.id`

  `document_name`         VARCHAR(255)            NOT NULL; sanitized
                                                  display name

  `document_type`         VARCHAR(50)             NOT NULL;
                                                  e.g. `REPORT`, `XRAY`,
                                                  `PRESCRIPTION`, `OTHER`

  `storage_key`           VARCHAR(500)            NOT NULL; private
                                                  object key, not public
                                                  URL

  `mime_type`             VARCHAR(100)            NOT NULL

  `file_size`             BIGINT                  NOT NULL; CHECK \>= 0

  `uploaded_at`           TIMESTAMPTZ             NOT NULL
  -----------------------------------------------------------------------

Both patient and doctor may upload documents when authorized.
`uploaded_by` records the actor. A nullable appointment association
supports historical documents unrelated to a particular appointment.

#### `patient_allergies`

  -----------------------------------------------------------------------
  Column                  Type                    Constraints / notes
  ----------------------- ----------------------- -----------------------
  `id`                    UUID                    PK

  `patient_id`            UUID                    NOT NULL, FK →
                                                  `patient_profiles.id`

  `allergen`              VARCHAR(150)            NOT NULL

  `reaction`              TEXT                    Optional

  `severity`              VARCHAR(20)             Optional; `MILD`,
                                                  `MODERATE`, `SEVERE`,
                                                  `UNKNOWN`

  `created_at`            TIMESTAMPTZ             NOT NULL

  `updated_at`            TIMESTAMPTZ             NOT NULL
  -----------------------------------------------------------------------

#### `prescriptions`

  Column             Type          Constraints / notes
  ------------------ ------------- ------------------------------------------
  `id`               UUID          PK
  `appointment_id`   UUID          NOT NULL, UNIQUE, FK → `appointments.id`
  `status`           VARCHAR(20)   NOT NULL; `DRAFT`, `ISSUED`, `VOID`
  `instructions`     TEXT          Optional general instructions
  `issued_at`        TIMESTAMPTZ   Optional until issued
  `created_at`       TIMESTAMPTZ   NOT NULL
  `updated_at`       TIMESTAMPTZ   NOT NULL

A prescription should only be issued by the doctor associated with the
appointment. An issued prescription should be treated as an immutable
clinical record; corrections should be represented through an auditable
amendment or replacement.

#### `prescription_items`

  Column              Type           Constraints / notes
  ------------------- -------------- -----------------------------------
  `id`                UUID           PK
  `prescription_id`   UUID           NOT NULL, FK → `prescriptions.id`
  `medicine_name`     VARCHAR(200)   NOT NULL
  `dosage`            VARCHAR(100)   NOT NULL
  `frequency`         VARCHAR(100)   NOT NULL
  `duration`          VARCHAR(100)   NOT NULL
  `instructions`      TEXT           Optional

A prescription must contain at least one item before it can be issued.
Enforce this in the service transaction.

#### `notifications`

  Column                Type           Constraints / notes
  --------------------- -------------- ---------------------------
  `id`                  UUID           PK
  `user_id`             UUID           NOT NULL, FK → `users.id`
  `title`               VARCHAR(200)   NOT NULL
  `message`             TEXT           NOT NULL
  `notification_type`   VARCHAR(50)    NOT NULL
  `is_read`             BOOLEAN        NOT NULL, default false
  `created_at`          TIMESTAMPTZ    NOT NULL
  `read_at`             TIMESTAMPTZ    Optional

### 10.4 Relationship summary

  Parent               Child                      Relationship
  -------------------- -------------------------- -----------------
  `users`              `patient_profiles`         1:0..1
  `users`              `doctor_profiles`          1:0..1
  `doctor_profiles`    `doctor_specializations`   1:N
  `specializations`    `doctor_specializations`   1:N
  `doctor_profiles`    `doctor_slots`             1:N
  `patient_profiles`   `appointments`             1:N
  `doctor_slots`       `appointments`             1:0..1
  `appointments`       `consultation_sessions`    1:0..1
  `appointments`       `consultation_notes`       1:0..1
  `appointments`       `prescriptions`            1:0..1
  `prescriptions`      `prescription_items`       1:N
  `patient_profiles`   `medical_documents`        1:N
  `users`              `medical_documents`        1:N as uploader
  `patient_profiles`   `patient_allergies`        1:N
  `users`              `notifications`            1:N

### 10.5 Important schema refinement

The 14-table schema is a Phase 1 logical baseline, not a claim that all
healthcare production requirements are solved.

Before production, consider adding:

-   `audit_logs` for sensitive access and clinical actions.
-   `record_consents` or equivalent consent records for sharing/access
    decisions.
-   `prescription_versions` or amendment records.
-   `password_reset_tokens` or a secure token store.
-   `refresh_tokens` / session records if refresh-token rotation is
    used.
-   A document scan/processing status if malware scanning is
    implemented.

These are deliberately not counted in the initial 14-table MVP
inventory, but security, consent, and audit requirements must not be
ignored merely because a separate table is deferred. Some can be
implemented using a secure external service or a later migration.

------------------------------------------------------------------------

## 11. Critical Business Rules

These rules are mandatory and must be enforced in backend services and,
where possible, database constraints.

### 11.1 Account and profile rules

-   Email addresses must be unique after normalization.
-   A user has exactly one role: `PATIENT` or `DOCTOR`.
-   A patient account must have a patient profile.
-   A doctor account must have a doctor profile.
-   A user cannot change their role through an ordinary profile update.
-   Doctor accounts remain non-bookable until
    `verification_status = VERIFIED`.
-   Doctor verification must be performed through a restricted trusted
    process.

### 11.2 Appointment rules

-   Only verified doctors are discoverable as bookable doctors.
-   Only future, available slots may be booked.
-   A slot belongs to exactly one doctor.
-   A slot may be reserved by at most one appointment.
-   Booking must be atomic and transactional.
-   The booking service must lock or conditionally update the slot to
    prevent concurrent double booking.
-   Cancelling an appointment must update the slot according to
    cancellation policy, but only if it is safe to make that slot
    available again.
-   Completed or historical appointments must not be deleted.
-   The patient and doctor must be derived and validated from the
    appointment/slot relationship.

### 11.3 Consultation rules

-   Only the patient and assigned doctor may join the appointment's
    consultation.
-   The appointment must be in an eligible state and within the
    configured join window.
-   Room credentials must be short-lived.
-   A room ID by itself must not authorize access.
-   Session start/end transitions must be validated.
-   A failed connection must not falsely mark a consultation as
    completed.

### 11.4 Medical-record rules

-   A patient owns their medical record collection.
-   A doctor may access records only when an authorized care
    relationship or explicit permission allows it.
-   Uploading a document must record the authenticated uploader.
-   File type, size, and content must be validated.
-   Files must remain private.
-   Download access must be checked on every request.
-   Never trust a patient ID supplied by the browser without verifying
    access.

### 11.5 Prescription rules

-   Only the assigned doctor can create or issue a prescription for an
    appointment.
-   A prescription must contain at least one medicine item before issue.
-   Draft prescriptions may be edited by their author.
-   Issued prescriptions must not be silently edited or deleted.
-   Prescription access must be restricted to the patient and authorized
    care participants.

------------------------------------------------------------------------

## 12. Appointment Booking: Concurrency and Transaction Design

Double booking is a critical failure case. Frontend checks alone are
insufficient because two patients may click the same slot
simultaneously.

Recommended booking flow:

1.  Begin a database transaction.
2.  Load and lock the selected `doctor_slots` row using
    `SELECT ... FOR UPDATE`, or perform an atomic conditional update.
3.  Confirm the slot is `AVAILABLE` and in the future.
4.  Confirm the associated doctor is `VERIFIED` and active.
5.  Create the appointment with `CONFIRMED` status.
6.  Change the slot status to `BOOKED`.
7.  Create notification records.
8.  Commit the transaction.

If any step fails, roll back the entire transaction.

Use a unique constraint on `appointments.slot_id` as a final database
safeguard. Consider a PostgreSQL exclusion constraint for overlapping
doctor slots.

------------------------------------------------------------------------

## 13. API Design Baseline

Use RESTful endpoints under `/api/v1`.

The list below is a planning baseline. Exact request/response DTOs and
status codes will be defined during implementation.

### 13.1 Authentication

  ---------------------------------------------------------------------------------
  Method                  Endpoint                          Purpose
  ----------------------- --------------------------------- -----------------------
  POST                    `/api/v1/auth/register/patient`   Register patient

  POST                    `/api/v1/auth/register/doctor`    Register doctor

  POST                    `/api/v1/auth/login`              Authenticate

  POST                    `/api/v1/auth/logout`             Logout / invalidate
                                                            session where supported

  POST                    `/api/v1/auth/forgot-password`    Request reset

  POST                    `/api/v1/auth/reset-password`     Reset password
  ---------------------------------------------------------------------------------

### 13.2 Patient

  Method      Endpoint                              Purpose
  ----------- ------------------------------------- ------------------------
  GET         `/api/v1/patients/me`                 Get own profile
  PUT/PATCH   `/api/v1/patients/me`                 Update own profile
  GET         `/api/v1/patients/me/appointments`    List own appointments
  GET         `/api/v1/patients/me/documents`       List own documents
  GET         `/api/v1/patients/me/prescriptions`   List own prescriptions

### 13.3 Doctor discovery and doctor profile

  Method      Endpoint                             Purpose
  ----------- ------------------------------------ ---------------------------
  GET         `/api/v1/doctors`                    Search verified doctors
  GET         `/api/v1/doctors/{doctorId}`         Get public doctor profile
  GET         `/api/v1/doctors/{doctorId}/slots`   Get available slots
  GET         `/api/v1/doctors/me/profile`         Get own doctor profile
  PUT/PATCH   `/api/v1/doctors/me/profile`         Update own profile

### 13.4 Availability

  -------------------------------------------------------------------------------------
  Method                  Endpoint                              Purpose
  ----------------------- ------------------------------------- -----------------------
  POST                    `/api/v1/doctors/me/slots`            Create availability
                                                                slots

  GET                     `/api/v1/doctors/me/slots`            List own slots

  PATCH                   `/api/v1/doctors/me/slots/{slotId}`   Block/update eligible
                                                                slot

  DELETE                  `/api/v1/doctors/me/slots/{slotId}`   Remove an unbooked slot
  -------------------------------------------------------------------------------------

### 13.5 Appointments

  -------------------------------------------------------------------------------------------------
  Method                  Endpoint                                          Purpose
  ----------------------- ------------------------------------------------- -----------------------
  POST                    `/api/v1/appointments`                            Book a slot

  GET                     `/api/v1/appointments/{appointmentId}`            Get authorized
                                                                            appointment

  GET                     `/api/v1/doctors/me/appointments`                 Doctor's appointments

  POST                    `/api/v1/appointments/{appointmentId}/cancel`     Cancel appointment

  POST                    `/api/v1/appointments/{appointmentId}/complete`   Complete appointment,
                                                                            authorized doctor only
  -------------------------------------------------------------------------------------------------

### 13.6 Consultation

  ----------------------------------------------------------------------------------------------------------
  Method                  Endpoint                                                   Purpose
  ----------------------- ---------------------------------------------------------- -----------------------
  POST                    `/api/v1/appointments/{appointmentId}/consultation/join`   Authorize/join
                                                                                     consultation

  POST                    `/api/v1/appointments/{appointmentId}/consultation/end`    End session

  GET                     `/api/v1/appointments/{appointmentId}/consultation`        Get authorized session
                                                                                     metadata

  POST                    `/api/v1/appointments/{appointmentId}/notes`               Create/update permitted
                                                                                     notes

  GET                     `/api/v1/appointments/{appointmentId}/notes`               Get authorized notes
  ----------------------------------------------------------------------------------------------------------

### 13.7 Medical records

  -------------------------------------------------------------------------------------------
  Method                  Endpoint                                    Purpose
  ----------------------- ------------------------------------------- -----------------------
  POST                    `/api/v1/patients/me/documents`             Patient uploads a
                                                                      document

  GET                     `/api/v1/patients/me/documents`             Patient lists own
                                                                      documents

  GET                     `/api/v1/documents/{documentId}`            Get authorized document
                                                                      metadata

  GET                     `/api/v1/documents/{documentId}/download`   Secure download

  POST                    `/api/v1/patients/{patientId}/documents`    Authorized doctor
                                                                      uploads to patient
                                                                      record
  -------------------------------------------------------------------------------------------

### 13.8 Prescriptions and notifications

  ---------------------------------------------------------------------------------------------------------
  Method                  Endpoint                                                  Purpose
  ----------------------- --------------------------------------------------------- -----------------------
  POST                    `/api/v1/appointments/{appointmentId}/prescriptions`      Create draft

  POST                    `/api/v1/prescriptions/{prescriptionId}/items`            Add medicine item

  PATCH                   `/api/v1/prescriptions/{prescriptionId}/items/{itemId}`   Edit draft item

  POST                    `/api/v1/prescriptions/{prescriptionId}/issue`            Issue prescription

  GET                     `/api/v1/prescriptions/{prescriptionId}`                  Get authorized
                                                                                    prescription

  GET                     `/api/v1/notifications`                                   List own notifications

  PATCH                   `/api/v1/notifications/{notificationId}/read`             Mark own notification
                                                                                    read
  ---------------------------------------------------------------------------------------------------------

All endpoints require explicit authorization decisions. The API list is
not a substitute for endpoint-level security design.

------------------------------------------------------------------------

## 14. Security, Privacy, and Healthcare Considerations

MediConnect handles sensitive personal and health information. Security
must be built into the design from the beginning.

### 14.1 Authentication and authorization

-   Hash passwords using BCrypt or another appropriately configured
    password hashing algorithm.
-   Use Spring Security.
-   If JWT is used, validate signature, issuer, expiry, and intended
    audience.
-   Prefer short-lived access tokens.
-   Use secure refresh-token rotation and revocation if refresh tokens
    are implemented.
-   Avoid storing long-lived tokens in insecure browser storage.
-   Enforce role-based and resource-level authorization in backend
    services.
-   Apply rate limiting to login, password reset, and sensitive
    endpoints.
-   Use generic login/reset responses to reduce account enumeration.

### 14.2 Data protection

-   HTTPS/TLS for all network traffic.
-   Encryption at rest for database backups and file storage.
-   Secrets in environment variables or a secrets manager, never
    committed to Git.
-   Private object storage for medical files.
-   Short-lived signed URLs where used.
-   Strict CORS configuration.
-   Request size limits and file upload validation.
-   Safe logging: never log passwords, access tokens, full medical
    documents, or unnecessary clinical details.

### 14.3 Auditability and consent

Before production deployment, define and implement appropriate
mechanisms for:

-   Patient consent and notice.
-   Medical-record access history.
-   Doctor access justification and care relationship.
-   Clinical record amendments.
-   Data retention and deletion policies.
-   Breach response and operational monitoring.

### 14.4 India-specific review

If deployed in India, assess the applicable requirements under the
Telemedicine Practice Guidelines, professional registration rules, the
Digital Personal Data Protection framework and rules in force, and other
applicable healthcare and cybersecurity requirements. Legal
applicability and commencement dates must be checked at deployment time.
Do not claim regulatory compliance solely because the application has
login, consent checkboxes, or encrypted storage.

------------------------------------------------------------------------

## 15. Non-Functional Requirements

  -----------------------------------------------------------------------
  Category                            Requirement
  ----------------------------------- -----------------------------------
  Security                            Server-side authorization on every
                                      protected resource

  Privacy                             Medical records private by default

  Reliability                         Booking operations transactional
                                      and concurrency-safe

  Performance                         Paginated doctor, appointment, and
                                      document lists

  Accessibility                       Keyboard navigation, labels,
                                      contrast, visible focus

  Responsiveness                      Usable on desktop, tablet, and
                                      mobile

  Maintainability                     Modular backend and
                                      feature-oriented frontend

  Observability                       Structured logs and health checks
                                      without sensitive data leakage

  Testability                         Unit, integration, API, and UI
                                      tests

  Data integrity                      Foreign keys, unique constraints,
                                      validation, and migrations

  Time handling                       UTC persistence and explicit
                                      timezone conversion

  Error handling                      Consistent API error format and
                                      useful user-facing messages
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 16. Testing Strategy

### Backend

-   Unit tests for service-layer business rules.
-   Repository tests for queries and constraints.
-   Integration tests using a real PostgreSQL test instance or
    Testcontainers.
-   Security tests for role and ownership boundaries.
-   Concurrent booking tests to prove double booking is prevented.
-   File upload/download authorization tests.
-   Prescription state-transition tests.
-   Consultation join-window and participant authorization tests.

### Frontend

-   Component tests for forms, cards, tables, and navigation.
-   Authentication and role-routing tests.
-   Patient booking flow tests.
-   Doctor availability management tests.
-   Medical document upload and display tests.
-   Prescription display tests.
-   Responsive layout and accessibility checks.

### End-to-end acceptance scenarios

1.  Patient registers and signs in.
2.  Doctor registers and remains pending.
3.  Doctor is verified through the controlled verification process.
4.  Doctor creates availability.
5.  Patient searches and books a slot.
6.  A second patient attempts to book the same slot and is rejected.
7.  Assigned patient and doctor join the consultation.
8.  Doctor records consultation notes.
9.  Doctor issues a prescription with multiple items.
10. Patient views the prescription and medical documents.
11. Unrelated users are denied access to the appointment and records.

------------------------------------------------------------------------

## 17. Development Plan

Build incrementally. Each milestone should produce a working, testable
result.

### Milestone 1 --- Project foundation

-   Create separate frontend and backend projects.
-   Configure PostgreSQL.
-   Configure Spring Boot, JPA, validation, and Flyway.
-   Establish environment configuration.
-   Add health-check endpoint.
-   Establish consistent API error responses.

### Milestone 2 --- Authentication and profiles

-   Implement patient and doctor registration.
-   Implement login and logout/session strategy.
-   Implement Spring Security.
-   Implement patient and doctor profiles.
-   Implement role-aware React routes.
-   Implement doctor verification status handling.

### Milestone 3 --- Doctor discovery and availability

-   Seed specialization master data.
-   Implement doctor profile search.
-   Implement verified-doctor filtering.
-   Implement slot creation and blocking.
-   Implement available-slot queries.

### Milestone 4 --- Appointment booking

-   Implement transactional slot reservation.
-   Implement cancellation rules.
-   Implement patient and doctor appointment views.
-   Implement appointment notifications.
-   Test concurrent booking.

### Milestone 5 --- Medical records

-   Configure private object storage.
-   Implement upload, metadata, listing, preview, and secure download.
-   Enforce patient ownership and doctor access policies.

### Milestone 6 --- Consultation

-   Implement appointment authorization for joining.
-   Integrate WebRTC and signaling.
-   Configure STUN/TURN or a suitable managed provider.
-   Implement session lifecycle and connection failure handling.

### Milestone 7 --- Notes and prescriptions

-   Implement consultation notes.
-   Implement draft prescription and medicine items.
-   Implement issue/finalization rules.
-   Generate a PDF if included in the MVP acceptance criteria.

### Milestone 8 --- Notifications and polish

-   Complete in-app notifications.
-   Improve loading, empty, error, and success states.
-   Perform responsive and accessibility checks.
-   Complete security and end-to-end testing.

------------------------------------------------------------------------

## 18. Environment Configuration

Use environment variables for secrets and deployment-specific values.

Example backend `.env.example`:

``` dotenv
SPRING_PROFILES_ACTIVE=dev
SERVER_PORT=8080

DB_HOST=localhost
DB_PORT=5432
DB_NAME=mediconnect
DB_USERNAME=mediconnect_app
DB_PASSWORD=change_me

JWT_SECRET=replace_with_a_strong_secret
JWT_ACCESS_TOKEN_MINUTES=15

CORS_ALLOWED_ORIGINS=http://localhost:5173

STORAGE_ENDPOINT=
STORAGE_BUCKET=mediconnect-private
STORAGE_REGION=
STORAGE_ACCESS_KEY=
STORAGE_SECRET_KEY=
```

Example frontend `.env.example`:

``` dotenv
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

Do not commit real `.env` files. Commit only example files with
placeholders. Use a secrets manager in production.

------------------------------------------------------------------------

## 19. API and Data Conventions

-   API base path: `/api/v1`.
-   JSON request and response bodies.
-   ISO-8601 timestamps with timezone information.
-   UUID identifiers in API paths.
-   Pagination for collection endpoints.
-   Consistent error response structure.
-   DTOs for all external request/response contracts.
-   Validation errors should identify the invalid field without exposing
    internal stack traces.
-   Use HTTP status codes consistently (`200`, `201`, `204`, `400`,
    `401`, `403`, `404`, `409`, `422` where appropriate, and `500` for
    unexpected failures).
-   Use idempotency protection where retries could create duplicate
    high-impact operations.

Suggested error response:

``` json
{
  "timestamp": "2026-11-05T10:00:00Z",
  "status": 409,
  "error": "CONFLICT",
  "message": "The selected appointment slot is no longer available.",
  "path": "/api/v1/appointments"
}
```

Never return SQL details, stack traces, secrets, or sensitive health
information in generic error messages.

------------------------------------------------------------------------

## 20. Git and Repository Strategy

For a fast MVP, use either:

-   Two repositories: `mediconnect-frontend` and `mediconnect-backend`,
    or
-   One repository with separate `frontend/` and `backend/` directories.

If separate repositories are used, keep API contracts documented and
versioned. The frontend and backend must use the same agreed endpoint
paths, field names, enum values, and error formats.

Suggested branch approach:

-   `main`: stable code.
-   `develop`: integration branch if needed.
-   `feature/<name>`: focused feature branches.

Commit in small, meaningful units. Never commit credentials, patient
data, production documents, or real secrets.

------------------------------------------------------------------------

## 21. Future Scope (After Phase 1)

Potential future enhancements:

-   Admin/operations console, if operationally required.
-   Online payment integration.
-   Patient-doctor secure messaging.
-   Email and SMS notifications.
-   Family profiles and delegated access.
-   ABDM/ABHA integration, subject to applicable integration
    requirements.
-   Pharmacy and laboratory integrations.
-   Multi-language interface.
-   Advanced audit and consent management.
-   Clinical document versioning and record amendments.
-   Managed video infrastructure or scalable SFU.
-   Advanced analytics.
-   Mobile applications.

Future features must be added through explicit scope decisions and
database/API migrations rather than being assumed part of Phase 1.

------------------------------------------------------------------------

## 22. Working Agreement for AI-Assisted Development

This section is intended to make this document useful as persistent
project context when working with an AI coding assistant.

When using this file as project context:

1.  Treat this document as the baseline specification for MediConnect
    Phase 1.
2.  Do not add an Admin role or Admin dashboard unless the project owner
    explicitly changes the scope.
3.  Use only Patient and Doctor roles in the Phase 1 application.
4.  Preserve the React.js + Java Spring Boot + PostgreSQL architecture
    unless a change is explicitly approved.
5.  Do not start coding a large set of modules at once. Work
    incrementally and explain the purpose of each layer.
6.  Before creating or changing entities, inspect the existing project
    structure and migrations.
7.  Do not invent existing files, endpoints, database columns, or
    completed functionality. Inspect the repository first.
8.  Use Flyway migrations for schema changes.
9.  Use DTOs, service-layer business logic, repository interfaces,
    validation, and centralized exception handling.
10. Enforce ownership and role authorization on the backend, not only in
    React.
11. Never expose medical records through public URLs or unauthenticated
    endpoints.
12. Protect appointment booking against concurrent requests and double
    booking.
13. Keep clinical records auditable; do not silently overwrite issued
    prescriptions or finalized clinical notes.
14. When a requirement is ambiguous, state the ambiguity and ask one
    focused question before making a consequential architectural
    assumption.
15. When proposing a change that affects scope, database relationships,
    API contracts, or security, explain the impact before implementing
    it.
16. For each feature, include relevant tests and update this document or
    a linked technical decision record when the agreed architecture
    changes.
17. Do not claim that the platform is production-ready or legally
    compliant without appropriate independent review.

### Preferred implementation response format

For each coding task, provide:

-   What is being implemented.
-   Files to create or modify.
-   Explanation of the design.
-   Complete code for the requested scope.
-   Configuration or migration changes.
-   How to run and test it.
-   Known limitations or next dependencies.

------------------------------------------------------------------------

## 23. Current Project Decisions and Open Items

### Confirmed decisions

-   Product name: MediConnect.
-   Phase 1 contains only Patient and Doctor roles.
-   No Admin role or Admin dashboard in Phase 1.
-   Frontend: React.js.
-   Backend: Java Spring Boot.
-   Primary database: PostgreSQL.
-   Architecture: modular monolith.
-   API style: REST under `/api/v1`.
-   Persistence: Spring Data JPA/Hibernate.
-   Schema migrations: Flyway.
-   Password hashing: BCrypt.
-   Virtual consultation: WebRTC with signaling and suitable STUN/TURN
    infrastructure.
-   Medical documents: private object storage with metadata in
    PostgreSQL.
-   Initial logical database inventory: 14 tables.

### Decisions to confirm during implementation

-   Java and Spring Boot exact patch versions.
-   JavaScript versus TypeScript for React.
-   JWT storage and refresh-token strategy.
-   Whether appointments are instant-confirmed or require doctor
    approval.
-   Appointment duration and cancellation cutoff policy.
-   Consultation join window before/after scheduled time.
-   Whether doctor profile verification is performed manually before
    launch and how the trusted operator is authenticated.
-   Object storage provider.
-   WebRTC provider versus self-managed signaling/media infrastructure.
-   Whether PDF prescription generation is mandatory for the first
    usable release.
-   Exact consent, audit, retention, and privacy workflows required for
    the intended deployment.

------------------------------------------------------------------------

## 24. Definition of Done --- Phase 1

Phase 1 should not be considered complete merely because the screens
look finished.

It is complete when:

-   [ ] Patient registration and login work.
-   [ ] Doctor registration and login work.
-   [ ] Role-based access is enforced by Spring Security.
-   [ ] Patient and doctor profiles can be managed.
-   [ ] Doctor verification status controls bookability.
-   [ ] Verified doctors can create and manage slots.
-   [ ] Patients can search doctors and view availability.
-   [ ] Appointment booking is transactional and concurrency-safe.
-   [ ] Patients and doctors can view their own relevant appointments.
-   [ ] Cancellation and completion transitions work correctly.
-   [ ] Consultation joining checks identity, ownership, status, and
    time window.
-   [ ] Audio/video communication works in the supported deployment
    environment.
-   [ ] Medical documents are stored privately and access-controlled.
-   [ ] Doctors can create consultation notes for their appointments.
-   [ ] Doctors can issue prescriptions with one or more items.
-   [ ] Patients can view their authorized records and prescriptions.
-   [ ] In-app notifications work for both roles.
-   [ ] Core backend and frontend tests pass.
-   [ ] Responsive and accessibility checks are completed.
-   [ ] Secrets and sensitive data are not committed or exposed in logs.
-   [ ] Deployment configuration and setup instructions are documented.

------------------------------------------------------------------------

**End of MediConnect Phase 1 Project Specification**

This document is the working baseline. Update it deliberately when
product scope, architecture, database design, or security decisions
change.
