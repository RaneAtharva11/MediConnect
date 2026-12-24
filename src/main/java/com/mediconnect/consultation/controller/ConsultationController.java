package com.mediconnect.consultation.controller;

import com.mediconnect.consultation.dto.ConsultationDtos.*;
import com.mediconnect.consultation.service.ConsultationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments/{id}")
public class ConsultationController {
    private final ConsultationService service;

    public ConsultationController(ConsultationService service) {
        this.service = service;
    }

    @PostMapping("/consultation/join")
    public Join join(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.join(id, UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/consultation/connected")
    public Session connected(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Connection body) {
        return service.connected(id, UUID.fromString(jwt.getSubject()), body.roomToken());
    }

    @GetMapping("/consultation")
    public Session metadata(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.metadata(id, UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/consultation/end")
    public Session end(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "false") boolean failed) {
        return service.end(id, UUID.fromString(jwt.getSubject()), failed);
    }

    @PostMapping("/notes")
    public Note write(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WriteNote body) {
        return service.write(id, UUID.fromString(jwt.getSubject()), body);
    }

    @GetMapping("/notes")
    public Note read(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.read(id, UUID.fromString(jwt.getSubject()));
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void invalidTransition() {}
}
