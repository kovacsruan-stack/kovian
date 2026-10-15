CREATE TABLE tenant_audit_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    actor_membership_id UUID,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    resource_id UUID,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, actor_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CHECK (jsonb_typeof(metadata) = 'object')
);

CREATE INDEX idx_tenant_audit_events_tenant_time
    ON tenant_audit_events(tenant_id, occurred_at DESC, id);

CREATE INDEX idx_tenant_audit_events_resource
    ON tenant_audit_events(tenant_id, resource_type, resource_id, occurred_at DESC);

COMMENT ON TABLE tenant_audit_events IS
    'Append-only tenant-scoped audit trail for sensitive business operations. Do not store access tokens, secrets, or unnecessary personal data.';
