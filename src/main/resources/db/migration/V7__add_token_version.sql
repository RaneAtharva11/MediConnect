-- Logout increments this counter, invalidating earlier tokens across restarts.
ALTER TABLE users ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0;
