-- V5: Drop the Hibernate-generated enum check constraint on ideas.status
--     and recreate it with SHORTLISTED instead of LOCKED

ALTER TABLE ideas DROP CONSTRAINT IF EXISTS ideas_status_check;

ALTER TABLE ideas
    ADD CONSTRAINT ideas_status_check
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'SHORTLISTED'));
