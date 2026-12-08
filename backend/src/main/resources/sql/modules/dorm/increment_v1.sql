-- Owner: dorm
-- Increment for databases initialised with the M0 baseline (schema.sql already contains this).
ALTER TABLE dorm_stay_record
    ADD COLUMN stay_type VARCHAR(32) NOT NULL DEFAULT 'CHECK_IN',
    ADD COLUMN change_reason VARCHAR(500) NULL;
