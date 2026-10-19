-- Small raster logos are stored with the tenant branding row so deployment remains stateless.
ALTER TABLE tenant_branding
    ADD COLUMN logo_mime_type VARCHAR(32),
    ADD COLUMN logo_data BYTEA,
    ADD COLUMN logo_sha256 CHAR(64),
    ADD COLUMN logo_updated_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_tenant_branding_logo_payload CHECK (
        (logo_data IS NULL AND logo_mime_type IS NULL AND logo_sha256 IS NULL AND logo_updated_at IS NULL)
        OR
        (logo_data IS NOT NULL
         AND logo_mime_type IS NOT NULL
         AND logo_mime_type IN ('image/png', 'image/jpeg')
         AND logo_sha256 ~ '^[0-9a-f]{64}$'
         AND logo_updated_at IS NOT NULL
         AND octet_length(logo_data) BETWEEN 1 AND 524288)
    );
