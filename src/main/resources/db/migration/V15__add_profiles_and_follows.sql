ALTER TABLE users ADD COLUMN bio            VARCHAR(300);
ALTER TABLE users ADD COLUMN website_url    VARCHAR(200);
ALTER TABLE users ADD COLUMN youtube_url    VARCHAR(200);
ALTER TABLE users ADD COLUMN instagram_url  VARCHAR(200);
ALTER TABLE users ADD COLUMN facebook_url   VARCHAR(200);
ALTER TABLE users ADD COLUMN x_url          VARCHAR(200);

CREATE TABLE follows (
    id          BIGSERIAL PRIMARY KEY,
    follower_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    creator_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_follow UNIQUE (follower_id, creator_id)
);

CREATE INDEX idx_follows_creator  ON follows(creator_id);
CREATE INDEX idx_follows_follower ON follows(follower_id);
