-- =============================================================
-- V1 - Initial schema for CritiCast
-- =============================================================

-- ---------------------------------------------------------------
-- users
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    name          VARCHAR(255) NOT NULL,
    role          VARCHAR(50)  NOT NULL CHECK (role IN ('VIEWER','CREATOR','PRODUCER','ADMIN')),
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------
-- ideas
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ideas (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    description   TEXT         NOT NULL,
    genre         VARCHAR(50)  NOT NULL CHECK (genre IN ('DRAMA','THRILLER','COMEDY','ACTION','ROMANCE','HORROR','SCI_FI','FANTASY','MYSTERY','CRIME','ADVENTURE','OTHER')),
    status        VARCHAR(50)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','SHORTLISTED')),
    creator_id    BIGINT       NOT NULL REFERENCES users(id),
    script_url    VARCHAR(500),
    total_reviews INT          NOT NULL DEFAULT 0,
    avg_rating    FLOAT8       NOT NULL DEFAULT 0.0,
    created_at    TIMESTAMP    NOT NULL,
    updated_at    TIMESTAMP    NOT NULL
);

-- ---------------------------------------------------------------
-- reviews
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reviews (
    id          BIGSERIAL PRIMARY KEY,
    idea_id     BIGINT       NOT NULL REFERENCES ideas(id),
    reviewer_id BIGINT       REFERENCES users(id),
    rating      INT          NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     VARCHAR(500) NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    CONSTRAINT uk_review_idea_reviewer UNIQUE (idea_id, reviewer_id)
);

-- ---------------------------------------------------------------
-- ai_insights
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_insights (
    id                        BIGSERIAL PRIMARY KEY,
    idea_id                   BIGINT    NOT NULL UNIQUE REFERENCES ideas(id),
    summary                   TEXT      NOT NULL,
    sentiment_json            TEXT      NOT NULL,
    key_themes_json           TEXT      NOT NULL,
    producer_recommendation   TEXT,
    reviews_count_at_generation INT     NOT NULL,
    generated_at              TIMESTAMP NOT NULL
);

-- ---------------------------------------------------------------
-- refresh_tokens
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    token      VARCHAR(36) NOT NULL UNIQUE,
    expires_at TIMESTAMP   NOT NULL,
    revoked    BOOLEAN     NOT NULL DEFAULT FALSE
);
