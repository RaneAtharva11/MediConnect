package com.mediconnect.prescription.dto;

import com.mediconnect.prescription.entity.*;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.*;

public final class PrescriptionDtos {
    private PrescriptionDtos() {}

    public record Draft(@Size(max = 4000) String instructions) {}

    public record ItemInput(@Size(max = 200) String medicineName, @Size(max = 100) String dosage,
                            @Size(max = 100) String frequency, @Size(max = 100) String duration,
                            @Size(max = 4000) String instructions) {}

    public record Item(UUID id, String medicineName, String dosage, String frequency,
                       String duration, String instructions) {
        static Item from(PrescriptionItem item) {
            return new Item(item.getId(), item.getMedicineName(), item.getDosage(), item.getFrequency(),
                    item.getDuration(), item.getInstructions());
        }
    }

    public record View(UUID id, UUID appointmentId, Prescription.Status status, String instructions,
                       Instant issuedAt, List<Item> items) {
        public static View from(Prescription p) {
            return new View(p.getId(), p.getAppointment().getId(), p.getStatus(), p.getInstructions(),
                    p.getIssuedAt(), p.getItems().stream().map(Item::from).toList());
        }
    }
}
