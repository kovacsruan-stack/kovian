ALTER TABLE users
    ADD COLUMN identity_issuer VARCHAR(500),
    ADD COLUMN external_subject VARCHAR(255);

ALTER TABLE users
    ADD CONSTRAINT chk_users_external_identity_pair
    CHECK (
        (identity_issuer IS NULL AND external_subject IS NULL)
        OR (identity_issuer IS NOT NULL AND external_subject IS NOT NULL)
    );

CREATE UNIQUE INDEX uq_users_external_identity
    ON users(identity_issuer, external_subject)
    WHERE identity_issuer IS NOT NULL AND external_subject IS NOT NULL;
