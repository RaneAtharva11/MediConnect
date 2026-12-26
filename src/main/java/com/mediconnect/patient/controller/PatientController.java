package com.mediconnect.patient.controller;

import com.mediconnect.patient.service.PatientService;
import com.mediconnect.patient.service.PatientService.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/patients/me")
public class PatientController {
    private final PatientService patients;

    public PatientController(PatientService patients) { this.patients = patients; }

    @GetMapping
    public Profile me(Principal actor) {
        return patients.profile(UUID.fromString(actor.getName()));
    }

    @PatchMapping
    public Profile update(Principal actor, @Valid @RequestBody Change body) {
        return patients.update(UUID.fromString(actor.getName()), body);
    }

    @GetMapping("/allergies")
    public List<Allergy> list(Principal actor) {
        return patients.list(UUID.fromString(actor.getName()));
    }

    @PostMapping("/allergies")
    @ResponseStatus(CREATED)
    public Allergy add(Principal actor, @Valid @RequestBody AllergyInput body) {
        return patients.save(UUID.fromString(actor.getName()), null, body);
    }

    @PutMapping("/allergies/{id}")
    public Allergy replace(Principal actor, @PathVariable UUID id, @Valid @RequestBody AllergyInput body) {
        return patients.save(UUID.fromString(actor.getName()), id, body);
    }

    @DeleteMapping("/allergies/{id}")
    @ResponseStatus(NO_CONTENT)
    public void remove(Principal actor, @PathVariable UUID id) {
        patients.remove(UUID.fromString(actor.getName()), id);
    }
}
