-- Product expansion foundation: commercial growth, running, community, gamification,
-- digital products, recurring billing orchestration and retention intelligence.
-- External payment execution is intentionally separated from this schema.

CREATE TABLE IF NOT EXISTS growth_leads (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(160) NOT NULL,
    email VARCHAR(180),
    phone VARCHAR(30),
    source VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    estimated_value NUMERIC(12,2),
    next_action_at TIMESTAMP,
    notes TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public_trainer_profiles (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL UNIQUE REFERENCES trainer_profiles(id),
    slug VARCHAR(100) NOT NULL UNIQUE,
    headline VARCHAR(180),
    bio TEXT,
    specialties TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    contact_url VARCHAR(500),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS community_posts (
    id VARCHAR(36) PRIMARY KEY,
    author_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    trainer_id VARCHAR(36) REFERENCES trainer_profiles(id),
    content TEXT NOT NULL,
    visibility VARCHAR(30) NOT NULL DEFAULT 'COMMUNITY',
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS community_comments (
    id VARCHAR(36) PRIMARY KEY,
    post_id VARCHAR(36) NOT NULL REFERENCES community_posts(id) ON DELETE CASCADE,
    author_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    content TEXT NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS community_reactions (
    id VARCHAR(36) PRIMARY KEY,
    post_id VARCHAR(36) NOT NULL REFERENCES community_posts(id) ON DELETE CASCADE,
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    reaction_type VARCHAR(30) NOT NULL DEFAULT 'LIKE',
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_community_reaction_user_post UNIQUE (post_id,user_id,reaction_type)
);

CREATE TABLE IF NOT EXISTS challenges (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(160) NOT NULL,
    description TEXT,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    points INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_challenge_dates CHECK (ends_at > starts_at),
    CONSTRAINT ck_challenge_points CHECK (points >= 0)
);

CREATE TABLE IF NOT EXISTS challenge_participants (
    id VARCHAR(36) PRIMARY KEY,
    challenge_id VARCHAR(36) NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    progress NUMERIC(8,2) NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_challenge_participant UNIQUE (challenge_id,client_id),
    CONSTRAINT ck_challenge_progress CHECK (progress >= 0)
);

CREATE TABLE IF NOT EXISTS gamification_accounts (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL UNIQUE REFERENCES client_profiles(id),
    points BIGINT NOT NULL DEFAULT 0,
    level INTEGER NOT NULL DEFAULT 1,
    current_streak_days INTEGER NOT NULL DEFAULT 0,
    best_streak_days INTEGER NOT NULL DEFAULT 0,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_gamification_points CHECK (points >= 0),
    CONSTRAINT ck_gamification_level CHECK (level >= 1),
    CONSTRAINT ck_gamification_streak CHECK (current_streak_days >= 0 AND best_streak_days >= 0)
);

CREATE TABLE IF NOT EXISTS gamification_events (
    id VARCHAR(36) PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL REFERENCES gamification_accounts(id) ON DELETE CASCADE,
    event_type VARCHAR(60) NOT NULL,
    source_key VARCHAR(160),
    points INTEGER NOT NULL,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_gamification_event_points CHECK (points >= 0)
);

CREATE TABLE IF NOT EXISTS running_plans (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    name VARCHAR(160) NOT NULL,
    goal_type VARCHAR(50) NOT NULL,
    target_distance_km NUMERIC(8,2),
    target_time_seconds INTEGER,
    target_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_running_distance CHECK (target_distance_km IS NULL OR target_distance_km > 0),
    CONSTRAINT ck_running_target_time CHECK (target_time_seconds IS NULL OR target_time_seconds > 0)
);

CREATE TABLE IF NOT EXISTS running_sessions (
    id VARCHAR(36) PRIMARY KEY,
    plan_id VARCHAR(36) NOT NULL REFERENCES running_plans(id) ON DELETE CASCADE,
    week_number INTEGER NOT NULL,
    session_number INTEGER NOT NULL,
    scheduled_date DATE,
    session_type VARCHAR(50) NOT NULL,
    distance_km NUMERIC(8,2),
    target_pace_seconds_km INTEGER,
    duration_seconds INTEGER,
    rpe INTEGER,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    notes TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_running_session UNIQUE (plan_id,week_number,session_number),
    CONSTRAINT ck_running_week CHECK (week_number > 0),
    CONSTRAINT ck_running_session_number CHECK (session_number > 0),
    CONSTRAINT ck_running_distance_positive CHECK (distance_km IS NULL OR distance_km > 0),
    CONSTRAINT ck_running_pace_positive CHECK (target_pace_seconds_km IS NULL OR target_pace_seconds_km > 0),
    CONSTRAINT ck_running_duration_positive CHECK (duration_seconds IS NULL OR duration_seconds > 0),
    CONSTRAINT ck_running_rpe CHECK (rpe IS NULL OR rpe BETWEEN 1 AND 10)
);

CREATE TABLE IF NOT EXISTS retention_alerts (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
    alert_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    score NUMERIC(6,2),
    reason TEXT,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at TIMESTAMP,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_retention_score CHECK (score IS NULL OR score BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS digital_products (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    name VARCHAR(180) NOT NULL,
    description TEXT,
    product_type VARCHAR(30) NOT NULL,
    price NUMERIC(12,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_digital_product_price CHECK (price >= 0)
);

CREATE TABLE IF NOT EXISTS courses (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL REFERENCES trainer_profiles(id),
    product_id VARCHAR(36) UNIQUE REFERENCES digital_products(id),
    title VARCHAR(180) NOT NULL,
    description TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS course_lessons (
    id VARCHAR(36) PRIMARY KEY,
    course_id VARCHAR(36) NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    title VARCHAR(180) NOT NULL,
    content TEXT,
    position INTEGER NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_course_lesson_position UNIQUE (course_id,position),
    CONSTRAINT ck_course_lesson_position CHECK (position >= 0)
);

CREATE TABLE IF NOT EXISTS product_purchases (
    id VARCHAR(36) PRIMARY KEY,
    product_id VARCHAR(36) NOT NULL REFERENCES digital_products(id),
    buyer_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    payment_id VARCHAR(36),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    purchased_at TIMESTAMP,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS billing_schedules (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL REFERENCES users(id),
    membership_id VARCHAR(36),
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    interval_unit VARCHAR(20) NOT NULL,
    interval_count INTEGER NOT NULL DEFAULT 1,
    next_charge_at TIMESTAMP NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    provider VARCHAR(30),
    provider_subscription_id VARCHAR(180),
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_billing_amount CHECK (amount > 0),
    CONSTRAINT ck_billing_interval_count CHECK (interval_count > 0)
);

CREATE TABLE IF NOT EXISTS billing_attempts (
    id VARCHAR(36) PRIMARY KEY,
    schedule_id VARCHAR(36) NOT NULL REFERENCES billing_schedules(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(180) NOT NULL UNIQUE,
    amount NUMERIC(12,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    provider_reference VARCHAR(180),
    attempted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    next_retry_at TIMESTAMP,
    failure_reason VARCHAR(500),
    CONSTRAINT ck_billing_attempt_amount CHECK (amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_growth_leads_trainer_status ON growth_leads(trainer_id,status,next_action_at);
CREATE INDEX IF NOT EXISTS idx_community_posts_trainer_date ON community_posts(trainer_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_community_comments_post_date ON community_comments(post_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_challenge_participants_client ON challenge_participants(client_id,joined_at DESC);
CREATE INDEX IF NOT EXISTS idx_gamification_events_account_date ON gamification_events(account_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_running_plans_client_active ON running_plans(client_id,active);
CREATE INDEX IF NOT EXISTS idx_running_sessions_plan_date ON running_sessions(plan_id,scheduled_date);
CREATE INDEX IF NOT EXISTS idx_retention_alerts_trainer_open ON retention_alerts(trainer_id,resolved,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_product_purchases_buyer_date ON product_purchases(buyer_user_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_billing_schedules_due ON billing_schedules(status,next_charge_at);
CREATE INDEX IF NOT EXISTS idx_billing_attempts_retry ON billing_attempts(status,next_retry_at);
