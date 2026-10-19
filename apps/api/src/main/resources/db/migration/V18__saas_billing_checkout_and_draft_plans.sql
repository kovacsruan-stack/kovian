ALTER TABLE saas_subscriptions DROP CONSTRAINT IF EXISTS saas_subscriptions_status_check;
ALTER TABLE saas_subscriptions ADD CONSTRAINT saas_subscriptions_status_check CHECK (status IN ('PENDING', 'TRIALING', 'ACTIVE', 'PAST_DUE', 'SUSPENDED', 'CANCELLED'));
DROP INDEX IF EXISTS uq_saas_subscription_current_tenant;
CREATE UNIQUE INDEX uq_saas_subscription_current_tenant ON saas_subscriptions(tenant_id) WHERE status <> 'CANCELLED';

-- Draft prices are intentionally inactive. Commercial approval is required before activation.
INSERT INTO saas_plans (code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
VALUES
 ('STARTER', 1, 'KOVIAN Essencial', 'Proposta comercial inicial; preço e limites sujeitos à aprovação.', 49.90, 'BRL', 'MONTHLY', '{"core":true,"teamSeats":3,"reports":"basic"}'::jsonb, FALSE),
 ('PRO', 1, 'KOVIAN Pro', 'Proposta comercial inicial; preço e limites sujeitos à aprovação.', 99.90, 'BRL', 'MONTHLY', '{"core":true,"teamSeats":10,"reports":"advanced"}'::jsonb, FALSE),
 ('BUSINESS', 1, 'KOVIAN Business', 'Proposta comercial inicial; preço e limites sujeitos à aprovação.', 199.90, 'BRL', 'MONTHLY', '{"core":true,"teamSeats":30,"reports":"advanced","prioritySupport":true}'::jsonb, FALSE)
ON CONFLICT (code, version) DO NOTHING;

