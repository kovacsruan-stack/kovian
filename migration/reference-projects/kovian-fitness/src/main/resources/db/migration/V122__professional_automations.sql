CREATE TABLE professional_automation_rules (
 id VARCHAR(36) PRIMARY KEY,
 name VARCHAR(160) NOT NULL,
 description TEXT,
 trigger_event VARCHAR(80) NOT NULL,
 action_type VARCHAR(80) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 cooldown_minutes INTEGER NOT NULL DEFAULT 0,
 action_title VARCHAR(200),
 action_message TEXT,
 action_priority VARCHAR(20),
 action_due_minutes INTEGER,
 assigned_to_mode VARCHAR(30) NOT NULL DEFAULT 'EVENT_ASSIGNEE',
 created_date TIMESTAMP NOT NULL,
 last_modified_date TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 last_modified_by VARCHAR(255),
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_automation_rule_event_active ON professional_automation_rules(trigger_event, active);

CREATE TABLE professional_automation_executions (
 id VARCHAR(36) PRIMARY KEY,
 rule_id VARCHAR(36) NOT NULL REFERENCES professional_automation_rules(id),
 event_type VARCHAR(80) NOT NULL,
 event_reference_id VARCHAR(120) NOT NULL,
 client_id VARCHAR(36) REFERENCES client_profiles(id),
 status VARCHAR(30) NOT NULL,
 idempotency_key VARCHAR(220) NOT NULL UNIQUE,
 executed_date TIMESTAMP,
 failure_message TEXT,
 created_date TIMESTAMP NOT NULL,
 last_modified_date TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 last_modified_by VARCHAR(255),
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_automation_execution_rule_client_date ON professional_automation_executions(rule_id, client_id, created_date DESC);
CREATE INDEX idx_automation_execution_event_reference ON professional_automation_executions(event_type, event_reference_id);
