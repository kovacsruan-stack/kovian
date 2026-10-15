CREATE TABLE saas_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(60) NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    display_name VARCHAR(120) NOT NULL,
    description VARCHAR(1000) NOT NULL DEFAULT '',
    price_amount NUMERIC(19,4) NOT NULL CHECK (price_amount >= 0),
    currency CHAR(3) NOT NULL,
    billing_interval VARCHAR(20) NOT NULL CHECK (billing_interval IN ('MONTHLY', 'YEARLY', 'ONE_TIME')),
    entitlements JSONB NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(entitlements) = 'object'),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (code, version)
);
CREATE INDEX idx_saas_plans_active_code ON saas_plans(active, code, version DESC);

INSERT INTO saas_plans (code, version, display_name, description, price_amount, currency, billing_interval, entitlements)
VALUES ('FREE', 1, 'Gratuito', 'Plano base sem cobrança automática. Recursos sujeitos à política publicada.', 0, 'BRL', 'MONTHLY', '{"core":true}'::jsonb);

CREATE TABLE saas_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    plan_id UUID NOT NULL REFERENCES saas_plans(id) ON DELETE RESTRICT,
    status VARCHAR(24) NOT NULL CHECK (status IN ('TRIALING', 'ACTIVE', 'PAST_DUE', 'SUSPENDED', 'CANCELLED')),
    idempotency_key VARCHAR(120),
    request_hash CHAR(64),
    billing_provider VARCHAR(32) CHECK (billing_provider IS NULL OR billing_provider IN ('STRIPE', 'MERCADO_PAGO', 'MANUAL')),
    provider_customer_id VARCHAR(180),
    provider_subscription_id VARCHAR(180),
    current_period_start TIMESTAMPTZ,
    current_period_end TIMESTAMPTZ,
    trial_ends_at TIMESTAMPTZ,
    cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    CHECK ((idempotency_key IS NULL AND request_hash IS NULL) OR (idempotency_key IS NOT NULL AND request_hash IS NOT NULL)),
    CHECK (current_period_end IS NULL OR current_period_start IS NULL OR current_period_end > current_period_start),
    CHECK ((status = 'CANCELLED' AND cancelled_at IS NOT NULL) OR (status <> 'CANCELLED' AND cancelled_at IS NULL))
);
CREATE UNIQUE INDEX uq_saas_subscription_provider_id ON saas_subscriptions(billing_provider, provider_subscription_id)
    WHERE provider_subscription_id IS NOT NULL;
CREATE UNIQUE INDEX uq_saas_subscription_current_tenant ON saas_subscriptions(tenant_id)
    WHERE status <> 'CANCELLED';
CREATE INDEX idx_saas_subscriptions_tenant_status ON saas_subscriptions(tenant_id, status, created_at DESC);

CREATE TABLE saas_invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    subscription_id UUID NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    billing_provider VARCHAR(32) CHECK (billing_provider IS NULL OR billing_provider IN ('STRIPE', 'MERCADO_PAGO', 'MANUAL')),
    provider_invoice_id VARCHAR(180),
    amount NUMERIC(19,4) NOT NULL CHECK (amount >= 0),
    currency CHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL CHECK (status IN ('DRAFT', 'OPEN', 'PAID', 'VOID', 'UNCOLLECTIBLE')),
    period_start TIMESTAMPTZ,
    period_end TIMESTAMPTZ,
    due_at TIMESTAMPTZ,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, subscription_id) REFERENCES saas_subscriptions(tenant_id, id) ON DELETE RESTRICT,
    CHECK (period_end IS NULL OR period_start IS NULL OR period_end > period_start),
    CHECK ((status = 'PAID' AND paid_at IS NOT NULL) OR status <> 'PAID')
);
CREATE UNIQUE INDEX uq_saas_invoice_provider_id ON saas_invoices(billing_provider, provider_invoice_id) WHERE provider_invoice_id IS NOT NULL;
CREATE INDEX idx_saas_invoices_tenant_status_due ON saas_invoices(tenant_id, status, due_at);

CREATE TABLE saas_payment_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider VARCHAR(32) NOT NULL CHECK (provider IN ('STRIPE', 'MERCADO_PAGO', 'MANUAL')),
    provider_event_id VARCHAR(200) NOT NULL,
    tenant_id UUID REFERENCES tenants(id) ON DELETE RESTRICT,
    event_type VARCHAR(120) NOT NULL,
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(24) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'VERIFIED', 'PROCESSED', 'FAILED')),
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ,
    failure_code VARCHAR(80),
    UNIQUE (provider, provider_event_id),
    CHECK (status NOT IN ('VERIFIED', 'PROCESSED') OR signature_verified = TRUE),
    CHECK (status <> 'PROCESSED' OR processed_at IS NOT NULL)
);
CREATE INDEX idx_saas_payment_events_status_received ON saas_payment_events(status, received_at);
CREATE INDEX idx_saas_payment_events_tenant_received ON saas_payment_events(tenant_id, received_at DESC);

COMMENT ON TABLE saas_plans IS 'Versioned KOVIAN subscription catalog; distinct from tenant operational finance.';
COMMENT ON TABLE saas_subscriptions IS 'Platform-level subscription state; must not be mixed into a tenant business ledger.';
COMMENT ON TABLE saas_invoices IS 'Platform subscription invoices; separate from tenant receivables/payables.';
COMMENT ON TABLE saas_payment_events IS 'Provider event inbox with unique provider event IDs; events cannot be marked verified/processed without verified signatures.';
