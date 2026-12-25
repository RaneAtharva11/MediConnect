CREATE TABLE medical_documents (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES patient_profiles(id),
    uploaded_by UUID NOT NULL REFERENCES users(id),
    appointment_id UUID REFERENCES appointments(id),
    document_name VARCHAR(255) NOT NULL,
    document_type VARCHAR(50) NOT NULL CHECK (document_type IN ('REPORT','XRAY','PRESCRIPTION','OTHER')),
    storage_key VARCHAR(500) NOT NULL UNIQUE,
    mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL CHECK (file_size >= 0),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_documents_patient_time ON medical_documents(patient_id, uploaded_at DESC);
CREATE INDEX idx_documents_appointment ON medical_documents(appointment_id);
