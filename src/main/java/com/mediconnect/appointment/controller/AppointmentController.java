package com.mediconnect.appointment.controller;

import com.mediconnect.appointment.entity.*;
import com.mediconnect.appointment.service.AppointmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1")
public class AppointmentController {
    private final AppointmentService visits;

    public AppointmentController(AppointmentService visits) { this.visits = visits; }

    public record Booking(@NotNull UUID slotId, @Size(max = 2000) String reason) {}
    public record Cancellation(@Size(max = 2000) String reason) {}
    public record Created(UUID appointmentId) {}

    @PostMapping("/appointments")
    @ResponseStatus(CREATED)
    public Created book(Principal actor, @Valid @RequestBody Booking body) {
        return new Created(visits.book(UUID.fromString(actor.getName()), body.slotId(), body.reason()));
    }

    @GetMapping("/appointments/{id}")
    public AppointmentService.Detail get(Principal actor, @PathVariable UUID id) {
        return visits.detail(UUID.fromString(actor.getName()), id);
    }

    @GetMapping({"/patients/me/appointments", "/doctors/me/appointments"})
    public List<AppointmentService.Detail> history(Principal actor) {
        return visits.history(UUID.fromString(actor.getName()));
    }

    @PostMapping("/appointments/{id}/cancel")
    @ResponseStatus(NO_CONTENT)
    public void cancel(Principal actor, @PathVariable UUID id, @Valid @RequestBody(required = false) Cancellation body) {
        visits.cancel(UUID.fromString(actor.getName()), id, body == null ? null : body.reason());
    }

    @PostMapping("/appointments/{id}/complete")
    @ResponseStatus(NO_CONTENT)
    public void complete(Principal actor, @PathVariable UUID id) {
        visits.finish(UUID.fromString(actor.getName()), id, AppointmentStatus.COMPLETED);
    }

    @PostMapping("/appointments/{id}/no-show")
    @ResponseStatus(NO_CONTENT)
    public void missed(Principal actor, @PathVariable UUID id) {
        visits.finish(UUID.fromString(actor.getName()), id, AppointmentStatus.NO_SHOW);
    }
}
