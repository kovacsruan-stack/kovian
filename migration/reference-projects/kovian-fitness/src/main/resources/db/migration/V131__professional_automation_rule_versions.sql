CREATE TABLE IF NOT EXISTS professional_automation_rule_versions (
 id VARCHAR(36) PRIMARY KEY,
 rule_id VARCHAR(36) NOT NULL REFERENCES professional_automation_rules(id) ON DELETE CASCADE,
 version_number INTEGER NOT NULL,
 status VARCHAR(30) NOT NULL,
 snapshot_json TEXT NOT NULL,
 change_note TEXT,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 approved_date TIMESTAMP,
 approved_by VARCHAR(255),
 published_date TIMESTAMP,
 published_by VARCHAR(255),
 UNIQUE(rule_id,version_number)
);
CREATE INDEX IF NOT EXISTS idx_automation_rule_version_rule ON professional_automation_rule_versions(rule_id,version_number DESC);
CREATE INDEX IF NOT EXISTS idx_automation_rule_version_status ON professional_automation_rule_versions(status,created_date DESC);