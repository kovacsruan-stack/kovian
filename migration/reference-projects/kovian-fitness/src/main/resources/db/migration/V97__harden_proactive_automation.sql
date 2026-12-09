ALTER TABLE automation_rules
    ADD CONSTRAINT ck_automation_rule_trigger_type
    CHECK (trigger_type IN ('INACTIVITY','MEMBERSHIP_EXPIRY','PROGRAM_EXPIRY','CHECKIN_RISK','PERFORMANCE_DROP'));

ALTER TABLE automation_rules
    ADD CONSTRAINT ck_automation_rule_threshold_days
    CHECK (threshold_days IS NULL OR (threshold_days BETWEEN 1 AND 365));

CREATE INDEX IF NOT EXISTS idx_automation_execution_client_date
    ON automation_executions(client_id, execution_date DESC);

CREATE INDEX IF NOT EXISTS idx_automation_rule_enabled_trigger
    ON automation_rules(enabled, trigger_type);
