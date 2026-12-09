-- Idempotent compatibility DDL for the current legacy production database.
-- Flyway remains disabled in prod while the existing database history is reconciled.
-- Existing nullable columns are backfilled before Hibernate validates/updates constraints.

ALTER TABLE IF EXISTS users
    ADD COLUMN IF NOT EXISTS contact_email VARCHAR(180),
    ADD COLUMN IF NOT EXISTS phone VARCHAR(30),
    ADD COLUMN IF NOT EXISTS whatsapp VARCHAR(30),
    ADD COLUMN IF NOT EXISTS instagram VARCHAR(120),
    ADD COLUMN IF NOT EXISTS preferred_language VARCHAR(10),
    ADD COLUMN IF NOT EXISTS promotional_communication BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS profile_photo_data BYTEA,
    ADD COLUMN IF NOT EXISTS profile_photo_content_type VARCHAR(80);

UPDATE users
SET promotional_communication = FALSE
WHERE promotional_communication IS NULL;

ALTER TABLE IF EXISTS users
    ALTER COLUMN promotional_communication SET DEFAULT FALSE,
    ALTER COLUMN promotional_communication SET NOT NULL;

ALTER TABLE IF EXISTS client_profiles
    ADD COLUMN IF NOT EXISTS minor BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS country_code VARCHAR(2),
    ADD COLUMN IF NOT EXISTS student_group_id VARCHAR(36),
    ADD COLUMN IF NOT EXISTS guardian_name VARCHAR(160),
    ADD COLUMN IF NOT EXISTS guardian_phone VARCHAR(30),
    ADD COLUMN IF NOT EXISTS guardian_birth_date DATE;

UPDATE client_profiles
SET minor = FALSE
WHERE minor IS NULL;

ALTER TABLE IF EXISTS client_profiles
    ALTER COLUMN minor SET DEFAULT FALSE,
    ALTER COLUMN minor SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_client_country ON client_profiles (country_code);
CREATE INDEX IF NOT EXISTS idx_client_group ON client_profiles (student_group_id);


ALTER TABLE IF EXISTS workout_logs
    ADD COLUMN IF NOT EXISTS workout_plan_exercise_id VARCHAR(36);

ALTER TABLE IF EXISTS workout_logs
    DROP CONSTRAINT IF EXISTS fk_workout_logs_plan_exercise;

ALTER TABLE IF EXISTS workout_logs
    ADD CONSTRAINT fk_workout_logs_plan_exercise
    FOREIGN KEY (workout_plan_exercise_id)
    REFERENCES workout_plan_exercises(id);

CREATE INDEX IF NOT EXISTS idx_wlog_plan_exercise
    ON workout_logs (workout_plan_exercise_id);


CREATE TABLE IF NOT EXISTS platform_subscriptions (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    user_id VARCHAR(36) NOT NULL,
    subscription_status VARCHAR(20) NOT NULL,
    monthly_price NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    current_period_start TIMESTAMP,
    current_period_end TIMESTAMP,
    cancelled_at TIMESTAMP,
    CONSTRAINT fk_platform_subscription_user
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX IF NOT EXISTS idx_platform_subscription_user_status
    ON platform_subscriptions(user_id, subscription_status);

CREATE INDEX IF NOT EXISTS idx_platform_subscription_period_end
    ON platform_subscriptions(current_period_end);

CREATE INDEX IF NOT EXISTS idx_platform_subscription_status
    ON platform_subscriptions(subscription_status);


ALTER TABLE IF EXISTS commercial_plans
    ADD COLUMN IF NOT EXISTS trainer_id VARCHAR(36);

UPDATE commercial_plans cp
SET trainer_id = tp.id
FROM trainer_profiles tp
WHERE cp.trainer_id IS NULL
  AND cp.created_by = tp.user_id;

ALTER TABLE IF EXISTS commercial_plans
    DROP CONSTRAINT IF EXISTS fk_commercial_plan_trainer;

ALTER TABLE IF EXISTS commercial_plans
    ADD CONSTRAINT fk_commercial_plan_trainer
    FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id);

CREATE INDEX IF NOT EXISTS idx_commercial_plan_trainer
    ON commercial_plans(trainer_id);


CREATE TABLE IF NOT EXISTS platform_payments (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    user_id VARCHAR(36) NOT NULL,
    subscription_id VARCHAR(36) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    payment_status VARCHAR(20) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    due_date TIMESTAMP NOT NULL,
    paid_at TIMESTAMP,
    billing_period_start TIMESTAMP,
    billing_period_end TIMESTAMP,
    description VARCHAR(500),
    transaction_reference VARCHAR(180),
    CONSTRAINT fk_platform_payment_user
        FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_platform_payment_subscription
        FOREIGN KEY (subscription_id) REFERENCES platform_subscriptions(id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_platform_payment_transaction_reference
    ON platform_payments(transaction_reference)
    WHERE transaction_reference IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_platform_payment_user
    ON platform_payments(user_id);

CREATE INDEX IF NOT EXISTS idx_platform_payment_subscription
    ON platform_payments(subscription_id);

CREATE INDEX IF NOT EXISTS idx_platform_payment_status
    ON platform_payments(payment_status);

CREATE INDEX IF NOT EXISTS idx_platform_payment_due_date
    ON platform_payments(due_date);


-- Internal communication compatibility for legacy production databases.
CREATE TABLE IF NOT EXISTS conversations (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    user_a_id VARCHAR(36) NOT NULL,
    user_b_id VARCHAR(36) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_conversation_user_a FOREIGN KEY(user_a_id) REFERENCES users(id),
    CONSTRAINT fk_conversation_user_b FOREIGN KEY(user_b_id) REFERENCES users(id)
);

CREATE INDEX IF NOT EXISTS idx_conversation_user_a ON conversations(user_a_id);
CREATE INDEX IF NOT EXISTS idx_conversation_user_b ON conversations(user_b_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_conversation_users
    ON conversations(LEAST(user_a_id,user_b_id), GREATEST(user_a_id,user_b_id));

CREATE TABLE IF NOT EXISTS chat_messages (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    conversation_id VARCHAR(36) NOT NULL,
    sender_id VARCHAR(36) NOT NULL,
    content TEXT NOT NULL,
    read_at TIMESTAMP,
    CONSTRAINT fk_chat_message_conversation FOREIGN KEY(conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_message_sender FOREIGN KEY(sender_id) REFERENCES users(id)
);

CREATE INDEX IF NOT EXISTS idx_chat_message_conversation_created
    ON chat_messages(conversation_id, created_date DESC);
