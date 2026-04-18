-- Rename VIEWER → CRITIC and PRODUCER → SCOUT across the entire platform

ALTER TABLE users
    DROP CONSTRAINT IF EXISTS users_role_check;

UPDATE users SET role = 'CRITIC' WHERE role = 'VIEWER';
UPDATE users SET role = 'SCOUT'  WHERE role = 'PRODUCER';

ALTER TABLE users
    ADD CONSTRAINT users_role_check
    CHECK (role IN ('CREATOR', 'CRITIC', 'SCOUT', 'ADMIN'));
