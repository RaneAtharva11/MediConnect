CREATE TABLE users (
                       id UUID PRIMARY KEY,

                       full_name VARCHAR(120) NOT NULL,

                       email VARCHAR(254) NOT NULL,

                       password_hash VARCHAR(255) NOT NULL,

                       phone VARCHAR(20),

                       role VARCHAR(20) NOT NULL,

                       account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT chk_users_role
                           CHECK (role IN ('PATIENT', 'DOCTOR')),

                       CONSTRAINT chk_users_account_status
                           CHECK (account_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);

CREATE UNIQUE INDEX uk_users_email_lower
    ON users (LOWER(email));