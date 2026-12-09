CREATE TABLE IF NOT EXISTS nutrition_food_profiles (
 food_id VARCHAR(36) PRIMARY KEY REFERENCES foods(id) ON DELETE CASCADE,
 category VARCHAR(80),
 role VARCHAR(80),
 tags TEXT,
 dietary_tags TEXT,
 allergens TEXT,
 preparation VARCHAR(120),
 notes TEXT,
 updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS nutrition_food_substitution_rules (
 id VARCHAR(36) PRIMARY KEY,
 source_food_id VARCHAR(36) REFERENCES foods(id) ON DELETE CASCADE,
 target_food_id VARCHAR(36) REFERENCES foods(id) ON DELETE CASCADE,
 category VARCHAR(80),
 reason TEXT,
 priority INTEGER NOT NULL DEFAULT 0,
 calorie_tolerance_pct NUMERIC(6,2),
 protein_tolerance_pct NUMERIC(6,2),
 carbs_tolerance_pct NUMERIC(6,2),
 fats_tolerance_pct NUMERIC(6,2),
 required_tags TEXT,
 excluded_tags TEXT,
 evidence_chunk_id UUID REFERENCES knowledge_chunks(id),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_nutrition_food_profile_category ON nutrition_food_profiles(category,role);
CREATE INDEX IF NOT EXISTS idx_food_sub_rule_source ON nutrition_food_substitution_rules(source_food_id,active,priority DESC);
CREATE INDEX IF NOT EXISTS idx_food_sub_rule_target ON nutrition_food_substitution_rules(target_food_id,active);
