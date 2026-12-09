ALTER TABLE ai_program_publication_safety_snapshots
    ADD COLUMN IF NOT EXISTS phase VARCHAR(30) NOT NULL DEFAULT 'PUBLICATION',
    ADD COLUMN IF NOT EXISTS safety_hash VARCHAR(64);

DROP INDEX IF EXISTS uq_ai_publication_safety_review;

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_publication_safety_review_phase
    ON ai_program_publication_safety_snapshots(review_id, phase);

CREATE INDEX IF NOT EXISTS idx_ai_publication_safety_review_phase
    ON ai_program_publication_safety_snapshots(review_id, phase);

CREATE INDEX IF NOT EXISTS idx_ai_publication_safety_safety_hash
    ON ai_program_publication_safety_snapshots(safety_hash);
