-- Tenant-owned payment configuration is separate from KOVIAN's own SaaS subscription.
-- Provider credentials are deliberately not stored in this table; use provider OAuth or managed secrets.
CREATE TABLE tenant_payment_settings (
  tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE RESTRICT,
  provider_code VARCHAR(32) NOT NULL DEFAULT 'NONE'
    CHECK (provider_code IN ('NONE','STRIPE_CONNECT','MERCADO_PAGO','ASAAS','PAGARME','MANUAL')),
  country_code CHAR(2) NOT NULL DEFAULT 'BR',
  CHECK (country_code IN ('BR','PT','US','CA')),
  currency CHAR(3) NOT NULL DEFAULT 'BRL'
    CHECK (currency IN ('BRL','EUR','USD','CAD')),
  CHECK ((country_code = 'BR' AND currency = 'BRL') OR
         (country_code = 'PT' AND currency = 'EUR') OR
         (country_code = 'US' AND currency = 'USD') OR
         (country_code = 'CA' AND currency = 'CAD')),
  connection_status VARCHAR(24) NOT NULL DEFAULT 'NOT_CONNECTED'
    CHECK (connection_status IN ('NOT_CONNECTED','PENDING_ONBOARDING','CONNECTED','RESTRICTED','DISCONNECTED')),
  provider_account_id VARCHAR(255),
  charges_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  recurring_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  pix_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  boleto_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (
    (provider_code = 'NONE' AND connection_status = 'NOT_CONNECTED' AND provider_account_id IS NULL
      AND charges_enabled = FALSE AND recurring_enabled = FALSE AND pix_enabled = FALSE AND boleto_enabled = FALSE)
    OR provider_code <> 'NONE'
  )
);
CREATE INDEX idx_tenant_payment_provider ON tenant_payment_settings(provider_code, connection_status);

-- Provider-neutral ledger. A row represents a charge initiated by a tenant for its own customer,
-- never a KOVIAN SaaS subscription. Only verified provider webhooks may confirm settlement.
CREATE TABLE customer_payment_charges (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
  customer_id UUID NOT NULL,
  provider_code VARCHAR(32) NOT NULL CHECK (provider_code IN ('STRIPE_CONNECT','MERCADO_PAGO','ASAAS','PAGARME','MANUAL')),
  provider_payment_id VARCHAR(255),
  idempotency_key VARCHAR(255) NOT NULL,
  amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
  currency CHAR(3) NOT NULL CHECK (currency IN ('BRL','EUR','USD','CAD')),
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING','REQUIRES_ACTION','AUTHORIZED','PAID','FAILED','CANCELLED','REFUNDED','PARTIALLY_REFUNDED','OVERDUE')),
  description VARCHAR(500) NOT NULL,
  checkout_url TEXT,
  due_at TIMESTAMPTZ,
  paid_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (tenant_id, idempotency_key),
  UNIQUE (provider_code, provider_payment_id),
  FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);
CREATE INDEX idx_customer_payment_tenant_status ON customer_payment_charges(tenant_id, status, created_at DESC);
CREATE INDEX idx_customer_payment_customer ON customer_payment_charges(tenant_id, customer_id, created_at DESC);

CREATE TABLE customer_recurring_subscriptions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
  customer_id UUID NOT NULL,
  provider_code VARCHAR(32) NOT NULL CHECK (provider_code IN ('STRIPE_CONNECT','MERCADO_PAGO','ASAAS','PAGARME')),
  provider_subscription_id VARCHAR(255),
  idempotency_key VARCHAR(255) NOT NULL,
  plan_name VARCHAR(180) NOT NULL,
  amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
  currency CHAR(3) NOT NULL CHECK (currency IN ('BRL','EUR','USD','CAD')),
  interval_unit VARCHAR(12) NOT NULL CHECK (interval_unit IN ('WEEK','MONTH','YEAR')),
  interval_count SMALLINT NOT NULL DEFAULT 1 CHECK (interval_count BETWEEN 1 AND 12),
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING','TRIALING','ACTIVE','PAST_DUE','PAUSED','CANCELLED','UNPAID','ENDED')),
  current_period_end TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (tenant_id, idempotency_key),
  UNIQUE (provider_code, provider_subscription_id),
  FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);
CREATE INDEX idx_customer_recurring_tenant_status ON customer_recurring_subscriptions(tenant_id, status);
CREATE TABLE tenant_payment_webhook_events (
  provider_code VARCHAR(32) NOT NULL,
  event_id VARCHAR(255) NOT NULL,
  event_type VARCHAR(120) NOT NULL,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (provider_code, event_id)
);
