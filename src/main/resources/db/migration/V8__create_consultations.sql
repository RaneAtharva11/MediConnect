CREATE TABLE consultation_sessions (
    id UUID PRIMARY KEY,
    appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id),
    room_id VARCHAR(255) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('WAITING','ACTIVE','ENDED','FAILED')),
    patient_connected BOOLEAN NOT NULL DEFAULT FALSE,
    doctor_connected BOOLEAN NOT NULL DEFAULT FALSE,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((status IN ('ENDED','FAILED')) = (ended_at IS NOT NULL)),
    CHECK (status NOT IN ('ACTIVE','ENDED') OR
           (started_at IS NOT NULL AND patient_connected AND doctor_connected))
);

CREATE TABLE consultation_notes (
    id UUID PRIMARY KEY,
    appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id),
    diagnosis TEXT,
    symptoms TEXT,
    treatment_plan TEXT,
    follow_up_date DATE,
    finalized_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
