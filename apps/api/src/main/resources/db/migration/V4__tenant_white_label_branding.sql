CREATE TABLE tenant_branding (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE RESTRICT,
    business_name VARCHAR(180) NOT NULL,
    short_name VARCHAR(3) NOT NULL
        CHECK (short_name ~ '^[A-Z0-9]{1,3}$'),
    accent_color VARCHAR(7) NOT NULL
        CHECK (accent_color ~ '^#[0-9A-Fa-f]{6}$'),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE tenant_branding IS
    'Tenant-scoped white-label branding. Custom domains and module entitlements require separate verification/authorization flows.';
