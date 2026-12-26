package com.mediconnect.doctor.service;

import com.mediconnect.doctor.entity.*;
import com.mediconnect.doctor.repository.*;
import com.mediconnect.user.entity.*;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class DoctorService {
    private final DoctorProfileRepository doctors;
    private final SpecializationRepository catalog;
    private final DoctorSpecializationRepository links;

    public DoctorService(DoctorProfileRepository doctors, SpecializationRepository catalog,
                         DoctorSpecializationRepository links) {
        this.doctors = doctors;
        this.catalog = catalog;
        this.links = links;
    }

    public record Specialty(UUID id, String name) {
        static Specialty from(Specialization s) { return new Specialty(s.getId(), s.getName()); }
    }

    public record Profile(UUID id, String fullName, String qualification, int experienceYears,
                          BigDecimal consultationFee, String bio, VerificationStatus verificationStatus,
                          List<Specialty> specializations) {}
    public record Change(@Size(max=150) String qualification, @PositiveOrZero Integer experienceYears,
                         @PositiveOrZero @Digits(integer=8, fraction=2) BigDecimal consultationFee,
                         @Size(max=4000) String bio) {}

    private Profile view(DoctorProfile d) {
        var specialties = links.findAllByDoctor_Id(d.getId()).stream()
                .map(link -> Specialty.from(link.getSpecialization())).toList();
        return new Profile(d.getId(), d.getUser().getFullName(), d.getQualification(), d.getExperienceYears(),
                d.getConsultationFee(), d.getBio(), d.getVerificationStatus(), specialties);
    }

    public Profile own(UUID user) { return view(doctors.findByUser_Id(user).orElseThrow()); }

    public Profile published(UUID id) {
        return view(doctors.findById(id).filter(d -> d.getVerificationStatus() == VerificationStatus.VERIFIED
                && d.getUser().getAccountStatus() == AccountStatus.ACTIVE && d.getUser().getRole() == Role.DOCTOR)
                .orElseThrow());
    }

    public List<Profile> search(String name, String specialization, LocalDate date, String zone, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException();
        }
        var now = Instant.now();
        var tz = ZoneId.of(zone);
        // Use local midnight boundaries, including days when the UTC offset changes.
        var start = date == null ? now : date.atStartOfDay(tz).toInstant();
        var end = date == null ? now : date.plusDays(1).atStartOfDay(tz).toInstant();
        return doctors.search(name.strip(), specialization.strip(), date != null, now, start, end,
                PageRequest.of(page, size)).stream().map(this::view).toList();
    }

    @Transactional
    public Profile update(UUID user, Change change) {
        var d = doctors.findByUser_Id(user).orElseThrow();
        if (change.qualification() != null) {
            if (change.qualification().isBlank()) throw new IllegalArgumentException();
            d.setQualification(change.qualification().strip());
        }
        if (change.experienceYears() != null) d.setExperienceYears(change.experienceYears());
        if (change.bio() != null) d.setBio(change.bio());
        if (change.consultationFee() != null) d.setConsultationFee(change.consultationFee());
        return view(d);
    }

    public List<Specialty> catalog() {
        return catalog.findAll(Sort.by("name")).stream().map(Specialty::from).toList();
    }

    @Transactional
    public void link(UUID user, UUID specialty) {
        var doctor = doctors.findByUser_Id(user).orElseThrow();
        if (!links.existsByDoctor_IdAndSpecialization_Id(doctor.getId(), specialty)) {
            links.save(new DoctorSpecialization(doctor, catalog.findById(specialty).orElseThrow()));
        }
    }

    @Transactional
    public void unlink(UUID user, UUID specialty) {
        var doctor = doctors.findByUser_Id(user).orElseThrow();
        links.delete(links.findByDoctor_IdAndSpecialization_Id(doctor.getId(), specialty).orElseThrow());
    }
}
