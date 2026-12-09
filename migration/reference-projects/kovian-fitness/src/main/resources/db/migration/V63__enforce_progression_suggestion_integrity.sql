-- Prevent concurrent progression analysis from creating duplicate pending suggestions.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM progression_suggestions
        WHERE status = 'PENDING'
        GROUP BY workout_plan_exercise_id, assignment_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'progression_suggestions contains duplicate PENDING rows for the same exercise and assignment; resolve duplicates before enforcing the unique index';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_progression_suggestion_pending
    ON progression_suggestions (workout_plan_exercise_id, assignment_id)
    WHERE status = 'PENDING';

-- Each plan exercise can have at most one progression rule per week.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM workout_progression_rules
        GROUP BY workout_plan_exercise_id, week_number
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'workout_progression_rules contains duplicate weeks for the same exercise; resolve duplicates before enforcing the unique index';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_workout_progression_rule_exercise_week
    ON workout_progression_rules (workout_plan_exercise_id, week_number);
