-- Workout feedback integrity: persisted feedback must describe a real completed workout context.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM workout_feedbacks WHERE rating < 1 OR rating > 5) THEN
        RAISE EXCEPTION 'Cannot enforce workout feedback rating range: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM workout_feedbacks WHERE difficulty IS NOT NULL AND (difficulty < 1 OR difficulty > 5)) THEN
        RAISE EXCEPTION 'Cannot enforce workout feedback difficulty range: invalid rows found';
    END IF;
    IF EXISTS (SELECT 1 FROM workout_feedbacks WHERE energy IS NOT NULL AND (energy < 1 OR energy > 5)) THEN
        RAISE EXCEPTION 'Cannot enforce workout feedback energy range: invalid rows found';
    END IF;
    IF EXISTS (
        SELECT 1 FROM workout_feedbacks
        WHERE workout_plan_id IS NULL AND training_session_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Cannot enforce workout feedback context: orphan feedback rows found';
    END IF;
END $$;

ALTER TABLE workout_feedbacks
    ADD CONSTRAINT ck_workout_feedback_rating_range CHECK (rating BETWEEN 1 AND 5),
    ADD CONSTRAINT ck_workout_feedback_difficulty_range CHECK (difficulty IS NULL OR difficulty BETWEEN 1 AND 5),
    ADD CONSTRAINT ck_workout_feedback_energy_range CHECK (energy IS NULL OR energy BETWEEN 1 AND 5),
    ADD CONSTRAINT ck_workout_feedback_context CHECK (workout_plan_id IS NOT NULL OR training_session_id IS NOT NULL);

CREATE INDEX IF NOT EXISTS idx_workout_feedback_client_created_id
    ON workout_feedbacks(client_id, created_date DESC, id DESC);

CREATE UNIQUE INDEX IF NOT EXISTS uq_workout_feedback_client_session
    ON workout_feedbacks(client_id, training_session_id)
    WHERE training_session_id IS NOT NULL;
