ALTER TABLE ai_action_registry
    ADD COLUMN IF NOT EXISTS executing_date TIMESTAMP;

ALTER TABLE ai_action_registry
    ADD COLUMN IF NOT EXISTS failed_date TIMESTAMP;

ALTER TABLE ai_action_registry
    DROP CONSTRAINT IF EXISTS ck_ai_action_registry_status;

ALTER TABLE ai_action_registry
    ADD CONSTRAINT ck_ai_action_registry_status_v114
    CHECK (status IN ('PREVIEW','EXECUTING','EXECUTED','ROLLED_BACK','FAILED'));

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_stale_execution
    ON ai_action_registry(status, executing_date)
    WHERE status = 'EXECUTING';

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_failures
    ON ai_action_registry(client_id, failed_date DESC)
    WHERE status = 'FAILED';

UPDATE ai_action_registry
SET executing_date = COALESCE(executing_date, created_date)
WHERE status = 'EXECUTING' AND executing_date IS NULL;
