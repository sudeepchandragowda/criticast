CREATE TABLE ai_usage (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    feature     VARCHAR(50)  NOT NULL,
    usage_date  DATE         NOT NULL DEFAULT CURRENT_DATE,
    count       INT          NOT NULL DEFAULT 0,
    CONSTRAINT uq_ai_usage UNIQUE (user_id, feature, usage_date)
);

CREATE INDEX idx_ai_usage_user_date ON ai_usage (user_id, usage_date);
