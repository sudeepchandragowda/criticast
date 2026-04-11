-- V18: Feed scoring — composite ranking for browse/feed pages

ALTER TABLE ideas ADD COLUMN feed_score    DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE ideas ADD COLUMN last_reviewed_at TIMESTAMP;
ALTER TABLE ideas ADD COLUMN shortlist_count  INT          NOT NULL DEFAULT 0;

-- Index for fast feed_score sort
CREATE INDEX idx_ideas_feed_score ON ideas (feed_score DESC);
