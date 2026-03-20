-- V4: Rename LOCKED → SHORTLISTED, add script_url to ideas

-- Migrate any existing LOCKED ideas to SHORTLISTED
UPDATE ideas SET status = 'SHORTLISTED' WHERE status = 'LOCKED';

-- Add optional script_url column
ALTER TABLE ideas ADD COLUMN IF NOT EXISTS script_url VARCHAR(500);
