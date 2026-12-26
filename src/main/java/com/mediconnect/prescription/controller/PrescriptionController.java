package com.mediconnect.prescription.controller;

import com.mediconnect.prescription.dto.PrescriptionDtos.*;
import com.mediconnect.prescription.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1")
public class PrescriptionController {
    private final PrescriptionService service;

    public PrescriptionController(PrescriptionService service) {
        this.service = service;
    }

    @PostMapping("/appointments/{appointmentId}/prescriptions")
    @ResponseStatus(CREATED)
    public View create(Principal actor, @PathVariable UUID appointmentId,
                       @Valid @RequestBody(required = false) Draft draft) {
        return service.create(UUID.fromString(actor.getName()), appointmentId,
                draft == null ? null : draft.instructions());
    }

    @PostMapping("/prescriptions/{id}/items")
    @ResponseStatus(CREATED)
    public View add(Principal actor, @PathVariable UUID id, @Valid @RequestBody ItemInput input) {
        return service.add(UUID.fromString(actor.getName()), id, input);
    }

    @PatchMapping("/prescriptions/{id}/items/{itemId}")
    public View edit(Principal actor, @PathVariable UUID id, @PathVariable UUID itemId,
                     @Valid @RequestBody ItemInput input) {
        return service.edit(UUID.fromString(actor.getName()), id, itemId, input);
    }

    @PostMapping("/prescriptions/{id}/issue")
    public View issue(Principal actor, @PathVariable UUID id) {
        return service.issue(UUID.fromString(actor.getName()), id);
    }

    @GetMapping("/doctors/me/appointments/{id}/prescription")
    public org.springframework.http.ResponseEntity<View> forDoctor(Principal actor, @PathVariable UUID id) {
        return org.springframework.http.ResponseEntity.of(service.forDoctor(UUID.fromString(actor.getName()), id));
    }

    @GetMapping("/prescriptions/{id}")
    public View read(Principal actor, @PathVariable UUID id) {
        return service.read(UUID.fromString(actor.getName()), id);
    }

    @GetMapping("/patients/me/prescriptions")
    public List<View> issued(Principal actor) {
        return service.issued(UUID.fromString(actor.getName()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(NOT_FOUND)
    public void missing() {}

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(CONFLICT)
    public void closedOrEmpty() {}

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(BAD_REQUEST)
    public void invalidItem() {}
}
