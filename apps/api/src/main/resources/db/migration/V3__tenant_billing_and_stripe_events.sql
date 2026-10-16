-- Stripe subscription state is scoped to a single tenant/workspace.
CREATE TABLE tenant_billing_accounts (
  tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE RESTRICT,
  stripe_customer_id VARCHAR(255) UNIQUE,
  stripe_subscription_id VARCHAR(255) UNIQUE,
  stripe_price_id VARCHAR(255),
  plan_code VARCHAR(24) NOT NULL CHECK (plan_code IN ('STARTER','PRO','BUSINESS')),
  currency CHAR(3) NOT NULL CHECK (currency IN ('BRL','EUR','USD','CAD')),
  billing_interval VARCHAR(12) NOT NULL CHECK (billing_interval IN ('month','year')),
  subscription_status VARCHAR(32) NOT NULL DEFAULT 'incomplete',
  current_period_end TIMESTAMPTZ,
  cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE stripe_webhook_events (
  event_id VARCHAR(255) PRIMARY KEY,
  event_type VARCHAR(120) NOT NULL,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_tenant_billing_status ON tenant_billing_accounts(subscription_status);
