-- Authentication: users now log in with a password, stored only as a BCrypt hash.
--
-- Users created before this migration have no password. They get a placeholder that
-- can never match a BCrypt hash, so they simply can't log in. New users register normally.

ALTER TABLE users ADD COLUMN password_hash VARCHAR(255);

UPDATE users SET password_hash = '!no-password' WHERE password_hash IS NULL;

ALTER TABLE users ALTER COLUMN password_hash SET NOT NULL;
