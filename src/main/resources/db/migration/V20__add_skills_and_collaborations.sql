-- Add skills array to users (stored as comma-separated text, validated by AI)
ALTER TABLE users ADD COLUMN skills TEXT;

-- Collaborations table: users expressing interest in working on an idea
CREATE TABLE collaborations (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idea_id     BIGINT NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    role        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- A user can only express interest with the same role once per idea
CREATE UNIQUE INDEX uq_collaboration_user_idea_role ON collaborations(user_id, idea_id, role);

-- Fast lookup: all collaborations for an idea (creator's private view)
CREATE INDEX idx_collaboration_idea ON collaborations(idea_id);

-- Fast lookup: all ideas a user has shown interest in
CREATE INDEX idx_collaboration_user ON collaborations(user_id);
