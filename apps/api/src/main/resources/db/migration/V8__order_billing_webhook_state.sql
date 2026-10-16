-- Keep subscription status and invoice payment status separate, each protected from stale event replays.
ALTER TABLE tenant_billing_accounts
    ADD COLUMN stripe_subscription_event_created_at BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN stripe_invoice_event_created_at BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN last_invoice_status VARCHAR(24)
        CHECK (last_invoice_status IS NULL OR last_invoice_status IN ('paid', 'payment_failed'));

COMMENT ON COLUMN tenant_billing_accounts.stripe_subscription_event_created_at IS
    'Latest applied Stripe subscription-state event timestamp, in Unix seconds.';
COMMENT ON COLUMN tenant_billing_accounts.stripe_invoice_event_created_at IS
    'Latest applied Stripe invoice-payment event timestamp, in Unix seconds.';
