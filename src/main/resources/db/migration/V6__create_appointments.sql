CREATE TABLE appointments (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES patient_profiles(id),
    slot_id UUID NOT NULL UNIQUE REFERENCES doctor_slots(id),
    reason TEXT,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED','CANCELLED','COMPLETED','NO_SHOW')),
    booked_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMPTZ,
    cancellation_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
);

CREATE INDEX idx_appointments_patient ON appointments(patient_id);
