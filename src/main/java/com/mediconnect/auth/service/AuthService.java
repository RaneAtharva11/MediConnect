package com.mediconnect.auth.service;

import com.mediconnect.auth.dto.AuthRequests.*;
import com.mediconnect.doctor.entity.DoctorProfile;
import com.mediconnect.doctor.repository.DoctorProfileRepository;
import com.mediconnect.patient.entity.PatientProfile;
import com.mediconnect.patient.repository.PatientProfileRepository;
import com.mediconnect.security.JwtService;
import com.mediconnect.user.entity.*;
import com.mediconnect.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository users;
    private final DoctorProfileRepository doctors;
    private final PatientProfileRepository patients;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, DoctorProfileRepository doctors,
                       PatientProfileRepository patients, PasswordEncoder passwords, JwtService tokens) {
        this.users = users;
        this.doctors = doctors;
        this.patients = patients;
        this.passwords = passwords;
        this.tokens = tokens;
        dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public void register(Registration request, Role role) {
        if (tooLong(request.password()) || (role == Role.DOCTOR &&
                (request.licenseNumber() == null || request.licenseNumber().isBlank()
                || request.qualification() == null || request.qualification().isBlank()
                || request.experienceYears() == null || request.consultationFee() == null))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var user = new User(request.fullName().strip(), request.email().toLowerCase(Locale.ROOT),
                passwords.encode(request.password()), role);
        user.setPhone(request.phone());
        users.saveAndFlush(user);
        // Either both records commit, or neither does (including duplicate licenses).
        if (role == Role.PATIENT) {
            patients.save(new PatientProfile(user));
        } else {
            doctors.saveAndFlush(new DoctorProfile(user, request.licenseNumber().strip(),
                    request.qualification().strip(), request.experienceYears(), request.consultationFee()));
        }
    }

    public String login(Login request) {
        var user = users.findByEmailIgnoreCase(request.email());
        // Perform a BCrypt check even when the email is unknown.
        if (tooLong(request.password()) || !passwords.matches(request.password(),
                user.map(User::getPasswordHash).orElse(dummyHash))
                || user.isEmpty() || user.get().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return tokens.issue(user.get());
    }

    private boolean tooLong(String password) {
        // BCrypt limits bytes, while @Size counts Java characters.
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    @Transactional
    public void logout(UUID id, long version) {
        users.revokeTokens(id, version);
    }
}
