package com.mediconnect.doctor;

import com.mediconnect.doctor.entity.*;
import com.mediconnect.doctor.repository.*;
import com.mediconnect.doctor.service.DoctorAvailabilityService;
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
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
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
    @Autowired DoctorAvailabilityService availability;

    private final Instant start = Instant.now().plusSeconds(3600).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);

    @Test
    void rejectsInvalidAndPastTimes() {
        var user = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        assertThrows(IllegalArgumentException.class, () -> availability.create(user, start, start));
        assertThrows(IllegalArgumentException.class, () -> availability.create(user, start, start.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> availability.create(user, Instant.EPOCH, start));
    }

    @Test
    void rejectsOverlapsButAllowsAdjacentSlotsAndOtherDoctors() {
        var user = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        var other = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        availability.create(user, start, start.plusSeconds(1800));
        availability.create(user, start.plusSeconds(1800), start.plusSeconds(3600));
        availability.create(other, start, start.plusSeconds(1800));
        var error = assertThrows(DataIntegrityViolationException.class, () ->
                availability.create(user, start.plusSeconds(900), start.plusSeconds(2700)));
        assertTrue(error.getMostSpecificCause().getMessage().contains("no_doctor_slot_overlap"));
    }

    @Test
    void onlyFutureAvailableSlotsOfVerifiedActiveDoctorsAreListedInOrder() {
        var doctor = saveDoctor(UUID.randomUUID().toString());
        var user = doctor.getUser().getId();
        var later = availability.create(user, start.plusSeconds(60), start.plusSeconds(120));
        var first = availability.create(user, start, start.plusSeconds(60));
        assertTrue(availability.findBookable(doctor.getId()).isEmpty());
        jdbc.update("UPDATE doctor_profiles SET verification_status='VERIFIED' WHERE id=?", doctor.getId());
        jdbc.update("""
                INSERT INTO doctor_slots (id, doctor_id, start_at, end_at)
                VALUES (?, ?, now() - interval '2 hours', now() - interval '1 hour')
                """, UUID.randomUUID(), doctor.getId());
        em.clear();
        assertEquals(List.of(first.getId(), later.getId()), availability.findBookable(doctor.getId())
                .stream().map(DoctorSlot::getId).toList());
        availability.setBlocked(user, first.getId(), true);
        assertEquals(1, availability.findBookable(doctor.getId()).size());
        availability.setBlocked(user, first.getId(), false);
        assertEquals(2, availability.findBookable(doctor.getId()).size());
        jdbc.update("UPDATE users SET account_status='SUSPENDED' WHERE id=?", user);
        assertTrue(availability.findBookable(doctor.getId()).isEmpty());
    }

    @Test
    void otherDoctorsCannotBlockSlots() {
        var owner = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        var other = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        var slot = availability.create(owner, start, start.plusSeconds(60));
        assertThrows(NoSuchElementException.class, () -> availability.setBlocked(other, slot.getId(), true));
    }

    @Test
    void bookedSlotsCannotBeReopenedOrBlocked() {
        var user = saveDoctor(UUID.randomUUID().toString()).getUser().getId();
        var slot = availability.create(user, start, start.plusSeconds(60));
        jdbc.update("UPDATE doctor_slots SET status='BOOKED' WHERE id=?", slot.getId());
        em.clear();
        assertThrows(IllegalStateException.class, () -> availability.setBlocked(user, slot.getId(), false));
        assertThrows(IllegalStateException.class, () -> availability.setBlocked(user, slot.getId(), true));
    }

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
