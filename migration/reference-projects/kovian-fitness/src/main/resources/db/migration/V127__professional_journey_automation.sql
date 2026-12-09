ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS condition_code VARCHAR(80);
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS condition_severity VARCHAR(20);
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS quiet_hours_start TIME;
ALTER TABLE professional_automation_rules ADD COLUMN IF NOT EXISTS quiet_hours_end TIME;
CREATE INDEX IF NOT EXISTS idx_automation_rules_condition ON professional_automation_rules(trigger_event,active,condition_code);
