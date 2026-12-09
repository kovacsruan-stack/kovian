CREATE TABLE IF NOT EXISTS professional_notifications (
    id VARCHAR(36) PRIMARY KEY,
    recipient_user_id VARCHAR(36) NOT NULL,
    client_id VARCHAR(36) REFERENCES client_profiles(id) ON DELETE CASCADE,
    type VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    reference_id VARCHAR(36),
    idempotency_key VARCHAR(180) NOT NULL,
    read_at TIMESTAMP,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_prof_notification_idempotency UNIQUE (idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_prof_notification_recipient ON professional_notifications(recipient_user_id,read_at,created_date DESC);
