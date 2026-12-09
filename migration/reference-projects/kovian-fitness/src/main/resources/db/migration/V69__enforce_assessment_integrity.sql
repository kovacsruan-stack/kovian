-- Assessment domain integrity: keep API validation and persisted state aligned.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE assessment_date IS NULL) THEN
        RAISE EXCEPTION 'Cannot enforce assessment_date NOT NULL: existing null rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE assessment_type IS NULL OR btrim(assessment_type) = '') THEN
        RAISE EXCEPTION 'Cannot enforce assessment_type: existing blank rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE height_cm IS NOT NULL AND height_cm <= 0) THEN
        RAISE EXCEPTION 'Cannot enforce height_cm > 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE weight_kg IS NOT NULL AND weight_kg <= 0) THEN
        RAISE EXCEPTION 'Cannot enforce weight_kg > 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE body_fat_percentage IS NOT NULL AND (body_fat_percentage < 0 OR body_fat_percentage > 100)) THEN
        RAISE EXCEPTION 'Cannot enforce body_fat_percentage range: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE muscle_mass_kg IS NOT NULL AND muscle_mass_kg < 0) THEN
        RAISE EXCEPTION 'Cannot enforce muscle_mass_kg >= 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE flexibility_score IS NOT NULL AND flexibility_score < 0) THEN
        RAISE EXCEPTION 'Cannot enforce flexibility_score >= 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE resistance_score IS NOT NULL AND resistance_score < 0) THEN
        RAISE EXCEPTION 'Cannot enforce resistance_score >= 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE strength_score IS NOT NULL AND strength_score < 0) THEN
        RAISE EXCEPTION 'Cannot enforce strength_score >= 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE neuromotor_result IS NOT NULL AND neuromotor_result < 0) THEN
        RAISE EXCEPTION 'Cannot enforce neuromotor_result >= 0: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM fitness_assessments WHERE parq_cleared IS NULL) THEN
        RAISE EXCEPTION 'Cannot enforce parq_cleared NOT NULL: existing null rows found';
    END IF;
END $$;

ALTER TABLE fitness_assessments
    ALTER COLUMN assessment_date SET NOT NULL,
    ALTER COLUMN assessment_type SET NOT NULL,
    ALTER COLUMN parq_cleared SET NOT NULL;

ALTER TABLE fitness_assessments
    ADD CONSTRAINT ck_fitness_assessment_type_not_blank CHECK (btrim(assessment_type) <> ''),
    ADD CONSTRAINT ck_fitness_assessment_height_positive CHECK (height_cm IS NULL OR height_cm > 0),
    ADD CONSTRAINT ck_fitness_assessment_weight_positive CHECK (weight_kg IS NULL OR weight_kg > 0),
    ADD CONSTRAINT ck_fitness_assessment_body_fat_range CHECK (body_fat_percentage IS NULL OR (body_fat_percentage >= 0 AND body_fat_percentage <= 100)),
    ADD CONSTRAINT ck_fitness_assessment_muscle_mass_nonnegative CHECK (muscle_mass_kg IS NULL OR muscle_mass_kg >= 0),
    ADD CONSTRAINT ck_fitness_assessment_flexibility_nonnegative CHECK (flexibility_score IS NULL OR flexibility_score >= 0),
    ADD CONSTRAINT ck_fitness_assessment_resistance_nonnegative CHECK (resistance_score IS NULL OR resistance_score >= 0),
    ADD CONSTRAINT ck_fitness_assessment_strength_nonnegative CHECK (strength_score IS NULL OR strength_score >= 0),
    ADD CONSTRAINT ck_fitness_assessment_neuromotor_nonnegative CHECK (neuromotor_result IS NULL OR neuromotor_result >= 0);

CREATE INDEX IF NOT EXISTS idx_fitness_assessment_client_date_id
    ON fitness_assessments(client_id, assessment_date DESC, id DESC);
