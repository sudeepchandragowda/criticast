-- V6: Email verification support

ALTER TABLE users ADD COLUMN email_verified             BOOLEAN     NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN verification_token         VARCHAR(36) UNIQUE;
ALTER TABLE users ADD COLUMN verification_token_expires_at TIMESTAMP;
