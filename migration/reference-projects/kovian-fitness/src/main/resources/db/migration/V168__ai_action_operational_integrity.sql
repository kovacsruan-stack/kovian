CREATE INDEX IF NOT EXISTS idx_ai_action_registry_review_status_date
 ON ai_action_registry(recommendation_review_id,status,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_client_status_date
 ON ai_action_registry(client_id,status,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_action_snapshot_client_action_date
 ON ai_action_audit_snapshots(client_id,action_id,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_recommendation_review_client_status_date
 ON ai_recommendation_reviews(client_id,status,created_date DESC);

ALTER TABLE ai_action_registry
 ADD CONSTRAINT ck_ai_action_payload_nonempty
 CHECK (length(trim(action_payload)) > 0);

ALTER TABLE ai_action_registry
 ADD CONSTRAINT ck_ai_action_client_review_consistency
 CHECK (length(trim(client_id)) > 0 AND length(trim(recommendation_review_id)) > 0);


CREATE INDEX IF NOT EXISTS idx_ai_action_registry_status_executing_date
 ON ai_action_registry(status,executing_date);

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_client_status
 ON ai_action_registry(client_id,status);

CREATE INDEX IF NOT EXISTS idx_ai_action_audit_action_created
 ON ai_action_audit_snapshots(action_id,created_date DESC);
