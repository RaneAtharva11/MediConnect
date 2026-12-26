package com.mediconnect.doctor.controller;

import com.mediconnect.doctor.entity.*;
import com.mediconnect.doctor.service.DoctorAvailabilityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/doctors")
public class SlotController {
    private final DoctorAvailabilityService slots;
    public SlotController(DoctorAvailabilityService slots) { this.slots = slots; }

    public record Times(@NotNull Instant startAt, @NotNull Instant endAt) {}
    public record Block(@NotNull Boolean blocked) {}
    public record Slot(UUID id, Instant startAt, Instant endAt, SlotStatus status) {
        static Slot from(DoctorSlot slot) {
            return new Slot(slot.getId(), slot.getStartAt(), slot.getEndAt(), slot.getStatus());
        }
    }

    @PostMapping("/me/slots")
    @ResponseStatus(CREATED)
    public Slot create(Principal actor, @Valid @RequestBody Times body) {
        return Slot.from(slots.create(UUID.fromString(actor.getName()), body.startAt(), body.endAt()));
    }

    @GetMapping("/me/slots")
    public List<Slot> own(Principal actor) {
        return slots.own(UUID.fromString(actor.getName())).stream().map(Slot::from).toList();
    }

    @GetMapping("/{doctorId}/slots")
    public List<Slot> available(@PathVariable UUID doctorId) {
        return slots.findBookable(doctorId).stream().map(Slot::from).toList();
    }

    @PatchMapping("/me/slots/{id}")
    @ResponseStatus(NO_CONTENT)
    public void block(Principal actor, @PathVariable UUID id, @Valid @RequestBody Block body) {
        slots.setBlocked(UUID.fromString(actor.getName()), id, body.blocked());
    }

    @DeleteMapping("/me/slots/{id}")
    @ResponseStatus(NO_CONTENT)
    public void remove(Principal actor, @PathVariable UUID id) {
        slots.remove(UUID.fromString(actor.getName()), id);
    }
}
