ALTER TABLE exercises ADD COLUMN IF NOT EXISTS movement_pattern VARCHAR(80);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS exercise_type VARCHAR(60);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS unilateral BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS contraindications TEXT;
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS coaching_cues TEXT;
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS ai_metadata JSONB;

CREATE INDEX IF NOT EXISTS idx_exercise_movement_pattern ON exercises(movement_pattern);
CREATE INDEX IF NOT EXISTS idx_exercise_type ON exercises(exercise_type);
CREATE INDEX IF NOT EXISTS idx_exercise_unilateral ON exercises(unilateral);

CREATE TABLE exercise_relationships (
    id VARCHAR(36) PRIMARY KEY,
    source_exercise_id VARCHAR(36) NOT NULL REFERENCES exercises(id) ON DELETE CASCADE,
    target_exercise_id VARCHAR(36) NOT NULL REFERENCES exercises(id) ON DELETE CASCADE,
    relationship_type VARCHAR(30) NOT NULL,
    compatibility_score NUMERIC(5,2),
    reason TEXT,
    created_date TIMESTAMP NULL,
    last_modified_date TIMESTAMP NULL,
    created_by VARCHAR(255) NULL,
    last_modified_by VARCHAR(255) NULL,
    CONSTRAINT ck_exercise_relationship_type CHECK (relationship_type IN ('SUBSTITUTE','VARIATION','PROGRESSION','REGRESSION','ALTERNATIVE')),
    CONSTRAINT ck_exercise_relationship_not_self CHECK (source_exercise_id <> target_exercise_id),
    CONSTRAINT uq_exercise_relationship UNIQUE (source_exercise_id,target_exercise_id,relationship_type)
);
CREATE INDEX idx_exercise_relationship_source ON exercise_relationships(source_exercise_id,relationship_type);
CREATE INDEX idx_exercise_relationship_target ON exercise_relationships(target_exercise_id,relationship_type);