-- Restore foundational tables required by the historical V30+ migration chain.
CREATE TABLE IF NOT EXISTS commercial_plans (
    id VARCHAR(36) NOT NULL,
    trainer_id VARCHAR(36) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    membership_type VARCHAR(30) NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    duration_months INTEGER,
    visit_limit INTEGER,
    sessions_per_week INTEGER,
    modality VARCHAR(40),
    contract_template_id VARCHAR(36),
    replacement_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    replacement_credits INTEGER NOT NULL DEFAULT 0,
    replacement_validity_days INTEGER NOT NULL DEFAULT 30,
    cancellation_window_hours INTEGER NOT NULL DEFAULT 12,
    sales_status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    market_region VARCHAR(20) NOT NULL DEFAULT 'BRAZIL',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    CONSTRAINT pk_commercial_plans PRIMARY KEY (id),
    CONSTRAINT fk_commercial_plan_trainer_base FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id) ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS idx_commercial_plan_trainer ON commercial_plans(trainer_id);CREATE INDEX IF NOT EXISTS idx_commercial_plan_active ON commercial_plans(active);
CREATE INDEX IF NOT EXISTS idx_commercial_plan_name ON commercial_plans(name);

CREATE TABLE IF NOT EXISTS training_classes (
    id VARCHAR(36) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    training_type VARCHAR(30) NOT NULL,
    day_of_week VARCHAR(20) NOT NULL,
    schedule_days VARCHAR(120),
    start_time TIME NOT NULL,
    duration_minutes INTEGER NOT NULL,
    max_participants INTEGER NOT NULL,
    recurrence_interval_weeks INTEGER NOT NULL DEFAULT 1,
    repeat_until DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    trainer_id VARCHAR(36) NOT NULL,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    CONSTRAINT pk_training_classes PRIMARY KEY (id),
    CONSTRAINT fk_training_class_trainer_base FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id) ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS idx_training_class_trainer_active ON training_classes(trainer_id, active);
CREATE INDEX IF NOT EXISTS idx_training_class_day_time ON training_classes(day_of_week, start_time);CREATE TABLE IF NOT EXISTS class_enrollments (
    id VARCHAR(36) NOT NULL,
    class_id VARCHAR(36) NOT NULL,
    client_id VARCHAR(36) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    status VARCHAR(20) NOT NULL,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    CONSTRAINT pk_class_enrollments PRIMARY KEY (id),
    CONSTRAINT fk_class_enrollment_class_base FOREIGN KEY (class_id) REFERENCES training_classes(id) ON DELETE CASCADE,
    CONSTRAINT fk_class_enrollment_client_base FOREIGN KEY (client_id) REFERENCES client_profiles(id) ON DELETE CASCADE,
    CONSTRAINT uk_class_enrollment_class_client UNIQUE (class_id, client_id)
);
CREATE INDEX IF NOT EXISTS idx_class_enrollment_class ON class_enrollments(class_id);
CREATE INDEX IF NOT EXISTS idx_class_enrollment_client ON class_enrollments(client_id);
