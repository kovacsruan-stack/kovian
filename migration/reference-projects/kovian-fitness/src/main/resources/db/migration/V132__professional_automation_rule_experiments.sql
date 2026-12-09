CREATE TABLE IF NOT EXISTS professional_automation_rule_experiments (
 id VARCHAR(36) PRIMARY KEY,
 rule_id VARCHAR(36) NOT NULL REFERENCES professional_automation_rules(id) ON DELETE CASCADE,
 version_id VARCHAR(36) NOT NULL REFERENCES professional_automation_rule_versions(id) ON DELETE CASCADE,
 name VARCHAR(160) NOT NULL,
 mode VARCHAR(20) NOT NULL,
 status VARCHAR(20) NOT NULL,
 allocation_percent INTEGER NOT NULL DEFAULT 0,
 safety_gate VARCHAR(120),
 success_metric VARCHAR(160),
 results_summary TEXT,
 start_date TIMESTAMP,
 end_date TIMESTAMP,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 last_modified_by VARCHAR(255)
);
CREATE INDEX IF NOT EXISTS idx_automation_experiment_rule_status ON professional_automation_rule_experiments(rule_id,status);
CREATE INDEX IF NOT EXISTS idx_automation_experiment_dates ON professional_automation_rule_experiments(status,start_date,end_date);