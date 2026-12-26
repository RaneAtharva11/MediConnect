package com.mediconnect.document.controller;

import com.mediconnect.document.dto.DocumentInfo;
import com.mediconnect.document.entity.MedicalDocument.Type;
import com.mediconnect.document.service.DocumentService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class DocumentController {
    private final DocumentService service;

    public DocumentController(DocumentService service) { this.service = service; }

    @PostMapping("/patients/me/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentInfo upload(Principal actor, @RequestParam MultipartFile file,
                               @RequestParam Type documentType, @RequestParam(required = false) UUID appointmentId) {
        return service.upload(UUID.fromString(actor.getName()), null, appointmentId, documentType, file);
    }

    @PostMapping("/patients/{patientId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentInfo uploadForPatient(Principal actor, @PathVariable UUID patientId,
                                         @RequestParam MultipartFile file, @RequestParam Type documentType,
                                         @RequestParam UUID appointmentId) {
        return service.upload(UUID.fromString(actor.getName()), patientId, appointmentId, documentType, file);
    }

    @GetMapping("/patients/me/documents")
    public List<DocumentInfo> list(Principal actor) {
        return service.list(UUID.fromString(actor.getName()));
    }

    @GetMapping("/doctors/me/appointments/{id}/documents")
    public List<DocumentInfo> shared(Principal actor, @PathVariable UUID id) {
        return service.shared(UUID.fromString(actor.getName()), id);
    }

    @GetMapping("/documents/{id}")
    public DocumentInfo metadata(Principal actor, @PathVariable UUID id) {
        return service.metadata(UUID.fromString(actor.getName()), id);
    }

    @GetMapping({"/documents/{id}/download", "/documents/{id}/preview"})
    public ResponseEntity<byte[]> download(Principal actor, @PathVariable UUID id,
                                            jakarta.servlet.http.HttpServletRequest request) {
        var file = service.download(UUID.fromString(actor.getName()), id);
        var disposition = request.getRequestURI().endsWith("/preview")
                ? ContentDisposition.inline() : ContentDisposition.attachment();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("Content-Security-Policy", "sandbox; default-src 'none'")
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.filename(file.info().documentName()).build().toString())
                .contentType(MediaType.parseMediaType(file.info().mimeType())).body(file.data());
    }
}
