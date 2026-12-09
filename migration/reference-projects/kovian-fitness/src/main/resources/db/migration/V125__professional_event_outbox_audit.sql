CREATE TABLE professional_event_outbox_audit (
 id VARCHAR(36) PRIMARY KEY,
 outbox_id VARCHAR(36) NOT NULL REFERENCES professional_event_outbox(id),
 action VARCHAR(40) NOT NULL,
 from_status VARCHAR(30),
 to_status VARCHAR(30),
 detail TEXT,
 actor VARCHAR(120),
 created_date TIMESTAMP NOT NULL,
 created_by VARCHAR(255) NOT NULL
);
CREATE INDEX idx_event_outbox_audit_outbox_date ON professional_event_outbox_audit(outbox_id, created_date DESC);
CREATE INDEX idx_event_outbox_audit_action_date ON professional_event_outbox_audit(action, created_date DESC);
