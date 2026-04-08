CREATE TABLE conversations (
    id          BIGSERIAL PRIMARY KEY,
    producer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    creator_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idea_id     BIGINT NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_conversation UNIQUE (producer_id, idea_id)
);

CREATE TABLE messages (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    sender_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body            TEXT NOT NULL,
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_conversations_producer ON conversations(producer_id);
CREATE INDEX idx_conversations_creator ON conversations(creator_id);
CREATE INDEX idx_messages_conversation ON messages(conversation_id, created_at);
