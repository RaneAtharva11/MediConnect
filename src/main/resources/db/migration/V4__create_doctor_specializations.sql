CREATE TABLE doctor_specializations (
    id UUID PRIMARY KEY,
    doctor_id UUID NOT NULL REFERENCES doctor_profiles(id),
    specialization_id UUID NOT NULL REFERENCES specializations(id),
    CONSTRAINT uk_doctor_specialization UNIQUE (doctor_id, specialization_id)
);

-- The unique index already supports lookups starting with doctor_id.
CREATE INDEX idx_doctor_specializations_specialization
    ON doctor_specializations (specialization_id);
