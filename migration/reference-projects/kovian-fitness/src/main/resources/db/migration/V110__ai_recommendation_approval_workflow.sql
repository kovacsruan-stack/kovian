CREATE TABLE IF NOT EXISTS ai_recommendation_reviews (
 id VARCHAR(36) PRIMARY KEY,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 recommendation_type VARCHAR(80) NOT NULL,
 title VARCHAR(255) NOT NULL,
 content TEXT NOT NULL,
 evidence_context TEXT,
 source_generation_id VARCHAR(36),
 status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
 reviewer_user_id VARCHAR(36),
 reviewer_note TEXT,
 reviewed_date TIMESTAMP,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_rec_review_client ON ai_recommendation_reviews(client_id,status,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_ai_rec_review_reviewer ON ai_recommendation_reviews(reviewer_user_id,status);
