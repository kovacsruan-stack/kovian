CREATE TABLE IF NOT EXISTS professional_copilot_interactions (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    requested_by VARCHAR(36) NOT NULL,
    question TEXT NOT NULL,
    response TEXT NOT NULL,
    context_snapshot TEXT NOT NULL,
    mode VARCHAR(30) NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_copilot_mode CHECK (mode IN ('SUMMARY','QUESTION','ACTION_GUIDANCE'))
);
CREATE INDEX IF NOT EXISTS idx_copilot_client_date ON professional_copilot_interactions(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_copilot_requester_date ON professional_copilot_interactions(requested_by,created_date DESC);
