CREATE TABLE story_sessions (
    id         BIGSERIAL    PRIMARY KEY,
    idea_id    BIGINT       NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    role       VARCHAR(10)  NOT NULL,
    content    TEXT         NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_story_sessions_idea_id ON story_sessions(idea_id);
