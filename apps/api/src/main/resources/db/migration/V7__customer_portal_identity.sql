-- Customer self-service identity links are separate from operator memberships.
-- Invitation tokens are one-time, expiring and stored only as SHA-256 digests.
CREATE TABLE customer_portal_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    token_digest BYTEA NOT NULL UNIQUE CHECK (octet_length(token_digest) = 32),
    email_snapshot VARCHAR(320) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT,
    CHECK (consumed_at IS NULL OR revoked_at IS NULL)
);
CREATE INDEX idx_customer_portal_invites_customer
    ON customer_portal_invitations(tenant_id, customer_id, created_at DESC);

CREATE TABLE customer_portal_identities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    identity_issuer VARCHAR(500) NOT NULL,
    external_subject VARCHAR(255) NOT NULL,
    linked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at TIMESTAMPTZ,
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);
CREATE UNIQUE INDEX uq_customer_portal_identity_per_customer
    ON customer_portal_identities(tenant_id, customer_id) WHERE revoked_at IS NULL;
CREATE UNIQUE INDEX uq_customer_portal_identity_per_subject
    ON customer_portal_identities(tenant_id, identity_issuer, external_subject) WHERE revoked_at IS NULL;

COMMENT ON TABLE customer_portal_invitations IS
    'One-time customer portal invitations. Only SHA-256 token digests are persisted; delivery is an operator responsibility until a verified email channel is configured.';
COMMENT ON TABLE customer_portal_identities IS
    'OIDC issuer/subject links for customer self-service, isolated from staff tenant memberships.';


-- Lifecycle events retain actor identity without storing invitation tokens or portal content.
CREATE TABLE customer_portal_identity_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    event_type VARCHAR(16) NOT NULL CHECK (event_type IN ('INVITED', 'LINKED', 'REVOKED')),
    actor_issuer VARCHAR(500) NOT NULL,
    actor_subject VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);
CREATE INDEX idx_customer_portal_identity_events_history
    ON customer_portal_identity_events(tenant_id, customer_id, occurred_at DESC);
