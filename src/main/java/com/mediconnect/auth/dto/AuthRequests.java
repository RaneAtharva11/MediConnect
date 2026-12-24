package com.mediconnect.auth.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class AuthRequests {
    private AuthRequests() {}

    public record Registration(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @Size(max = 20) String phone,
            @Size(max = 100) String licenseNumber,
            @Size(max = 150) String qualification,
            @PositiveOrZero Integer experienceYears,
            @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal consultationFee) {
        @Override public String toString() { return "Registration[redacted]"; }
    }

    public record Login(@NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "Login[redacted]"; }
    }
}
