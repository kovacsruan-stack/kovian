ALTER TABLE commercial_checkout_intents
    ADD COLUMN IF NOT EXISTS gateway_provider VARCHAR(40),
    ADD COLUMN IF NOT EXISTS gateway_reference VARCHAR(180),
    ADD COLUMN IF NOT EXISTS checkout_url VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS paid_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS gateway_status VARCHAR(40);

CREATE INDEX IF NOT EXISTS idx_commercial_checkout_gateway
    ON commercial_checkout_intents(gateway_provider, gateway_reference);

CREATE TABLE IF NOT EXISTS commercial_checkout_events (
    id VARCHAR(36) PRIMARY KEY,
    intent_id VARCHAR(36) REFERENCES commercial_checkout_intents(id) ON DELETE SET NULL,
    provider VARCHAR(40) NOT NULL,
    event_id VARCHAR(180) NOT NULL,
    resource_id VARCHAR(180),
    signature_valid BOOLEAN NOT NULL DEFAULT FALSE,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    error_message TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_commercial_checkout_event UNIQUE (provider,event_id)
);
CREATE INDEX IF NOT EXISTS idx_commercial_checkout_events_intent
    ON commercial_checkout_events(intent_id,created_date DESC);
