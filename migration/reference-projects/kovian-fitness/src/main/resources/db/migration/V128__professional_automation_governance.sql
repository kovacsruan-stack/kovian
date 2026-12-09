ALTER TABLE professional_automation_executions ADD COLUMN IF NOT EXISTS assigned_to VARCHAR(120);
CREATE INDEX IF NOT EXISTS idx_automation_exec_assignee_date ON professional_automation_executions(assigned_to,created_date DESC);
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS revision INTEGER NOT NULL DEFAULT 1;
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS max_executions_per_client_day INTEGER NOT NULL DEFAULT 20;
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS max_executions_per_assignee_day INTEGER NOT NULL DEFAULT 100;
CREATE TABLE IF NOT EXISTS professional_automation_rule_audit (
 id VARCHAR(36) PRIMARY KEY,
 rule_id VARCHAR(36) NOT NULL REFERENCES professional_automation_rules(id),
 action VARCHAR(40) NOT NULL,
 from_active BOOLEAN,
 to_active BOOLEAN,
 revision INTEGER NOT NULL,
 detail TEXT,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(120)
);
CREATE INDEX IF NOT EXISTS idx_automation_rule_audit_rule_date ON professional_automation_rule_audit(rule_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_automation_exec_client_date ON professional_automation_executions(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_automation_exec_event_date ON professional_automation_executions(event_type,created_date DESC);

ALTER TABLE professional_automation_rule_audit ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP;
ALTER TABLE professional_automation_rule_audit ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);
