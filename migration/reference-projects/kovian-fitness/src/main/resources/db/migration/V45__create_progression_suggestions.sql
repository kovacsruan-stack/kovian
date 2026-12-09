CREATE TABLE IF NOT EXISTS progression_suggestions (
    id VARCHAR(100) PRIMARY KEY,
    workout_plan_exercise_id VARCHAR(100) NOT NULL,
    assignment_id VARCHAR(100) NOT NULL,
    strategy VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    suggested_load_kg NUMERIC(8,2),
    suggested_reps INTEGER,
    action VARCHAR(40) NOT NULL,
    reason TEXT NOT NULL,
    reviewer_user_id VARCHAR(100),
    reviewed_at TIMESTAMP,
    applied_at TIMESTAMP,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(100),
    last_modified_by VARCHAR(100),
    CONSTRAINT fk_prog_suggestion_plan_exercise
        FOREIGN KEY (workout_plan_exercise_id) REFERENCES workout_plan_exercises(id),
    CONSTRAINT fk_prog_suggestion_assignment
        FOREIGN KEY (assignment_id) REFERENCES client_workout_plans(id),
    CONSTRAINT ck_prog_suggestion_status
        CHECK (status IN ('PENDING','APPROVED','REJECTED','APPLIED','EXPIRED')),
    CONSTRAINT ck_prog_suggestion_load_non_negative
        CHECK (suggested_load_kg IS NULL OR suggested_load_kg >= 0),
    CONSTRAINT ck_prog_suggestion_reps_positive
        CHECK (suggested_reps IS NULL OR suggested_reps >= 1)
);

CREATE INDEX IF NOT EXISTS idx_prog_suggestion_assignment
    ON progression_suggestions(assignment_id, created_date DESC);

CREATE INDEX IF NOT EXISTS idx_prog_suggestion_plan_exercise
    ON progression_suggestions(workout_plan_exercise_id, status);
