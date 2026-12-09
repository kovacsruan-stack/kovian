ALTER TABLE ai_recommendation_reviews ADD COLUMN IF NOT EXISTS publication_id VARCHAR(36);
ALTER TABLE ai_recommendation_reviews ADD COLUMN IF NOT EXISTS published_date TIMESTAMP NULL;
ALTER TABLE ai_recommendation_reviews ADD COLUMN IF NOT EXISTS published_by VARCHAR(36) NULL;
CREATE INDEX IF NOT EXISTS idx_ai_review_publication ON ai_recommendation_reviews(publication_id);