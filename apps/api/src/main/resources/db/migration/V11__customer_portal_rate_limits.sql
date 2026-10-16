-- Durable, atomic fixed-window rate limits for customer portal invite and link endpoints.
-- Store only a digest of each caller key, not raw OIDC subjects or customer identifiers.
CREATE TABLE customer_portal_rate_limits (
    action VARCHAR(48) NOT NULL,
    bucket_key BYTEA NOT NULL,
    window_started_at TIMESTAMPTZ NOT NULL,
    request_count INTEGER NOT NULL DEFAULT 0 CHECK (request_count >= 0),
    PRIMARY KEY (action, bucket_key)
);

COMMENT ON TABLE customer_portal_rate_limits IS
    'Atomic fixed-window throttling for customer portal invitation creation and OIDC link attempts; bucket keys are SHA-256 digests.';

CREATE INDEX idx_customer_portal_rate_limits_window
    ON customer_portal_rate_limits(window_started_at);

COMMENT ON INDEX idx_customer_portal_rate_limits_window IS
    'Supports bounded cleanup of expired customer portal rate-limit buckets.';
