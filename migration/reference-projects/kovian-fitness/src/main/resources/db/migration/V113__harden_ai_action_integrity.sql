CREATE INDEX IF NOT EXISTS idx_ai_action_registry_pending_execution
 ON ai_action_registry(client_id,status,created_date DESC)
 WHERE status='PREVIEW';

ALTER TABLE ai_action_registry
 ADD CONSTRAINT ck_ai_action_registry_status
 CHECK (status IN ('PREVIEW','EXECUTING','EXECUTED','ROLLED_BACK'));

ALTER TABLE ai_action_registry
 ADD CONSTRAINT ck_ai_action_registry_type
 CHECK (action_type IN (
  'MARK_RECOMMENDATION_APPLIED',
  'OPEN_FOR_MANUAL_APPLICATION',
  'APPLY_WORKOUT_EXERCISE_SUBSTITUTION',
  'APPLY_NUTRITION_FOOD_SUBSTITUTION'
 ));

ALTER TABLE ai_recommendation_reviews
 ADD CONSTRAINT ck_ai_recommendation_review_status
 CHECK (status IN ('PENDING','APPROVED','REJECTED','CHANGES_REQUESTED','APPLIED'));

CREATE UNIQUE INDEX IF NOT EXISTS ux_ai_action_active_preview
 ON ai_action_registry(recommendation_review_id,action_type,action_payload)
 WHERE status='PREVIEW';

CREATE INDEX IF NOT EXISTS idx_ai_action_audit_entity
 ON ai_action_audit_snapshots(entity_type,entity_id,created_date DESC);