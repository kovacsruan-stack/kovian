-- KOVIAN platform subscription billing is intentionally separate from tenant business finance.
CREATE TABLE kovian_platform_subscriptions (
    id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE RESTRICT,
    plan_key VARCHAR(40) NOT NULL,
    price_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (price_amount >= 0),
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    billing_interval VARCHAR(16) NOT NULL DEFAULT 'month' CHECK (billing_interval IN ('month', 'year')),
    current_period_start TIMESTAMPTZ,
    current_period_end TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    stripe_customer_id VARCHAR(255),
    stripe_subscription_id VARCHAR(255) UNIQUE,
    checkout_session_id VARCHAR(255),
    checkout_idempotency_key VARCHAR(200),
    last_stripe_event_created BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'TRIALING', 'ACTIVE', 'PAST_DUE', 'UNPAID', 'CANCELED', 'INCOMPLETE', 'INCOMPLETE_EXPIRED', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_kovian_platform_subscriptions_status
    ON kovian_platform_subscriptions(status);

-- Store only event identifiers and processing metadata, never raw webhook payloads or secrets.
CREATE TABLE kovian_stripe_webhook_events (
    stripe_event_id VARCHAR(255) PRIMARY KEY,
    event_type VARCHAR(160) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
