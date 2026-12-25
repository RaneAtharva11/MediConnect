CREATE TABLE prescriptions (
    id UUID PRIMARY KEY,
    appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'ISSUED', 'VOID')),
    instructions TEXT,
    issued_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (status <> 'ISSUED' OR issued_at IS NOT NULL),
    CHECK (status <> 'DRAFT' OR issued_at IS NULL)
);

CREATE TABLE prescription_items (
    id UUID PRIMARY KEY,
    prescription_id UUID NOT NULL REFERENCES prescriptions(id),
    medicine_name VARCHAR(200) NOT NULL CHECK (btrim(medicine_name) <> ''),
    dosage VARCHAR(100) NOT NULL CHECK (btrim(dosage) <> ''),
    frequency VARCHAR(100) NOT NULL CHECK (btrim(frequency) <> ''),
    duration VARCHAR(100) NOT NULL CHECK (btrim(duration) <> ''),
    instructions TEXT
);

CREATE INDEX idx_prescription_items_parent ON prescription_items(prescription_id);
