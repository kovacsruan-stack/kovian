-- Align expansion ownership columns for row-level authorization.
ALTER TABLE IF EXISTS lead_stage_history ADD COLUMN IF NOT EXISTS trainer_id VARCHAR(36);
UPDATE lead_stage_history h SET trainer_id = l.trainer_id FROM growth_leads l WHERE h.lead_id=l.id AND h.trainer_id IS NULL;
ALTER TABLE IF EXISTS lead_stage_history ALTER COLUMN trainer_id SET NOT NULL;
ALTER TABLE IF EXISTS lead_stage_history ADD CONSTRAINT fk_lead_stage_history_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id);
CREATE INDEX IF NOT EXISTS idx_lead_stage_history_trainer ON lead_stage_history(trainer_id,entered_at DESC);

ALTER TABLE IF EXISTS inventory_movements ADD COLUMN IF NOT EXISTS trainer_id VARCHAR(36);
UPDATE inventory_movements m SET trainer_id = p.trainer_id FROM inventory_products p WHERE m.product_id=p.id AND m.trainer_id IS NULL;
ALTER TABLE IF EXISTS inventory_movements ALTER COLUMN trainer_id SET NOT NULL;
ALTER TABLE IF EXISTS inventory_movements ADD CONSTRAINT fk_inventory_movements_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_trainer ON inventory_movements(trainer_id,created_date DESC);

ALTER TABLE IF EXISTS business_units ADD COLUMN IF NOT EXISTS user_id VARCHAR(36);
UPDATE business_units SET user_id=owner_user_id WHERE user_id IS NULL;
ALTER TABLE IF EXISTS business_units ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE IF EXISTS business_units ADD CONSTRAINT fk_business_units_user FOREIGN KEY (user_id) REFERENCES users(id);
CREATE INDEX IF NOT EXISTS idx_business_units_user_active ON business_units(user_id,active);

ALTER TABLE IF EXISTS billing_attempts ADD COLUMN IF NOT EXISTS user_id VARCHAR(36);
UPDATE billing_attempts a SET user_id=s.user_id FROM billing_schedules s WHERE a.schedule_id=s.id AND a.user_id IS NULL;
ALTER TABLE IF EXISTS billing_attempts ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE IF EXISTS billing_attempts ADD CONSTRAINT fk_billing_attempts_user FOREIGN KEY (user_id) REFERENCES users(id);
CREATE INDEX IF NOT EXISTS idx_billing_attempts_user_status ON billing_attempts(user_id,status,next_retry_at);

ALTER TABLE IF EXISTS product_purchases ADD COLUMN IF NOT EXISTS user_id VARCHAR(36);
UPDATE product_purchases SET user_id=buyer_user_id WHERE user_id IS NULL;
ALTER TABLE IF EXISTS product_purchases ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE IF EXISTS product_purchases ADD CONSTRAINT fk_product_purchases_user FOREIGN KEY (user_id) REFERENCES users(id);
CREATE INDEX IF NOT EXISTS idx_product_purchases_user ON product_purchases(user_id,created_date DESC);

ALTER TABLE IF EXISTS gamification_events ADD COLUMN IF NOT EXISTS client_id VARCHAR(36);
UPDATE gamification_events e SET client_id=a.client_id FROM gamification_accounts a WHERE e.account_id=a.id AND e.client_id IS NULL;
ALTER TABLE IF EXISTS gamification_events ALTER COLUMN client_id SET NOT NULL;
ALTER TABLE IF EXISTS gamification_events ADD CONSTRAINT fk_gamification_events_client FOREIGN KEY (client_id) REFERENCES client_profiles(id);
CREATE INDEX IF NOT EXISTS idx_gamification_events_client_date ON gamification_events(client_id,created_date DESC);

ALTER TABLE IF EXISTS course_lessons ADD COLUMN IF NOT EXISTS trainer_id VARCHAR(36);
UPDATE course_lessons l SET trainer_id=c.trainer_id FROM courses c WHERE l.course_id=c.id AND l.trainer_id IS NULL;
ALTER TABLE IF EXISTS course_lessons ALTER COLUMN trainer_id SET NOT NULL;
ALTER TABLE IF EXISTS course_lessons ADD CONSTRAINT fk_course_lessons_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id);
CREATE INDEX IF NOT EXISTS idx_course_lessons_trainer_position ON course_lessons(trainer_id,position);

ALTER TABLE IF EXISTS community_comments ADD COLUMN IF NOT EXISTS user_id VARCHAR(36);
UPDATE community_comments SET user_id=author_user_id WHERE user_id IS NULL;
ALTER TABLE IF EXISTS community_comments ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE IF EXISTS community_comments ADD CONSTRAINT fk_community_comments_user FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE IF EXISTS running_sessions ADD COLUMN IF NOT EXISTS client_id VARCHAR(36);
UPDATE running_sessions s SET client_id=p.client_id FROM running_plans p WHERE s.plan_id=p.id AND s.client_id IS NULL;
ALTER TABLE IF EXISTS running_sessions ALTER COLUMN client_id SET NOT NULL;
ALTER TABLE IF EXISTS running_sessions ADD CONSTRAINT fk_running_sessions_client FOREIGN KEY (client_id) REFERENCES client_profiles(id);
CREATE INDEX IF NOT EXISTS idx_running_sessions_client_date ON running_sessions(client_id,scheduled_date DESC);
