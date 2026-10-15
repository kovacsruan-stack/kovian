CREATE TABLE kovi_tool_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    requested_by_membership_id UUID NOT NULL,
    approved_by_membership_id UUID,
    tool_key VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    arguments JSONB NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING_APPROVAL',
    result JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    approved_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    CONSTRAINT fk_kovi_tool_runs_requester FOREIGN KEY (tenant_id, requested_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CONSTRAINT fk_kovi_tool_runs_approver FOREIGN KEY (tenant_id, approved_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CONSTRAINT uq_kovi_tool_runs_idempotency UNIQUE (tenant_id, idempotency_key),
    CONSTRAINT ck_kovi_tool_runs_status CHECK (status IN ('PENDING_APPROVAL', 'SUCCEEDED', 'REJECTED', 'FAILED')),
    CONSTRAINT ck_kovi_tool_runs_arguments CHECK (jsonb_typeof(arguments) = 'object'),
    CONSTRAINT ck_kovi_tool_runs_result CHECK (result IS NULL OR jsonb_typeof(result) = 'object'),
    CONSTRAINT ck_kovi_tool_runs_approval CHECK (
      (status = 'PENDING_APPROVAL' AND approved_by_membership_id IS NULL AND approved_at IS NULL AND completed_at IS NULL)
      OR (status IN ('SUCCEEDED', 'FAILED', 'REJECTED') AND approved_by_membership_id IS NOT NULL AND approved_at IS NOT NULL AND completed_at IS NOT NULL)
    )
);
CREATE INDEX idx_kovi_tool_runs_tenant_status_created ON kovi_tool_runs(tenant_id, status, created_at DESC);
CREATE INDEX idx_kovi_tool_runs_tenant_requester_created ON kovi_tool_runs(tenant_id, requested_by_membership_id, created_at DESC);
COMMENT ON TABLE kovi_tool_runs IS 'Tenant-scoped KOVI tool execution ledger with idempotency and explicit human approval; agents never access domain databases directly.';
