-- V1: Full initial schema (users, ideas, reviews, ai_insights)
-- On existing databases this is treated as the baseline and skipped.
-- On fresh databases this runs first and creates everything.

CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    name          VARCHAR(255) NOT NULL,
    role          VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255),
    created_at    TIMESTAMP    NOT NULL
);

CREATE TABLE IF NOT EXISTS ideas (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    description   TEXT         NOT NULL,
    genre         VARCHAR(50)  NOT NULL,
    status        VARCHAR(50)  NOT NULL DEFAULT 'DRAFT',
    creator_id    BIGINT       NOT NULL REFERENCES users (id),
    created_at    TIMESTAMP    NOT NULL,
    updated_at    TIMESTAMP    NOT NULL,
    total_reviews INT          NOT NULL DEFAULT 0,
    avg_rating    FLOAT8       NOT NULL DEFAULT 0.0
);

CREATE TABLE IF NOT EXISTS reviews (
    id          BIGSERIAL PRIMARY KEY,
    idea_id     BIGINT       NOT NULL REFERENCES ideas (id),
    reviewer_id BIGINT       REFERENCES users (id),
    rating      INT          NOT NULL,
    comment     VARCHAR(500) NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    CONSTRAINT uk_review_idea_reviewer UNIQUE (idea_id, reviewer_id)
);

CREATE TABLE IF NOT EXISTS ai_insights (
    id                           BIGSERIAL PRIMARY KEY,
    idea_id                      BIGINT    NOT NULL UNIQUE REFERENCES ideas (id),
    summary                      TEXT      NOT NULL,
    sentiment_json               TEXT      NOT NULL,
    key_themes_json              TEXT      NOT NULL,
    producer_recommendation      TEXT,
    reviews_count_at_generation  INT       NOT NULL,
    generated_at                 TIMESTAMP NOT NULL
);
