ALTER TABLE reviews ADD COLUMN updated_at TIMESTAMP;
UPDATE reviews SET updated_at = created_at;
ALTER TABLE reviews ALTER COLUMN updated_at SET NOT NULL;
