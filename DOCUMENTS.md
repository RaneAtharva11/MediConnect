# Testing medical documents locally

Use synthetic data only. This development setup has no malware scanner. Keep the local HTTP server on loopback. Require HTTPS before using a remote server.

## Storage

Run this once in PowerShell to generate a key and copy it to the clipboard.

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes) | Set-Clipboard
```

Save the value in a password manager and set STORAGE_ENCRYPTION_KEY in the private IntelliJ run configuration. Clear the clipboard afterward. Never commit the key. Keep the same key across restarts. Losing it makes previously stored files unreadable.

With STORAGE_BUCKET unset, files go under the current user's home directory in .mediconnect/documents. Override with STORAGE_DIRECTORY. Restrict the directory to the service account. The backend can start without a key, but file storage requests will return 503.

For S3, set STORAGE_BUCKET and STORAGE_REGION for an existing private bucket with public access blocked. Provide a workload role or STORAGE_ACCESS_KEY and STORAGE_SECRET_KEY. Optional STORAGE_ENDPOINT must use HTTPS. Grant only the required object read, write and rollback delete permissions. Use a bucket supporting AES256 server-side encryption. Changing storage locations requires migrating existing objects.

## Postman

Start the backend and log in. Use the access token as a Bearer token. All paths below are relative to http://localhost:8081/api/v1.

1. POST /patients/me/documents with Body > form-data. Set file to File and choose a small JPEG, PNG or unencrypted PDF up to 5 MiB. Set documentType to REPORT, XRAY, PRESCRIPTION or OTHER. Let Postman generate the multipart header.
2. Omit appointmentId for a patient-only document. Supplying an eligible appointmentId shares the file with that appointment's verified doctor.
3. Expect 201 and copy the returned id. GET /patients/me/documents lists your files. GET /documents/{id} returns metadata. Append /preview or /download for the bytes.
4. With the assigned doctor's token, POST /patients/{patientId}/documents requires the patient profile UUID and the appointmentId field. Only confirmed or completed visits qualify.
5. A different patient should receive 404 for the same file. An unauthenticated request should receive 401.

Content parsing checks format only. Before production, add malware scanning and quarantine, restrict storage access, verify transport security and review access logging and retention.
