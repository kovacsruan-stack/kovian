CREATE TABLE IF NOT EXISTS calendar_integrations (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    provider VARCHAR(20) NOT NULL,
    encrypted_access_token VARCHAR(2048) NOT NULL,
    encrypted_refresh_token VARCHAR(2048) NOT NULL,
    access_token_expires_at TIMESTAMP NOT NULL,
    account_email VARCHAR(320),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_synced_at TIMESTAMP,
    CONSTRAINT uq_calendar_integration_user_provider UNIQUE (user_id, provider)
);

CREATE INDEX IF NOT EXISTS idx_calendar_integration_user ON calendar_integrations(user_id);

CREATE TABLE IF NOT EXISTS calendar_event_links (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    integration_id VARCHAR(36) NOT NULL REFERENCES calendar_integrations(id) ON DELETE CASCADE,
    session_id VARCHAR(36) NOT NULL REFERENCES training_sessions(id) ON DELETE CASCADE,
    external_event_id VARCHAR(512) NOT NULL,
    external_version VARCHAR(128),
    status VARCHAR(20) NOT NULL,
    CONSTRAINT uq_calendar_event_link UNIQUE (integration_id, session_id)
);

CREATE INDEX IF NOT EXISTS idx_calendar_event_external ON calendar_event_links(integration_id, external_event_id);
