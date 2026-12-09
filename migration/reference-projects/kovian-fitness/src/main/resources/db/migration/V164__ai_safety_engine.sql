CREATE TABLE IF NOT EXISTS ai_safety_decisions (
    id UUID PRIMARY KEY,
    client_id VARCHAR(36) REFERENCES client_profiles(id) ON DELETE SET NULL,
    user_id VARCHAR(36) REFERENCES users(id) ON DELETE SET NULL,
    decision_type VARCHAR(80) NOT NULL,
    blocked BOOLEAN NOT NULL,
    referral_required BOOLEAN NOT NULL DEFAULT FALSE,
    critical_or_stop BOOLEAN NOT NULL DEFAULT FALSE,
    condition_context TEXT,
    population_context VARCHAR(120),
    age_context INTEGER,
    matched_rule_count INTEGER NOT NULL DEFAULT 0,
    audit_context TEXT NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_safety_decision_client_date
    ON ai_safety_decisions(client_id, created_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_safety_decision_type_date
    ON ai_safety_decisions(decision_type, created_date DESC);
