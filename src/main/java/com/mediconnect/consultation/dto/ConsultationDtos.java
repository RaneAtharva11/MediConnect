package com.mediconnect.consultation.dto;

import com.mediconnect.consultation.entity.ConsultationSession.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class ConsultationDtos {
    private ConsultationDtos() {}

    public record Session(Status status, Instant startedAt, Instant endedAt) {}
    public record Join(String roomId, String roomToken, Instant expiresAt) {}
    public record Connection(@NotBlank @Size(max = 4096) String roomToken) {}
    public record WriteNote(@NotBlank @Size(max = 10000) String diagnosis,
                            @Size(max = 10000) String symptoms,
                            @Size(max = 10000) String treatmentPlan,
                            LocalDate followUpDate, boolean finalizeAndShare) {}
    public record Note(String diagnosis, String symptoms, String treatmentPlan,
                       LocalDate followUpDate, Instant finalizedAt) {}
}
