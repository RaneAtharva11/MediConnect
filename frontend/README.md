# MediConnect web client · Batch 13

The React app connects patients and doctors to the existing Spring Boot service. It follows the two Phase 1 roles from project.md. Verification stays outside the web client. All dashboard counts, profiles, slots and documents come from the API.

## Run locally on Windows

Use your configured PostgreSQL database, JDK 21 or later, and Node.js with npm. The browser workflow was developed with Node 24 and Chrome. Use fictional accounts and records only.

In the project directory containing pom.xml, start the updated backend in IntelliJ or run this command.

```powershell
.\mvnw.cmd spring-boot:run
```

In a second terminal, start from that same directory.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Open [http://localhost:5173](http://localhost:5173). Vite proxies /api and /ws to http://127.0.0.1:8081. Set MEDICONNECT_BACKEND before running Vite if the Spring port changes. Restart Spring after updating the Java code. Sign in again to get an access token with a role. Never put server secrets in frontend environment variables.

For a local call, use two separate browser profiles signed in as a verified doctor and a patient. A new doctor is PENDING and will not appear in search. The doctor adds an availability slot. The patient finds the doctor and books the slot. Open the appointment in both profiles during the reserved time. Select **Join consultation** and then **Join call**. Grant microphone and camera permissions. Two devices may be needed when a camera is exclusive. Use the automated workflow below to avoid hardware and verification dependencies.

A doctor can save private drafts while the session is active. Save before navigating away. **Leave** stops local media and allows rejoining. **End call** lets the doctor complete a successful appointment or mark an unsuccessful attempt for retry during the slot. A completed appointment supports finalizing notes and issuing the prescription. Patients only see shared notes and issued prescriptions.

## Which page calls which API

All paths in the table start with `/api/v1`. Braces denote server identifiers. A path following a verb is a distinct operation. React Query caches server state in memory, refreshes after writes and clears the cache on sign-out. An absent consultation, note or prescription draft returns 404 before creation.

| Client page or component | HTTP operations |
| --- | --- |
| Auth and the sign-out button | POST /auth/register/patient, POST /auth/register/doctor, POST /auth/login, POST /auth/logout, POST /auth/forgot-password, POST /auth/reset-password |
| Portal identity and patient profile | GET /patients/me, GET /doctors/me, PATCH /patients/me |
| Allergies | GET and POST /patients/me/allergies, PUT and DELETE /patients/me/allergies/{id} |
| Professional profile | GET and PATCH /doctors/me/profile, GET /specializations, PUT and DELETE /doctors/me/specializations/{id} |
| Find a doctor and booking | GET /doctors with optional name, specialization, date, zone and paging, GET /doctors/{id}, GET /doctors/{id}/slots, POST /appointments |
| Availability | GET and POST /doctors/me/slots, PATCH and DELETE /doctors/me/slots/{id} |
| Dashboards, appointment lists and My patients | GET /patients/me/appointments, GET /doctors/me/appointments. Patient history is restricted to visits shared with that doctor. |
| Appointment details | GET /appointments/{id}, POST /appointments/{id}/cancel, POST /appointments/{id}/complete, POST /appointments/{id}/no-show |
| Video room | GET /appointments/{id}/consultation, POST /appointments/{id}/consultation/join, POST /appointments/{id}/consultation/connected, POST /appointments/{id}/consultation/end with the failed flag |
| Consultation notes | GET and POST /appointments/{id}/notes |
| Medical records and shared files | GET and POST /patients/me/documents, GET /doctors/me/appointments/{id}/documents, POST /patients/{patientId}/documents |
| Preview and download | GET /documents/{id}, GET /documents/{id}/preview, GET /documents/{id}/download |
| Doctor prescription editor | GET /doctors/me/appointments/{id}/prescription, POST /appointments/{id}/prescriptions, POST /prescriptions/{id}/items, PATCH /prescriptions/{id}/items/{itemId}, POST /prescriptions/{id}/issue |
| Patient prescriptions | GET /patients/me/prescriptions, GET /prescriptions/{id} |
| Notifications and header | GET /notifications, GET /notifications/unread-count, PATCH /notifications/{id}/read |

The two new doctor reads support reopening an appointment with its documents and saved prescription. No migration was needed. The database still uses V1 through V12. There is no Phase 1 admin portal, instant messaging, Google sign-in or ratings API.

## Read the code in this order

1. [main.tsx](src/main.tsx) mounts React, chooses the portal from the access token and renders routes. The JWT role only controls navigation. Spring authenticates and authorizes every protected operation.
2. [api.ts](src/api.ts) describes the DTOs and adds bearer tokens to authenticated fetch requests. For file uploads, FormData lets the browser construct the multipart boundary. [ui.tsx](src/ui.tsx) contains the shared forms, messages and query helpers.
3. [Auth.tsx](src/Auth.tsx), [Profile.tsx](src/Profile.tsx) and [Overview.tsx](src/Overview.tsx) cover onboarding, personal and professional profiles, dashboards and alerts. Remember email saves only the email. The access token is kept in this tab's session storage. Medical data is not persisted by the query cache.
4. [Schedule.tsx](src/Schedule.tsx) displays local dates and sends instants in UTC. Follow api.book to see why an appointment ID comes from the server. If another patient books first, the client refreshes availability after the 409 response.
5. [Visits.tsx](src/Visits.tsx), [Documents.tsx](src/Documents.tsx) and [Prescriptions.tsx](src/Prescriptions.tsx) implement the visit lifecycle, file access and draft-to-final transitions. Preview and download use authenticated requests and temporary blob URLs. Print uses the browser's print dialog.
6. [Room.tsx](src/Room.tsx) handles controls and lifecycle. [peer.ts](src/peer.ts) manages media and signaling. Compare the browser events to [SignalingHandler.java](../src/main/java/com/mediconnect/consultation/signaling/SignalingHandler.java) and [ConsultationService.java](../src/main/java/com/mediconnect/consultation/service/ConsultationService.java).

## How the video connection works

```text
Doctor browser              Spring Boot                Patient browser
    |--- join + credentials --->|<--- join + credentials ---|
    |<---- JOINED, READY -------|------ JOINED, READY ----->|
    |------- SDP offer -------->|-------- SDP offer ------->|
    |<------ SDP answer --------|<------- SDP answer -------|
    |<------ ICE candidates --->|<------ ICE candidates --->|
    |<=========== audio and video directly or via TURN ====>|
    |----- report connected --->|<---- report connected ----|
```

- getUserMedia supplies tracks after the user chooses to join. The API validates the appointment, participant, verification status and time window. A short-lived room token and the access token travel in the first WebSocket message to /ws/signaling. Neither is sent in a URL.
- A room accepts one browser per role. The doctor sends the offer. The patient responds with an answer. SDP describes the proposed media. ICE candidates describe potential network paths. The browser buffers early candidates until the remote description is set.
- RTCPeerConnection carries media. Spring handles signaling and visit state. The client reports a successful media connection through REST. The session becomes ACTIVE after both confirmations. A fresh ticket is requested if the other participant was slow to join.
- Leaving stops local tracks and closes the socket. A peer disconnect allows rejoining. The server periodically checks the account, visit window, room and session status. The doctor explicitly decides whether the visit succeeded. A login prompt appears near access-token expiry during a call.
- Study React hooks and effect cleanup, protected routing, TanStack Query invalidation, Java DTOs, JWT audiences, WebSocket lifecycles, SDP offer/answer, ICE, STUN and TURN. Use the browser Network panel to follow requests. Do not share captures that contain credentials or health data.

## Configuration and limits

- Use localhost for local camera access. For separate devices serve the client and APIs on HTTPS and proxy /ws with WebSocket upgrade support over WSS. Set CORS_ALLOWED_ORIGINS to the exact permitted web origin. The default is http://localhost:5173.
- Set STUN_URL to your STUN endpoint and TURN_URL and TURN_SECRET to your Coturn endpoint and shared REST secret on the backend. Spring supplies temporary TURN credentials. Without configuration only local ICE candidates are available. Cross-network calls may fail. The signaling room registry is local to a single Spring process.
- The access token lifetime defaults to 15 minutes. JWT_ACCESS_TOKEN_MINUTES supports 1 through 60. For persistent signing configure JWT_SECRET on the server. Follow [DOCUMENTS.md](../DOCUMENTS.md) for storage encryption. The real reset service requires Spring Mail, RESET_FROM and an HTTPS RESET_URL ending in /reset-password. The reset token is carried in the link fragment.
- Remote network traversal, hardware compatibility, production mail and storage, privacy controls and deployment review remain separate checks. Use only test data. Browser media is not recorded or stored by this implementation.

## Reproduce the checks

From the project root after installing frontend dependencies, run these commands.

```powershell
npm.cmd --prefix frontend run build
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File frontend/tests/local.ps1
```

The first command type-checks TypeScript and bundles with Vite. The second runs the Maven tests, starts the packaged app on 18081, and exercises React in two isolated headless Chrome contexts with generated camera and microphone tracks. It needs free loopback ports 55492, 18081, 15173 and 12525. The script uses PostgreSQL 18 under Program Files by default. Pass -Bin for a different PostgreSQL bin directory or set CHROME_PATH for a different Chrome executable. Use -BrowserOnly for an iteration that skips the Maven tests.

The test creates a temporary PostgreSQL cluster with a random password. It verifies only its synthetic doctor, moves only its synthetic slots to simulate the clock and sends reset mail to an in-memory loopback inbox. Screenshots and build logs stay under the ignored target directory. The harness shuts down its own Java process and removes its temporary cluster.

## Artwork

The original [doctor illustration](public/doctor.png) was generated with the built-in image generator on a transparent background. The [brand mark](public/mark.svg) is an inline SVG design. DM Sans is bundled locally through Fontsource. The generation prompt was

```text
Create one isolated high-end editorial vector-like illustration for the authentication screen of a premium telemedicine web app. Square composition, transparent background. Main character centered: one friendly young adult Indian woman doctor with medium warm brown skin, expressive kind dark eyes and a relaxed confident smile. Dark ink navy hair in a neat high ponytail, single small stud earring. Three-quarter view facing slightly right looking down at a midnight-blue tablet held with one hand, other hand gently tapping the screen, white doctor's coat, vivid teal scrubs, stethoscope draped over her neck. Beautiful hand-drawn contemporary flat editorial illustration with layered shapes, crisp delicate details, subtle grain and graceful gestural curves, stylized but believable anatomy, modern, warm, charming. Behind her a large round soft sky-blue disc, layered pale turquoise and cornflower blue tall decorative leaves and big simple foliage arranged at the base framing her waist. A few tiny plus signs and sparkle marks. Include one small tilted white rounded square tile with a solid vivid royal blue VIDEO CAMERA icon floating to her upper left and a matching white rounded square tile with a simple vivid teal HEART PULSE icon floating to the right. Soft ambient shadows under the two floating tiles. Keep airy. A neatly contained composition with a gently rounded base, all elements including foliage fully inside frame, very little margin. Restrained azure, deep navy, turquoise and white palette. Transparent outside the illustration so it looks lovely against a pale blue background. No type, no lettering, no borders, no charts or text, no web layout.
```
