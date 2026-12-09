ALTER TABLE fitness_assessments
    ADD COLUMN IF NOT EXISTS anamnesis_notes TEXT,
    ADD COLUMN IF NOT EXISTS parq_cleared BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS posture_front_notes TEXT,
    ADD COLUMN IF NOT EXISTS posture_side_notes TEXT,
    ADD COLUMN IF NOT EXISTS posture_back_notes TEXT,
    ADD COLUMN IF NOT EXISTS neuromotor_test_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS neuromotor_result NUMERIC(10,2);
CREATE INDEX IF NOT EXISTS idx_fitness_assessment_type_date ON fitness_assessments(assessment_type, assessment_date DESC);
