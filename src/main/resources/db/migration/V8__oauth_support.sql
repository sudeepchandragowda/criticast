ALTER TABLE users ADD COLUMN auth_provider VARCHAR(20) NOT NULL DEFAULT 'EMAIL';
ALTER TABLE users ADD COLUMN provider_id VARCHAR(255);
CREATE UNIQUE INDEX users_provider_unique ON users(auth_provider, provider_id) WHERE provider_id IS NOT NULL;
