CREATE TABLE IF NOT EXISTS professional_follow_up_audit (
    id VARCHAR(36) PRIMARY KEY,
    follow_up_id VARCHAR(36) NOT NULL REFERENCES professional_follow_ups(id) ON DELETE CASCADE,
    action VARCHAR(40) NOT NULL,
    from_status VARCHAR(30),
    to_status VARCHAR(30),
    detail TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_followup_audit_followup ON professional_follow_up_audit(follow_up_id,created_date DESC);
