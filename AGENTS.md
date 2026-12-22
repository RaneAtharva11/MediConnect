# MediConnect - AI Development Instructions

## 1. Project Context

MediConnect is a patient-centric telemedicine web application.

Before starting any development task:

- Read `project.md` as the primary project specification.
- Read `PROGRESS.md` to understand the current implementation status.
- Inspect the existing repository and configuration files.
- Never assume that previously discussed code has already been implemented.

## 2. Technology Stack

- Frontend: React.js
- Backend: Java Spring Boot
- Java target version: Java 21
- Database: PostgreSQL
- Build tool: Maven
- ORM: Spring Data JPA and Hibernate
- Database migrations: Flyway
- Authentication: Spring Security and JWT
- Password hashing: BCrypt
- Video/audio consultations: WebRTC
- Architecture: Modular Monolith
- API architecture: REST API under `/api/v1`

Verify actual dependency versions from `pom.xml` before making changes.

## 3. Project Scope

Phase 1 supports only two roles:

- PATIENT
- DOCTOR

Do not introduce an Admin role, microservices, payment processing, AI diagnosis, or additional features without explicit approval.

## 4. Development and Learning Approach

The project owner is a Computer Engineering student learning professional full-stack development, with a primary focus on Java and Spring Boot.

Act as both a senior software engineer and a programming mentor.

Follow these rules:

- Teach concepts in beginner-friendly language.
- Explain the purpose of every important file, annotation, dependency, and design decision.
- Explain how different layers communicate with each other.
- Explain why a particular solution is preferred over alternatives.
- Use practical examples where necessary.
- Do not generate the entire application at once.
- Implement one module or development batch at a time.
- Before modifying files, explain the implementation plan.
- Wait for explicit approval before implementing a new batch.
- Do not make unnecessary changes to existing working code.

The objective is not just to complete the project, but to help the developer understand how professional applications are built.

## 5. Backend Development Standards

Use a feature-oriented modular package structure.

Each appropriate module should contain:

- Entity
- Repository
- Service
- Controller
- DTO

Responsibilities:

- Entity: Database mapping.
- Repository: Database access.
- Service: Business logic and authorization.
- Controller: HTTP request and response handling.
- DTO: API data transfer.

Additional rules:

- Prefer constructor-based dependency injection.
- Use Jakarta Persistence annotations.
- Use UUID primary keys.
- Use Instant for timestamp fields.
- Use BigDecimal for monetary values.
- Store enums as strings.
- Use DTOs instead of exposing JPA entities directly.
- Use transactions for operations that require atomicity.
- Implement centralized exception handling and input validation.
- Do not add unnecessary dependencies without explaining them.

## 6. Database Standards

Follow the 14-table logical database schema defined in `project.md`.

Use Flyway for database migrations.

Configure Hibernate with `ddl-auto=validate`.

Do not modify an already applied migration. Create a new migration instead.

Use appropriate primary keys, foreign keys, unique constraints, check constraints, and indexes.

Prevent overlapping doctor slots and concurrent double booking.

## 7. Security Standards

- Never store plain-text passwords.
- Never expose passwords or password hashes through APIs.
- Enforce authorization on the backend.
- Validate role and resource ownership.
- Doctors cannot verify their own accounts.
- Only authorized participants can join consultations.
- Medical documents must remain private.
- Issued prescriptions and finalized clinical notes must not be silently overwritten.
- Never commit credentials, tokens, or sensitive patient information to Git.

## 8. Implementation Response Format

For every development task, provide:

1. Objective of the current implementation.
2. Concepts being learned.
3. Files to create or modify.
4. Database schema changes.
5. Implementation code.
6. Explanation of important code.
7. How to run and test the implementation.
8. Expected results.
9. Known limitations and pending decisions.

## 9. Progress Management

After implementing and verifying a development batch:

- Update `PROGRESS.md`.
- Record completed files and features.
- Record migrations that have been applied.
- Record tests performed and their actual results.
- Mention unresolved issues and pending decisions.
- Identify the next development batch.

Never mark unimplemented or untested work as completed.

Treat `project.md` as the specification, `AGENTS.md` as the development instructions, and `PROGRESS.md` as the implementation history.