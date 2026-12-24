-- GiST needs btree_gist to compare doctor UUIDs alongside time ranges.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE doctor_slots (
    id UUID PRIMARY KEY,
    doctor_id UUID NOT NULL REFERENCES doctor_profiles(id),
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
        CHECK (status IN ('AVAILABLE', 'BOOKED', 'BLOCKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_at > start_at),
    UNIQUE (doctor_id, start_at),
    -- [start, end) excludes the end so adjacent slots can share a boundary.
    CONSTRAINT no_doctor_slot_overlap EXCLUDE USING gist (
        doctor_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    )
);
