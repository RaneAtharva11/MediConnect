-- Only seed missing catalog entries. Doctors choose from the shared catalog.
INSERT INTO specializations(id, name)
SELECT gen_random_uuid(), label
FROM (VALUES ('General Medicine'), ('Cardiology'), ('Dermatology'), ('Neurology'), ('Pediatrics')) AS catalog(label)
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE lower(name) = lower(label));

ALTER TABLE users ADD COLUMN reset_digest VARCHAR(64) UNIQUE;
ALTER TABLE users ADD COLUMN reset_expires_at TIMESTAMPTZ;
