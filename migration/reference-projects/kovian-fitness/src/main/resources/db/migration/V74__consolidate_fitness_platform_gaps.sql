-- Consolidated benchmark gap foundation.
-- Covers capabilities observed across MFIT, Ion Periodization, TreinoAI, Prime Coaching,
-- Personal Fit, Hexfit and Tecnofit that were not represented by the existing aggregates.
-- Business logic, authorization and provider execution remain in application services.

CREATE TABLE IF NOT EXISTS client_documents (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    trainer_id VARCHAR(36) REFERENCES trainer_profiles(id),
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    storage_key VARCHAR(500) NOT NULL UNIQUE,
    category VARCHAR(50) NOT NULL DEFAULT 'OTHER',
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS workout_presets (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(180) NOT NULL,
    description TEXT,
    visibility VARCHAR(30) NOT NULL DEFAULT 'PRIVATE',
    payload JSONB NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS exercise_media (
    id VARCHAR(36) PRIMARY KEY,
    exercise_id VARCHAR(36) NOT NULL REFERENCES exercises(id) ON DELETE CASCADE,
    media_type VARCHAR(30) NOT NULL,
    url VARCHAR(1000) NOT NULL,
    title VARCHAR(180),
    position INTEGER NOT NULL DEFAULT 0,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_exercise_media_position CHECK (position >= 0)
);

CREATE TABLE IF NOT EXISTS client_extra_workouts (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    workout_plan_id VARCHAR(36) REFERENCES workout_plans(id),
    scheduled_at TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    notes TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS client_checkins (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    trainer_id VARCHAR(36) REFERENCES trainer_profiles(id),
    mood INTEGER,
    energy INTEGER,
    sleep_quality INTEGER,
    soreness INTEGER,
    stress INTEGER,
    notes TEXT,
    checkin_date DATE NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_checkin_mood CHECK (mood IS NULL OR mood BETWEEN 1 AND 5),
    CONSTRAINT ck_checkin_energy CHECK (energy IS NULL OR energy BETWEEN 1 AND 5),
    CONSTRAINT ck_checkin_sleep CHECK (sleep_quality IS NULL OR sleep_quality BETWEEN 1 AND 5),
    CONSTRAINT ck_checkin_soreness CHECK (soreness IS NULL OR soreness BETWEEN 1 AND 5),
    CONSTRAINT ck_checkin_stress CHECK (stress IS NULL OR stress BETWEEN 1 AND 5)
);

CREATE TABLE IF NOT EXISTS client_benefits (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(180) NOT NULL,
    description TEXT,
    partner_name VARCHAR(180),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS benefit_redemptions (
    id VARCHAR(36) PRIMARY KEY,
    benefit_id VARCHAR(36) NOT NULL REFERENCES client_benefits(id),
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    redeemed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    code VARCHAR(120)
);

CREATE TABLE IF NOT EXISTS team_roles_permissions (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    role_name VARCHAR(80) NOT NULL,
    permissions JSONB NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_team_role_trainer_name UNIQUE (trainer_id,role_name)
);

CREATE TABLE IF NOT EXISTS team_members (
    id VARCHAR(36) PRIMARY KEY,
    owner_trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    role_id VARCHAR(36) REFERENCES team_roles_permissions(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    commission_rate NUMERIC(6,3),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_team_member_owner_user UNIQUE (owner_trainer_id,user_id),
    CONSTRAINT ck_team_commission CHECK (commission_rate IS NULL OR commission_rate BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS business_units (
    id VARCHAR(36) PRIMARY KEY,
    owner_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    name VARCHAR(180) NOT NULL,
    timezone VARCHAR(80) NOT NULL DEFAULT 'America/Sao_Paulo',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS wearable_integrations (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    provider VARCHAR(40) NOT NULL,
    external_account_id VARCHAR(180),
    encrypted_access_token TEXT,
    encrypted_refresh_token TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_synced_at TIMESTAMP,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_wearable_user_provider UNIQUE (user_id,provider)
);

CREATE TABLE IF NOT EXISTS wearable_metrics (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    provider VARCHAR(40) NOT NULL,
    measured_at TIMESTAMP NOT NULL,
    metric_type VARCHAR(60) NOT NULL,
    value NUMERIC(12,4) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    external_id VARCHAR(180),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sales_funnel_stages (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(100) NOT NULL,
    position INTEGER NOT NULL,
    probability NUMERIC(5,2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_sales_stage_trainer_position UNIQUE (trainer_id,position),
    CONSTRAINT ck_sales_stage_position CHECK (position >= 0),
    CONSTRAINT ck_sales_stage_probability CHECK (probability IS NULL OR probability BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS lead_stage_history (
    id VARCHAR(36) PRIMARY KEY,
    lead_id VARCHAR(36) NOT NULL REFERENCES growth_leads(id) ON DELETE CASCADE,
    stage_id VARCHAR(36) NOT NULL REFERENCES sales_funnel_stages(id),
    entered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    exited_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS business_expenses (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    description VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    due_date DATE,
    paid_at TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_business_expense_amount CHECK (amount > 0)
);

CREATE TABLE IF NOT EXISTS inventory_products (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(180) NOT NULL,
    sku VARCHAR(80),
    quantity INTEGER NOT NULL DEFAULT 0,
    minimum_quantity INTEGER NOT NULL DEFAULT 0,
    unit_price NUMERIC(12,2) NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_inventory_quantity CHECK (quantity >= 0),
    CONSTRAINT ck_inventory_minimum CHECK (minimum_quantity >= 0),
    CONSTRAINT ck_inventory_price CHECK (unit_price >= 0)
);

CREATE TABLE IF NOT EXISTS inventory_movements (
    id VARCHAR(36) PRIMARY KEY,
    product_id VARCHAR(36) NOT NULL REFERENCES inventory_products(id) ON DELETE CASCADE,
    quantity INTEGER NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    reference_id VARCHAR(36),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_inventory_movement_quantity CHECK (quantity <> 0)
);

CREATE TABLE IF NOT EXISTS social_content_templates (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) REFERENCES trainer_profiles(id),
    title VARCHAR(180) NOT NULL,
    content TEXT NOT NULL,
    platform VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS client_streaks (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL UNIQUE REFERENCES client_profiles(id),
    current_streak INTEGER NOT NULL DEFAULT 0,
    best_streak INTEGER NOT NULL DEFAULT 0,
    last_activity_date DATE,
    CONSTRAINT ck_client_streak_current CHECK (current_streak >= 0),
    CONSTRAINT ck_client_streak_best CHECK (best_streak >= 0)
);

CREATE INDEX IF NOT EXISTS idx_client_documents_client_date ON client_documents(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_exercise_media_exercise_position ON exercise_media(exercise_id,position);
CREATE INDEX IF NOT EXISTS idx_extra_workouts_client_date ON client_extra_workouts(client_id,scheduled_at DESC);
CREATE INDEX IF NOT EXISTS idx_checkins_client_date ON client_checkins(client_id,checkin_date DESC);
CREATE INDEX IF NOT EXISTS idx_benefit_redemptions_client_date ON benefit_redemptions(client_id,redeemed_at DESC);
CREATE INDEX IF NOT EXISTS idx_team_members_owner_active ON team_members(owner_trainer_id,active);
CREATE INDEX IF NOT EXISTS idx_wearable_metrics_user_date ON wearable_metrics(user_id,measured_at DESC);
CREATE INDEX IF NOT EXISTS idx_lead_stage_history_lead_date ON lead_stage_history(lead_id,entered_at DESC);
CREATE INDEX IF NOT EXISTS idx_business_expenses_trainer_due ON business_expenses(trainer_id,due_date,status);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_product_date ON inventory_movements(product_id,created_date DESC);
