-- Block 47: bounded recovery for external webhook/event processing.
ALTER TABLE payment_gateway_webhook_events
    ADD COLUMN IF NOT EXISTS attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS processing_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS processing_by VARCHAR(120);

ALTER TABLE commercial_checkout_events
    ADD COLUMN IF NOT EXISTS attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS processing_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS processing_by VARCHAR(120);

CREATE INDEX IF NOT EXISTS idx_gateway_webhook_recovery
    ON payment_gateway_webhook_events(processed,next_attempt_at,created_date);

CREATE INDEX IF NOT EXISTS idx_commercial_checkout_recovery
    ON commercial_checkout_events(processed,next_attempt_at,created_date);

CREATE INDEX IF NOT EXISTS idx_gateway_tx_reconciliation
    ON payment_gateway_transactions(provider,status,last_modified_date);
