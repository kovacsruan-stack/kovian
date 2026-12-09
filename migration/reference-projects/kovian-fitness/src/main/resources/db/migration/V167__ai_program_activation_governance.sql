ALTER TABLE ai_program_publication_safety_snapshots
    ADD COLUMN IF NOT EXISTS plan_hash VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_ai_program_safety_review_phase_hash
    ON ai_program_publication_safety_snapshots (review_id, phase, safety_hash);

CREATE TABLE IF NOT EXISTS ai_program_governance_events (
    id VARCHAR(36) PRIMARY KEY,
    plan_id VARCHAR(36) NOT NULL,
    review_id VARCHAR(36) NOT NULL,
    client_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    authorized BOOLEAN NOT NULL,
    reason VARCHAR(120),
    safety_hash VARCHAR(64),
    recommendation_hash VARCHAR(64),
    plan_hash VARCHAR(64),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_program_governance_plan_date
    ON ai_program_governance_events (plan_id, created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_program_governance_review_date
    ON ai_program_governance_events (review_id, created_date DESC);
