package com.mediconnect.doctor.controller;

import com.mediconnect.doctor.service.DoctorService;
import com.mediconnect.doctor.service.DoctorService.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import static org.springframework.http.HttpStatus.NO_CONTENT;

@RestController
@RequestMapping("/api/v1")
public class DoctorController {
    private final DoctorService doctors;
    public DoctorController(DoctorService doctors) { this.doctors = doctors; }

    @GetMapping("/doctors")
    public List<Profile> search(@RequestParam(defaultValue = "") String name,
                                @RequestParam(defaultValue = "") String specialization,
                                @RequestParam(required = false) LocalDate date,
                                @RequestParam(defaultValue = "UTC") String zone,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size) {
        return doctors.search(name, specialization, date, zone, page, size);
    }

    @GetMapping("/doctors/{id}")
    public Profile published(@PathVariable UUID id) { return doctors.published(id); }

    @GetMapping("/doctors/me/profile")
    public Profile own(Principal actor) { return doctors.own(UUID.fromString(actor.getName())); }

    @PatchMapping("/doctors/me/profile")
    public Profile update(Principal actor, @Valid @RequestBody Change body) {
        return doctors.update(UUID.fromString(actor.getName()), body);
    }

    @GetMapping("/specializations")
    public List<Specialty> catalog() { return doctors.catalog(); }

    @PutMapping("/doctors/me/specializations/{id}")
    @ResponseStatus(NO_CONTENT)
    public void link(Principal actor, @PathVariable UUID id) {
        doctors.link(UUID.fromString(actor.getName()), id);
    }

    @DeleteMapping("/doctors/me/specializations/{id}")
    @ResponseStatus(NO_CONTENT)
    public void unlink(Principal actor, @PathVariable UUID id) {
        doctors.unlink(UUID.fromString(actor.getName()), id);
    }
}
