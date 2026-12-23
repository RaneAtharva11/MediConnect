CREATE TABLE patient_profiles (
                                  id UUID PRIMARY KEY,

                                  user_id UUID NOT NULL UNIQUE,

                                  date_of_birth DATE,

                                  gender VARCHAR(30),

                                  blood_group VARCHAR(5),

                                  address TEXT,

                                  emergency_contact_name VARCHAR(120),

                                  emergency_contact_phone VARCHAR(20),

                                  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  CONSTRAINT fk_patient_profiles_user
                                      FOREIGN KEY (user_id)
                                          REFERENCES users(id)
);

CREATE TABLE patient_allergies (
                                   id UUID PRIMARY KEY,

                                   patient_id UUID NOT NULL,

                                   allergen VARCHAR(150) NOT NULL,

                                   reaction TEXT,

                                   severity VARCHAR(20),

                                   created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                   updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                   CONSTRAINT fk_patient_allergies_patient
                                       FOREIGN KEY (patient_id)
                                           REFERENCES patient_profiles(id),

                                   CONSTRAINT chk_patient_allergy_severity
                                       CHECK (
                                           severity IS NULL OR
                                           severity IN ('MILD', 'MODERATE', 'SEVERE', 'UNKNOWN')
                                           )
);

CREATE INDEX idx_patient_allergies_patient_id
    ON patient_allergies(patient_id);