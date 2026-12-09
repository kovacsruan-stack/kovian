CREATE TABLE IF NOT EXISTS fitness_assessments (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL,
    assessment_date TIMESTAMP NOT NULL,
    assessment_type VARCHAR(40) NOT NULL,
    protocol_name VARCHAR(120),
    height_cm NUMERIC(6,2),
    weight_kg NUMERIC(7,2),
    body_fat_percentage NUMERIC(5,2),
    muscle_mass_kg NUMERIC(7,2),
    flexibility_score NUMERIC(8,2),
    resistance_score NUMERIC(8,2),
    strength_score NUMERIC(8,2),
    posture_notes TEXT,
    neuromotor_notes TEXT,
    notes TEXT,
    created_date TIMESTAMP,
    last_modified_date TIMESTAMP,
    CONSTRAINT fk_fitness_assessment_client FOREIGN KEY (client_id) REFERENCES client_profiles(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_fitness_assessment_client_date ON fitness_assessments(client_id, assessment_date DESC);

CREATE TABLE IF NOT EXISTS workout_feedbacks (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL,
    workout_plan_id VARCHAR(36),
    training_session_id VARCHAR(36),
    rating INTEGER NOT NULL,
    difficulty INTEGER,
    energy INTEGER,
    comment VARCHAR(1000),
    created_date TIMESTAMP,
    last_modified_date TIMESTAMP,
    CONSTRAINT fk_workout_feedback_client FOREIGN KEY (client_id) REFERENCES client_profiles(id) ON DELETE CASCADE,
    CONSTRAINT ck_workout_feedback_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT ck_workout_feedback_difficulty CHECK (difficulty IS NULL OR difficulty BETWEEN 1 AND 5),
    CONSTRAINT ck_workout_feedback_energy CHECK (energy IS NULL OR energy BETWEEN 1 AND 5)
);
CREATE INDEX IF NOT EXISTS idx_workout_feedback_client_date ON workout_feedbacks(client_id, created_date DESC);
CREATE INDEX IF NOT EXISTS idx_workout_feedback_plan ON workout_feedbacks(workout_plan_id);

CREATE TABLE IF NOT EXISTS extra_workouts (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL,
    trainer_id VARCHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT,
    workout_plan_id VARCHAR(36),
    available_from TIMESTAMP,
    available_until TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_date TIMESTAMP,
    last_modified_date TIMESTAMP,
    CONSTRAINT fk_extra_workout_client FOREIGN KEY (client_id) REFERENCES client_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_extra_workout_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id) ON DELETE CASCADE,
    CONSTRAINT ck_extra_workout_status CHECK (status IN ('ACTIVE','EXPIRED','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_extra_workout_client_status ON extra_workouts(client_id, status, available_until);
CREATE INDEX IF NOT EXISTS idx_extra_workout_trainer_date ON extra_workouts(trainer_id, created_date DESC);

CREATE TABLE IF NOT EXISTS sales_pages (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    slug VARCHAR(160) NOT NULL UNIQUE,
    title VARCHAR(180) NOT NULL,
    subtitle VARCHAR(500),
    description TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    contact_url VARCHAR(500),
    created_date TIMESTAMP,
    last_modified_date TIMESTAMP,
    CONSTRAINT fk_sales_page_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_sales_page_trainer_published ON sales_pages(trainer_id, published);
