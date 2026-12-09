CREATE TABLE IF NOT EXISTS ai_program_publication_safety_snapshots (
    id UUID PRIMARY KEY,
    review_id VARCHAR(36) NOT NULL REFERENCES ai_recommendation_reviews(id) ON DELETE CASCADE,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    decision_type VARCHAR(80) NOT NULL,
    blocked BOOLEAN NOT NULL,
    referral_required BOOLEAN NOT NULL DEFAULT FALSE,
    critical_or_stop BOOLEAN NOT NULL DEFAULT FALSE,
    matched_rule_count INTEGER NOT NULL DEFAULT 0,
    condition_context TEXT,
    population_context VARCHAR(120),
    age_context INTEGER,
    recommendation_hash VARCHAR(64) NOT NULL,
    audit_context TEXT NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_publication_safety_review
    ON ai_program_publication_safety_snapshots(review_id);

CREATE INDEX IF NOT EXISTS idx_ai_publication_safety_client_date
    ON ai_program_publication_safety_snapshots(client_id, created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_publication_safety_hash
    ON ai_program_publication_safety_snapshots(recommendation_hash);
