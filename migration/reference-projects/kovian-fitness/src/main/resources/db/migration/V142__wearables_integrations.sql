CREATE TABLE IF NOT EXISTS wearable_connections (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    provider VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    scopes TEXT,
    external_account_id VARCHAR(180),
    access_token_ref VARCHAR(500),
    refresh_token_ref VARCHAR(500),
    token_expires_at TIMESTAMP,
    consent_version VARCHAR(40) NOT NULL,
    consent_granted_at TIMESTAMP,
    revoked_at TIMESTAMP,
    last_sync_at TIMESTAMP,
    next_sync_at TIMESTAMP,
    failure_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    cursor_value VARCHAR(500),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wearable_client_provider UNIQUE (client_id, provider)
);
CREATE INDEX IF NOT EXISTS idx_wearable_connections_client ON wearable_connections(client_id);
CREATE INDEX IF NOT EXISTS idx_wearable_connections_sync ON wearable_connections(status, next_sync_at);

CREATE TABLE IF NOT EXISTS wearable_sync_runs (
    id VARCHAR(36) PRIMARY KEY,
    connection_id VARCHAR(36) NOT NULL REFERENCES wearable_connections(id) ON DELETE CASCADE,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMP,
    status VARCHAR(30) NOT NULL,
    records_received INTEGER NOT NULL DEFAULT 0,
    records_inserted INTEGER NOT NULL DEFAULT 0,
    records_ignored INTEGER NOT NULL DEFAULT 0,
    http_status INTEGER,
    error_code VARCHAR(80),
    error_message TEXT,
    correlation_id VARCHAR(100)
);
CREATE INDEX IF NOT EXISTS idx_wearable_sync_connection_date ON wearable_sync_runs(connection_id, started_at DESC);

CREATE TABLE IF NOT EXISTS wearable_activity_samples (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    connection_id VARCHAR(36) REFERENCES wearable_connections(id) ON DELETE SET NULL,
    provider VARCHAR(40) NOT NULL,
    metric_type VARCHAR(60) NOT NULL,
    measured_at TIMESTAMP NOT NULL,
    value NUMERIC(18,6),
    unit VARCHAR(30),
    external_record_id VARCHAR(240),
    payload_hash VARCHAR(128) NOT NULL,
    provenance VARCHAR(40) NOT NULL DEFAULT 'WEARABLE',
    metadata JSONB,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wearable_sample_identity UNIQUE (client_id, provider, metric_type, measured_at, payload_hash)
);
CREATE INDEX IF NOT EXISTS idx_wearable_samples_client_metric_date ON wearable_activity_samples(client_id, metric_type, measured_at DESC);
CREATE INDEX IF NOT EXISTS idx_wearable_samples_connection_date ON wearable_activity_samples(connection_id, measured_at DESC);

CREATE TABLE IF NOT EXISTS wearable_consents (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    provider VARCHAR(40) NOT NULL,
    consent_version VARCHAR(40) NOT NULL,
    scopes TEXT NOT NULL,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP,
    source VARCHAR(40) NOT NULL,
    CONSTRAINT uk_wearable_consent_version UNIQUE (client_id, provider, consent_version)
);
CREATE INDEX IF NOT EXISTS idx_wearable_consents_client_provider ON wearable_consents(client_id, provider, granted_at DESC);

CREATE TABLE IF NOT EXISTS wearable_audit_events (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) REFERENCES client_profiles(id) ON DELETE SET NULL,
    connection_id VARCHAR(36) REFERENCES wearable_connections(id) ON DELETE SET NULL,
    provider VARCHAR(40) NOT NULL,
    action VARCHAR(60) NOT NULL,
    correlation_id VARCHAR(100),
    details JSONB,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_wearable_audit_client_date ON wearable_audit_events(client_id, created_date DESC);
