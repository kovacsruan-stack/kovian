CREATE TABLE professional_event_outbox (
 id VARCHAR(36) PRIMARY KEY,
 event_type VARCHAR(80) NOT NULL,
 reference_id VARCHAR(120) NOT NULL,
 client_id VARCHAR(36) REFERENCES client_profiles(id),
 assignee VARCHAR(36),
 actor VARCHAR(36),
 source_code VARCHAR(80),
 status VARCHAR(30) NOT NULL,
 attempts INTEGER NOT NULL DEFAULT 0,
 available_at TIMESTAMP NOT NULL,
 locked_at TIMESTAMP,
 worker_id VARCHAR(120),
 processed_at TIMESTAMP,
 last_error TEXT,
 idempotency_key VARCHAR(220) NOT NULL UNIQUE,
 created_date TIMESTAMP NOT NULL,
 last_modified_date TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 last_modified_by VARCHAR(255),
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_event_outbox_pending ON professional_event_outbox(status, available_at, created_date);
CREATE INDEX idx_event_outbox_processing ON professional_event_outbox(status, locked_at);
CREATE INDEX idx_event_outbox_event_reference ON professional_event_outbox(event_type, reference_id);
