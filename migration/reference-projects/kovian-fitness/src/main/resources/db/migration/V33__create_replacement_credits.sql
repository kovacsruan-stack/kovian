CREATE TABLE IF NOT EXISTS replacement_credits (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NULL,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255) NULL,
    client_id VARCHAR(36) NOT NULL,
    source_session_id VARCHAR(36) NOT NULL,
    used_session_id VARCHAR(36) NULL,
    status VARCHAR(20) NOT NULL,
    granted_at TIMESTAMP NOT NULL,
    valid_until TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    reason VARCHAR(120) NOT NULL,
    CONSTRAINT fk_replacement_credit_client
        FOREIGN KEY (client_id) REFERENCES client_profiles(id),
    CONSTRAINT fk_replacement_credit_source_session
        FOREIGN KEY (source_session_id) REFERENCES training_sessions(id),
    CONSTRAINT fk_replacement_credit_used_session
        FOREIGN KEY (used_session_id) REFERENCES training_sessions(id)
);

CREATE INDEX IF NOT EXISTS idx_replacement_credit_client_status
    ON replacement_credits (client_id, status);
CREATE INDEX IF NOT EXISTS idx_replacement_credit_valid_until
    ON replacement_credits (valid_until);
CREATE INDEX IF NOT EXISTS idx_replacement_credit_source_session
    ON replacement_credits (source_session_id);
CREATE UNIQUE INDEX IF NOT EXISTS uk_replacement_credit_client_source
    ON replacement_credits (client_id, source_session_id);
