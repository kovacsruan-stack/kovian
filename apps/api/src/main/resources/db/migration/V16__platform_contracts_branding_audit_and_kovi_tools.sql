-- Business memberships are contracts; payment events and balances remain owned by kovian-finance.
CREATE TABLE membership_contracts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    customer_id UUID NOT NULL,
    plan_name VARCHAR(180) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('PENDING', 'ACTIVE', 'FROZEN', 'EXPIRED', 'CANCELLED')),
    billing_interval VARCHAR(24) NOT NULL DEFAULT 'MONTHLY'
        CHECK (billing_interval IN ('ONE_TIME', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'YEARLY')),
    agreed_price NUMERIC(12,2) NOT NULL CHECK (agreed_price >= 0),
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    starts_on DATE NOT NULL,
    ends_on DATE,
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_on IS NULL OR ends_on >= starts_on),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customers(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_membership_contracts_tenant_status
    ON membership_contracts(tenant_id, status, starts_on DESC);
CREATE INDEX idx_membership_contracts_tenant_customer
    ON membership_contracts(tenant_id, customer_id, starts_on DESC);

-- A group class is a schedulable event in the same Agenda domain, not a second calendar.
CREATE TABLE scheduled_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    service_id UUID NOT NULL,
    staff_membership_id UUID,
    title VARCHAR(180) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity BETWEEN 1 AND 10000),
    status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    idempotency_key VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, service_id)
        REFERENCES services(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, staff_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_scheduled_sessions_tenant_start
    ON scheduled_sessions(tenant_id, starts_at, status);

CREATE TABLE session_enrollments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    session_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'BOOKED'
        CHECK (status IN ('BOOKED', 'WAITLISTED', 'CANCELLED', 'ATTENDED', 'NO_SHOW')),
    checked_in_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, session_id)
        REFERENCES scheduled_sessions(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);

CREATE UNIQUE INDEX uq_session_enrollments_active_customer
    ON session_enrollments(tenant_id, session_id, customer_id)
    WHERE status <> 'CANCELLED';

CREATE INDEX idx_session_enrollments_tenant_session_status
    ON session_enrollments(tenant_id, session_id, status);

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

-- Defense in depth: enforce KOVI approval and idempotency invariants in PostgreSQL.
-- A mutation must be approved by a different membership than the requester.
ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_independent_approval
    CHECK (approved_by_membership_id IS NULL OR approved_by_membership_id <> requested_by_membership_id);

-- Keep malformed/blank keys and non-SHA-256 request fingerprints out of the ledger.
ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_idempotency_key_nonblank
    CHECK (idempotency_key ~ '[^[:space:]]');

ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_request_hash_sha256
    CHECK (request_hash ~ '^[0-9a-f]{64}$');
