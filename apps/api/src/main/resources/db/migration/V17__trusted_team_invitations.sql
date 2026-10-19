CREATE TABLE tenant_team_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    email VARCHAR(320) NOT NULL,
    role VARCHAR(32) NOT NULL CHECK (role IN ('MANAGER', 'STAFF', 'VIEWER')),
    token_hash CHAR(64) NOT NULL UNIQUE CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED', 'EXPIRED')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_by_membership_id UUID NOT NULL,
    accepted_by_user_id UUID REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, created_by_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CHECK ((status = 'ACCEPTED' AND accepted_by_user_id IS NOT NULL)
        OR (status <> 'ACCEPTED' AND accepted_by_user_id IS NULL))
);

CREATE INDEX idx_team_invites_tenant_status_expiry
    ON tenant_team_invitations(tenant_id, status, expires_at);

CREATE UNIQUE INDEX uq_team_invites_pending_email
    ON tenant_team_invitations(tenant_id, lower(email))
    WHERE status = 'PENDING';
