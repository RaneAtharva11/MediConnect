package com.mediconnect.patient.service;

import com.mediconnect.patient.entity.*;
import com.mediconnect.patient.repository.*;
import com.mediconnect.user.entity.Role;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional
public class PatientService {
    private final PatientProfileRepository profiles;
    private final PatientAllergyRepository allergies;

    public PatientService(PatientProfileRepository profiles, PatientAllergyRepository allergies) {
        this.profiles = profiles;
        this.allergies = allergies;
    }

    public record Change(@Size(max=120) String fullName, @Size(max=20) String phone,
                         @Past LocalDate dateOfBirth, @Size(max=30) String gender,
                         @Size(max=5) String bloodGroup, @Size(max=1000) String address,
                         @Size(max=120) String emergencyContactName, @Size(max=20) String emergencyContactPhone) {}
    public record Profile(UUID id, UUID patientId, String email, Role role, String fullName, String phone,
                          LocalDate dateOfBirth, String gender, String bloodGroup, String address,
                          String emergencyContactName, String emergencyContactPhone) {}
    public record AllergyInput(@NotBlank @Size(max=150) String allergen, @Size(max=2000) String reaction,
                               PatientAllergy.Severity severity) {}
    public record Allergy(UUID id, String allergen, String reaction, PatientAllergy.Severity severity) {
        static Allergy from(PatientAllergy a) {
            return new Allergy(a.getId(), a.getAllergen(), a.getReaction(), a.getSeverity());
        }
    }

    private PatientProfile own(UUID user) {
        return profiles.findByUser_Id(user).orElseThrow();
    }

    @Transactional(readOnly = true)
    public Profile profile(UUID user) {
        var p = own(user);
        var u = p.getUser();
        return new Profile(u.getId(), p.getId(), u.getEmail(), u.getRole(), u.getFullName(), u.getPhone(),
                p.getDateOfBirth(), p.getGender(), p.getBloodGroup(), p.getAddress(),
                p.getEmergencyContactName(), p.getEmergencyContactPhone());
    }

    public Profile update(UUID user, Change c) {
        var p = own(user);
        if (c.fullName() != null) {
            if (c.fullName().isBlank()) throw new IllegalArgumentException();
            p.getUser().setFullName(c.fullName().strip());
        }
        if (c.phone() != null) p.getUser().setPhone(c.phone());
        if (c.dateOfBirth() != null) p.setDateOfBirth(c.dateOfBirth());
        if (c.gender() != null) p.setGender(c.gender());
        if (c.bloodGroup() != null) p.setBloodGroup(c.bloodGroup());
        if (c.address() != null) p.setAddress(c.address());
        if (c.emergencyContactName() != null) p.setEmergencyContactName(c.emergencyContactName());
        if (c.emergencyContactPhone() != null) p.setEmergencyContactPhone(c.emergencyContactPhone());
        return profile(user);
    }

    @Transactional(readOnly = true)
    public List<Allergy> list(UUID user) {
        return allergies.findAllByPatient_IdOrderByCreatedAtDesc(own(user).getId()).stream()
                .map(Allergy::from).toList();
    }

    public Allergy save(UUID user, UUID id, AllergyInput input) {
        var patient = own(user);
        var a = id == null ? new PatientAllergy() : allergies.findByIdAndPatient_Id(id, patient.getId()).orElseThrow();
        String name = input.allergen().strip();
        if (!name.equalsIgnoreCase(a.getAllergen()) && allergies.existsByPatient_IdAndAllergenIgnoreCase(patient.getId(), name)) {
            throw new IllegalStateException("Duplicate allergy");
        }
        a.setPatient(patient);
        a.setAllergen(name);
        a.setReaction(input.reaction());
        a.setSeverity(input.severity());
        return Allergy.from(allergies.save(a));
    }

    public void remove(UUID user, UUID id) {
        allergies.delete(allergies.findByIdAndPatient_Id(id, own(user).getId()).orElseThrow());
    }
}
