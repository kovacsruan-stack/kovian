ALTER TABLE exercises ADD COLUMN IF NOT EXISTS original_name VARCHAR(200);

CREATE INDEX IF NOT EXISTS idx_exercise_original_name ON exercises(original_name);

COMMENT ON COLUMN exercises.original_name IS 'Nome original da fonte externa, preservado para rastreabilidade; name contém a nomenclatura operacional pt-BR.';