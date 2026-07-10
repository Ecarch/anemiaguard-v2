-- Optimistic locking column for clinical.visits
-- Prevents race condition when two concurrent requests try to complete the same visit.
ALTER TABLE clinical.visits
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
