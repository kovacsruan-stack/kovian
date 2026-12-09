ALTER TABLE users
    ADD COLUMN credential_version BIGINT NOT NULL DEFAULT 0;

CREATE INDEX idx_users_credential_version
    ON users (id, credential_version);
