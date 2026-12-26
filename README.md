# <img src="frontend/public/mark.svg" alt="" width="32"> MediConnect

MediConnect is a telemedicine portfolio project. Patients can find a doctor, book a visit and join a video call. Doctors can manage availability, write consultation notes and issue prescriptions.

## How to sign in as a doctor

**Request a verified test account** from the maintainer, [@RaneAtharva11](https://github.com/RaneAtharva11). If you received this project by email or message, reply privately to ask for the website link, test email and password. Keep login details out of GitHub issues and comments.

1. Open the website link and go to **Sign in** (`/login`).
2. Enter the supplied email and password. Select **Sign in**. MediConnect opens the doctor dashboard automatically.
3. Open **My profile** and check for the **Verified** badge. If you see **Pending**, ask the maintainer to check the account.

**Created your own account?** New doctor accounts stay `PENDING` until the maintainer verifies them manually. Patients can then find the doctor, book a visit and join a video consultation.

> Use fictional names, records and files only. Anyone using the same account can see its history and make changes. Sign out when you finish.

## Try a video consultation

Use two browser profiles or devices so the doctor and patient can stay signed in at the same time.

| Role | What to do |
| --- | --- |
| Doctor | Open **Availability → Add slot**, choose a future time and select **Save slot**. |
| Patient | Sign in or create a test patient account. Open **Find a doctor**, search for the doctor's name, choose **View slots** and confirm the booking. |
| Both | During the booked time, open **Appointments**, select the visit and choose **Join consultation → Join call**. Allow camera and microphone access. |

The doctor can save draft notes during the call. After completing the visit, the doctor can share the notes and issue a test prescription. The patient can then view both.

## Run locally

The frontend uses React and TypeScript. The Spring Boot backend uses PostgreSQL and coordinates WebRTC calls over WebSockets. Accounts belong to the database for the site you're using. A fresh local database has its own accounts.

[Setup and API guide](frontend/README.md) · [Local Postman walkthrough](POSTMAN.md) · [Development progress](PROGRESS.md)
