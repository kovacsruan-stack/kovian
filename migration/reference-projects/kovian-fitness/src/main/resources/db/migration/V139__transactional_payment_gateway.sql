CREATE TABLE payment_gateway_transactions (
    id VARCHAR(36) PRIMARY KEY,
    payment_id VARCHAR(36) NOT NULL REFERENCES payments(id),
    provider VARCHAR(40) NOT NULL,
    provider_preference_id VARCHAR(120),
    provider_payment_id VARCHAR(120),
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    checkout_url TEXT,
    status VARCHAR(40) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    raw_response JSONB,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_gateway_payment_provider UNIQUE (payment_id, provider)
);

CREATE INDEX idx_gateway_tx_provider_payment ON payment_gateway_transactions(provider, provider_payment_id);
CREATE INDEX idx_gateway_tx_status ON payment_gateway_transactions(status);
CREATE INDEX idx_gateway_tx_payment ON payment_gateway_transactions(payment_id);

CREATE TABLE payment_gateway_webhook_events (
    id VARCHAR(36) PRIMARY KEY,
    provider VARCHAR(40) NOT NULL,
    event_id VARCHAR(180) NOT NULL,
    event_type VARCHAR(80),
    resource_id VARCHAR(180),
    signature_valid BOOLEAN NOT NULL DEFAULT FALSE,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    payload JSONB NOT NULL,
    error_message TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_date TIMESTAMP,
    CONSTRAINT uk_gateway_webhook_event UNIQUE (provider, event_id)
);

CREATE INDEX idx_gateway_webhook_resource ON payment_gateway_webhook_events(provider, resource_id);
CREATE INDEX idx_gateway_webhook_processed ON payment_gateway_webhook_events(processed, created_date);
