-- Customer Portal authentication, single-use credential activation, and delivery audit.
-- Plaintext passwords and invitation tokens are NEVER stored; only BCrypt hashes and SHA-256 token digests are persisted.

ALTER TABLE customer_portal_invitations
    ADD COLUMN IF NOT EXISTS delivery_status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (delivery_status IN ('PENDING', 'SENT', 'FAILED', 'ACTIVATED')),
    ADD COLUMN IF NOT EXISTS delivery_error TEXT,
    ADD COLUMN IF NOT EXISTS delivery_attempted_at TIMESTAMPTZ;

UPDATE customer_portal_invitations
   SET delivery_status = 'ACTIVATED'
 WHERE consumed_at IS NOT NULL;

CREATE TABLE IF NOT EXISTS customer_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(320) NOT NULL,
    full_name VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL
        CHECK (password_hash ~ '^\$2[aby]\$\d{2}\$.{53}$'),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_customer_accounts_lower_email
    ON customer_accounts(lower(email));

CREATE INDEX IF NOT EXISTS idx_customer_accounts_status
    ON customer_accounts(status, created_at DESC);

COMMENT ON TABLE customer_accounts IS
    'Individual self-service customer portal accounts. Enables customers to access their bookings across linked tenants with a single secure credential.';

CREATE TABLE IF NOT EXISTS customer_portal_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_account_id UUID NOT NULL REFERENCES customer_accounts(id) ON DELETE CASCADE,
    token_digest BYTEA NOT NULL UNIQUE CHECK (octet_length(token_digest) = 32),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    client_ip_hash CHAR(64),
    user_agent VARCHAR(255),
    CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS idx_customer_portal_sessions_account_active
    ON customer_portal_sessions(customer_account_id, expires_at DESC)
    WHERE revoked_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_customer_portal_sessions_expiry
    ON customer_portal_sessions(expires_at)
    WHERE revoked_at IS NULL;

COMMENT ON TABLE customer_portal_sessions IS
    'Server-side sessions for authenticated customer portal users. Only SHA-256 digests of opaque session tokens are persisted.';

CREATE TABLE IF NOT EXISTS customer_password_resets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_account_id UUID NOT NULL REFERENCES customer_accounts(id) ON DELETE CASCADE,
    token_digest BYTEA NOT NULL UNIQUE CHECK (octet_length(token_digest) = 32),
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS idx_customer_password_resets_token
    ON customer_password_resets(token_digest, expires_at DESC)
    WHERE consumed_at IS NULL;

COMMENT ON TABLE customer_password_resets IS
    'Expiring, single-use password recovery tokens for customer portal accounts. Stored only as SHA-256 digests.';
