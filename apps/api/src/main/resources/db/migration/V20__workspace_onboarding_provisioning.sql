-- Secure self-service workspace provisioning and tenant-scoped business profile.
CREATE TABLE tenant_business_profiles (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE RESTRICT,
    business_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL'
        CHECK (business_type IN ('GENERAL','FITNESS','BEAUTY','HEALTH','EDUCATION','CONSULTING','OTHER')),
    phone VARCHAR(40),
    website VARCHAR(500),
    timezone VARCHAR(80) NOT NULL DEFAULT 'America/Sao_Paulo',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (website IS NULL OR website ~ '^https?://[^[:space:]]+$')
);

CREATE TABLE workspace_provisioning_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    identity_issuer VARCHAR(500) NOT NULL,
    external_subject VARCHAR(255) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (identity_issuer, external_subject, idempotency_key),
    UNIQUE (tenant_id)
);

CREATE INDEX ix_workspace_provisioning_identity
    ON workspace_provisioning_requests(identity_issuer, external_subject, created_at DESC);
