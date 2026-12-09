CREATE TABLE IF NOT EXISTS ai_action_audit_snapshots (
 id VARCHAR(36) PRIMARY KEY,
 action_id VARCHAR(36) NOT NULL REFERENCES ai_action_registry(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 phase VARCHAR(20) NOT NULL,
 entity_type VARCHAR(80) NOT NULL,
 entity_id VARCHAR(36) NOT NULL,
 before_state TEXT,
 after_state TEXT,
 changed_fields TEXT,
 created_by VARCHAR(36) NOT NULL,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_action_snapshot_action ON ai_action_audit_snapshots(action_id,created_date);
CREATE INDEX IF NOT EXISTS idx_ai_action_snapshot_client ON ai_action_audit_snapshots(client_id,created_date DESC);
ALTER TABLE ai_action_registry ADD COLUMN IF NOT EXISTS rollback_of_action_id VARCHAR(36);
ALTER TABLE ai_action_registry ADD COLUMN IF NOT EXISTS rolled_back_by VARCHAR(36);
ALTER TABLE ai_action_registry ADD COLUMN IF NOT EXISTS rolled_back_date TIMESTAMP;
