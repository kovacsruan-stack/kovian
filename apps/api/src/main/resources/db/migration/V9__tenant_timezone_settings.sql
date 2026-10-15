CREATE TABLE tenant_timezone_settings (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    timezone_id VARCHAR(80) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (length(timezone_id) BETWEEN 1 AND 80)
);
CREATE INDEX idx_tenant_timezone_settings_timezone ON tenant_timezone_settings(timezone_id);
COMMENT ON TABLE tenant_timezone_settings IS
    'IANA timezone used for local business hours, calendar exceptions and availability slots per tenant.';
