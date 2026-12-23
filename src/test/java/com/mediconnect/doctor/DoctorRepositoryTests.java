package com.mediconnect.doctor;

import com.mediconnect.doctor.entity.*;
import com.mediconnect.doctor.repository.*;
import com.mediconnect.user.entity.Role;
import com.mediconnect.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional // Roll back each test, including its synthetic account.
class DoctorRepositoryTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired DoctorProfileRepository doctors;
    @Autowired SpecializationRepository specialties;
    @Autowired DoctorSpecializationRepository links;

    private Specialization saveSpecialty() {
        return specialties.save(new Specialization("Test specialty " + UUID.randomUUID(), null));
    }

    @Test
    void doctorsCanShareSpecialtiesAndHaveMoreThanOne() {
        var first = saveDoctor(UUID.randomUUID().toString());
        var second = saveDoctor(UUID.randomUUID().toString());
        var shared = saveSpecialty();
        var other = saveSpecialty();
        links.save(new DoctorSpecialization(first, shared));
        links.save(new DoctorSpecialization(first, other));
        links.saveAndFlush(new DoctorSpecialization(second, shared));
        em.clear();

        assertEquals(2, links.findAllByDoctor_Id(first.getId()).size());
        assertEquals(2, links.findAllBySpecialization_Id(shared.getId()).size());
        assertTrue(links.existsByDoctor_IdAndSpecialization_Id(first.getId(), other.getId()));
        assertFalse(links.existsByDoctor_IdAndSpecialization_Id(second.getId(), other.getId()));
    }

    @Test
    void rejectsDuplicatePairEvenWithDifferentLinkIds() {
        var doctor = saveDoctor(UUID.randomUUID().toString());
        var specialty = saveSpecialty();
        links.saveAndFlush(new DoctorSpecialization(doctor, specialty));
        assertThrows(DataIntegrityViolationException.class, () ->
                links.saveAndFlush(new DoctorSpecialization(doctor, specialty)));
    }

    @Test
    void removingLinkPreservesBothParents() {
        var doctor = saveDoctor(UUID.randomUUID().toString());
        var specialty = saveSpecialty();
        var link = links.saveAndFlush(new DoctorSpecialization(doctor, specialty));
        links.delete(link);
        links.flush();
        em.clear();

        assertFalse(links.existsById(link.getId()));
        assertTrue(doctors.existsById(doctor.getId()));
        assertTrue(specialties.existsById(specialty.getId()));
    }

    private User account(Role role) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, full_name, email, password_hash, role)
                VALUES (?, 'Test User', ?, 'disabled', ?)
                """, id, id + "@example.invalid", role.name());
        return em.find(User.class, id);
    }

    private DoctorProfile saveDoctor(String license) {
        return doctors.saveAndFlush(new DoctorProfile(account(Role.DOCTOR), license,
                "MBBS", 3, new BigDecimal("450.50")));
    }

    @Test
    void reloadsProfileAndSpecializationFromPostgres() {
        String license = UUID.randomUUID().toString();
        UUID userId = saveDoctor(license).getUser().getId();
        String name = "Test specialty " + UUID.randomUUID();
        var specialty = specialties.saveAndFlush(new Specialization(name, null));
        em.clear(); // Force SELECT queries instead of reusing managed objects.

        var profile = doctors.findByUser_Id(userId).orElseThrow();
        assertEquals(VerificationStatus.PENDING, profile.getVerificationStatus());
        assertEquals(new BigDecimal("450.50"), profile.getConsultationFee());
        assertTrue(doctors.existsByLicenseNumber(license));
        assertEquals(specialty.getId(), specialties.findByName(name).orElseThrow().getId());
    }

    @Test
    void rejectsPatientAccount() {
        User patient = account(Role.PATIENT);
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorProfile(patient, "TEST", "MBBS", 0, BigDecimal.ZERO));
    }

    @Test
    void rejectsDuplicateLicense() {
        String license = UUID.randomUUID().toString();
        saveDoctor(license);
        assertThrows(DataIntegrityViolationException.class, () -> saveDoctor(license));
    }

    @Test
    void databaseRejectsNegativeFee() {
        UUID id = saveDoctor(UUID.randomUUID().toString()).getId();
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("UPDATE doctor_profiles SET consultation_fee = -1 WHERE id = ?", id));
    }
}
