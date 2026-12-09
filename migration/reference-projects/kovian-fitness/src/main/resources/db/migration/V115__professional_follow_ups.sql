CREATE TABLE IF NOT EXISTS professional_follow_ups (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    due_date TIMESTAMP,
    completed_date TIMESTAMP,
    assigned_to VARCHAR(36),
    source_code VARCHAR(80),
    source_reference VARCHAR(120),
    idempotency_key VARCHAR(180) NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_followup_status CHECK (status IN ('OPEN','IN_PROGRESS','COMPLETED','CANCELLED')),
    CONSTRAINT ck_followup_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')),
    CONSTRAINT uq_followup_idempotency UNIQUE (idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_followup_client_status ON professional_follow_ups(client_id,status,due_date);
CREATE INDEX IF NOT EXISTS idx_followup_assignee_status ON professional_follow_ups(assigned_to,status,due_date);
CREATE INDEX IF NOT EXISTS idx_followup_due_open ON professional_follow_ups(status,due_date) WHERE status IN ('OPEN','IN_PROGRESS');
