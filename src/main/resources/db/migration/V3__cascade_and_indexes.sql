-- V3: Add ON DELETE CASCADE to reviews.idea_id and performance indexes

-- Re-create the reviews FK with CASCADE so deleting an idea removes its reviews
ALTER TABLE reviews DROP CONSTRAINT IF EXISTS reviews_idea_id_fkey;
ALTER TABLE reviews
    ADD CONSTRAINT reviews_idea_id_fkey
        FOREIGN KEY (idea_id) REFERENCES ideas (id) ON DELETE CASCADE;

-- Also cascade ai_insights when an idea is deleted
ALTER TABLE ai_insights DROP CONSTRAINT IF EXISTS ai_insights_idea_id_fkey;
ALTER TABLE ai_insights
    ADD CONSTRAINT ai_insights_idea_id_fkey
        FOREIGN KEY (idea_id) REFERENCES ideas (id) ON DELETE CASCADE;

-- Performance indexes on frequently queried foreign keys
CREATE INDEX IF NOT EXISTS idx_ideas_creator_id     ON ideas (creator_id);
CREATE INDEX IF NOT EXISTS idx_reviews_reviewer_id  ON reviews (reviewer_id);
CREATE INDEX IF NOT EXISTS idx_reviews_idea_id      ON reviews (idea_id);
