CREATE TABLE IF NOT EXISTS ai_action_registry (
 id VARCHAR(36) PRIMARY KEY,
 recommendation_review_id VARCHAR(36) NOT NULL REFERENCES ai_recommendation_reviews(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 action_type VARCHAR(80) NOT NULL,
 action_payload TEXT NOT NULL,
 preview TEXT,
 status VARCHAR(30) NOT NULL DEFAULT 'PREVIEW',
 requested_by VARCHAR(36) NOT NULL,
 approved_by VARCHAR(36),
 executed_by VARCHAR(36),
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 approved_date TIMESTAMP,
 executed_date TIMESTAMP,
 error_message TEXT
);
CREATE INDEX IF NOT EXISTS idx_ai_action_review ON ai_action_registry(recommendation_review_id,status);
CREATE INDEX IF NOT EXISTS idx_ai_action_client ON ai_action_registry(client_id,created_date DESC);
