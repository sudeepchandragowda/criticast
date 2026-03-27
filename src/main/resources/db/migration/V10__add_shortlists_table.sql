-- Revert any ideas that were shortlisted back to published
UPDATE ideas SET status = 'PUBLISHED' WHERE status = 'SHORTLISTED';

-- Remove SHORTLISTED from the status constraint
ALTER TABLE ideas DROP CONSTRAINT IF EXISTS ideas_status_check;
ALTER TABLE ideas ADD CONSTRAINT ideas_status_check CHECK (status IN ('DRAFT', 'PUBLISHED'));

-- Private shortlists: one row per producer per idea
CREATE TABLE shortlists (
    id          BIGSERIAL PRIMARY KEY,
    producer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idea_id     BIGINT NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (producer_id, idea_id)
);

CREATE INDEX idx_shortlists_producer ON shortlists(producer_id);
