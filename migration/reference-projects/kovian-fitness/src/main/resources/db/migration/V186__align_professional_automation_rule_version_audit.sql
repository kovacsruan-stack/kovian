ALTER TABLE professional_automation_rule_versions
    ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP;

ALTER TABLE professional_automation_rule_versions
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_automation_rule_version_last_modified
    ON professional_automation_rule_versions(last_modified_date);
