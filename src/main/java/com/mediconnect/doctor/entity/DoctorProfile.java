package com.mediconnect.doctor.entity;

import com.mediconnect.user.entity.Role;
import com.mediconnect.user.entity.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {
    @Id
    @UuidGenerator
    private UUID id;

    // The unique foreign key allows only one profile per account.
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    private User user;

    @NotBlank
    @Column(name = "license_number", nullable = false, unique = true, length = 100)
    private String licenseNumber;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String qualification;

    @PositiveOrZero
    @Column(name = "experience_years", nullable = false)
    private int experienceYears;

    @Column(columnDefinition = "TEXT")
    private String bio;

    // NUMERIC(10,2) permits eight whole digits and two fractional digits.
    @PositiveOrZero
    @Digits(integer = 8, fraction = 2)
    @Column(name = "consultation_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal consultationFee;

    @Column(name = "profile_image_key", length = 500)
    private String profileImageKey;

    // Only the trusted verification process may write this column.
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20,
            insertable = false, updatable = false)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DoctorProfile() {
        // JPA uses this constructor when loading an existing row.
    }

    public DoctorProfile(User user, String licenseNumber, String qualification,
                         int experienceYears, BigDecimal consultationFee) {
        if (user == null || user.getRole() != Role.DOCTOR) {
            throw new IllegalArgumentException("A doctor profile requires a DOCTOR account");
        }
        this.user = user;
        this.licenseNumber = licenseNumber;
        this.qualification = qualification;
        this.experienceYears = experienceYears;
        this.consultationFee = consultationFee;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
    }

    public String getProfileImageKey() {
        return profileImageKey;
    }

    public void setProfileImageKey(String profileImageKey) {
        this.profileImageKey = profileImageKey;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
