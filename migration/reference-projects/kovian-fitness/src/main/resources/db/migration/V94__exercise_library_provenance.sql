ALTER TABLE exercises ADD COLUMN IF NOT EXISTS external_source VARCHAR(80);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS external_id VARCHAR(220);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS source_license VARCHAR(120);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS media_type VARCHAR(30);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS media_attribution VARCHAR(500);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS equipment VARCHAR(120);
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS difficulty VARCHAR(40);

CREATE UNIQUE INDEX IF NOT EXISTS uq_exercises_external_source_id
    ON exercises (external_source, external_id)
    WHERE external_source IS NOT NULL AND external_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_exercises_equipment ON exercises (equipment);
CREATE INDEX IF NOT EXISTS idx_exercises_difficulty ON exercises (difficulty);
CREATE INDEX IF NOT EXISTS idx_exercises_external_source ON exercises (external_source);
