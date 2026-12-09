CREATE TABLE IF NOT EXISTS exercise_substitution_profiles (
 exercise_id VARCHAR(36) PRIMARY KEY REFERENCES exercises(id) ON DELETE CASCADE,
 movement_pattern VARCHAR(120),
 training_role VARCHAR(120),
 goals TEXT,
 restrictions TEXT,
 tags TEXT,
 notes TEXT,
 updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS exercise_substitution_rules (
 id VARCHAR(36) PRIMARY KEY,
 source_exercise_id VARCHAR(36) REFERENCES exercises(id) ON DELETE CASCADE,
 target_exercise_id VARCHAR(36) REFERENCES exercises(id) ON DELETE CASCADE,
 movement_pattern VARCHAR(120),
 reason TEXT,
 priority INTEGER NOT NULL DEFAULT 0,
 required_equipment TEXT,
 excluded_equipment TEXT,
 required_tags TEXT,
 excluded_tags TEXT,
 evidence_chunk_id UUID REFERENCES knowledge_chunks(id),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ex_sub_profile_pattern ON exercise_substitution_profiles(movement_pattern);
CREATE INDEX IF NOT EXISTS idx_ex_sub_rule_source ON exercise_substitution_rules(source_exercise_id,active,priority DESC);
CREATE INDEX IF NOT EXISTS idx_ex_sub_rule_target ON exercise_substitution_rules(target_exercise_id,active);
