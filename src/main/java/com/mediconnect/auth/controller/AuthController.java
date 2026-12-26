package com.mediconnect.auth.controller;

import com.mediconnect.auth.dto.AuthRequests.*;
import com.mediconnect.auth.service.AuthService;
import com.mediconnect.auth.service.PasswordRecovery;
import com.mediconnect.user.entity.Role;
import com.mediconnect.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;
    private final UserRepository users;
    private final Map<String, Integer> attempts = new HashMap<>();
    private long window;

    private final PasswordRecovery recovery;

    public AuthController(AuthService auth, UserRepository users, PasswordRecovery recovery) {
        this.recovery = recovery;
        this.auth = auth;
        this.users = users;
    }

    // Single-instance development limit for expensive BCrypt operations.
    private synchronized void checkLimit(HttpServletRequest request) {
        long minute = System.currentTimeMillis() / 60000;
        if (minute != window) {
            attempts.clear();
            window = minute;
        }
        if (attempts.merge(request.getRemoteAddr(), 1, Integer::sum) > 20) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    @PostMapping("/auth/register/patient")
    @ResponseStatus(HttpStatus.CREATED)
    public void registerPatient(@Valid @RequestBody Registration body, HttpServletRequest request) {
        checkLimit(request);
        auth.register(body, Role.PATIENT);
    }

    @PostMapping("/auth/register/doctor")
    @ResponseStatus(HttpStatus.CREATED)
    public void registerDoctor(@Valid @RequestBody Registration body, HttpServletRequest request) {
        checkLimit(request);
        auth.register(body, Role.DOCTOR);
    }

    @PostMapping("/auth/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgot(@Valid @RequestBody PasswordRecovery.Forgot body, HttpServletRequest request) {
        checkLimit(request);
        recovery.request(body.email());
    }

    @PostMapping("/auth/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody PasswordRecovery.Reset body, HttpServletRequest request) {
        checkLimit(request);
        recovery.reset(body);
    }

    @PostMapping("/auth/login")
    public Map<String, String> login(@Valid @RequestBody Login body, HttpServletRequest request) {
        checkLimit(request);
        return Map.of("accessToken", auth.login(body), "tokenType", "Bearer");
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt token) {
        auth.logout(UUID.fromString(token.getSubject()), Long.parseLong(token.getClaimAsString("ver")));
    }

    public record Account(UUID id, String fullName, String email, Role role) {}

    @GetMapping("/doctors/me")
    public Account me(@AuthenticationPrincipal Jwt token) {
        var user = users.findById(UUID.fromString(token.getSubject())).orElseThrow();
        return new Account(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }

    // Keep rejected fields and stack traces out of authentication responses.
    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidRequest() {}

    @ExceptionHandler(ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<Void> rejected(ResponseStatusException error) {
        return org.springframework.http.ResponseEntity.status(error.getStatusCode()).build();
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void registrationConflict() {}
}
