-- Harden benchmark expansion data invariants and indexes.
DO $$
BEGIN
 IF EXISTS (SELECT 1 FROM business_expenses WHERE amount IS NULL OR amount<=0) THEN RAISE EXCEPTION 'Invalid business expenses'; END IF;
 IF EXISTS (SELECT 1 FROM inventory_products WHERE quantity<0 OR minimum_quantity<0 OR unit_price<0) THEN RAISE EXCEPTION 'Invalid inventory'; END IF;
 IF EXISTS (SELECT 1 FROM sales_funnel_stages WHERE position<0 OR probability IS NOT NULL AND (probability<0 OR probability>100)) THEN RAISE EXCEPTION 'Invalid funnel stages'; END IF;
 IF EXISTS (SELECT 1 FROM client_checkins WHERE mood IS NOT NULL AND (mood<1 OR mood>5) OR energy IS NOT NULL AND (energy<1 OR energy>5) OR sleep_quality IS NOT NULL AND (sleep_quality<1 OR sleep_quality>5) OR soreness IS NOT NULL AND (soreness<1 OR soreness>5) OR stress IS NOT NULL AND (stress<1 OR stress>5)) THEN RAISE EXCEPTION 'Invalid checkins'; END IF;
END $$;

ALTER TABLE business_expenses ADD CONSTRAINT ck_business_expense_status CHECK (status IN ('PENDING','PAID','CANCELLED')) NOT VALID;
ALTER TABLE business_expenses VALIDATE CONSTRAINT ck_business_expense_status;

ALTER TABLE client_extra_workouts ADD CONSTRAINT ck_extra_workout_status CHECK (status IN ('AVAILABLE','SCHEDULED','COMPLETED','CANCELLED')) NOT VALID;
ALTER TABLE client_extra_workouts VALIDATE CONSTRAINT ck_extra_workout_status;

ALTER TABLE wearable_metrics ADD CONSTRAINT ck_wearable_metric_value_finite CHECK (value = value) NOT VALID;
ALTER TABLE wearable_metrics VALIDATE CONSTRAINT ck_wearable_metric_value_finite;

ALTER TABLE team_members ADD CONSTRAINT ck_team_member_commission CHECK (commission_rate IS NULL OR commission_rate BETWEEN 0 AND 100) NOT VALID;
ALTER TABLE team_members VALIDATE CONSTRAINT ck_team_member_commission;

CREATE UNIQUE INDEX IF NOT EXISTS uq_benefit_redemption_client_benefit
 ON benefit_redemptions(client_id,benefit_id);

CREATE INDEX IF NOT EXISTS idx_growth_leads_trainer_status
 ON growth_leads(trainer_id,status,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_retention_alerts_trainer_unresolved
 ON retention_alerts(trainer_id,severity,created_date DESC)
 WHERE resolved=false;

CREATE INDEX IF NOT EXISTS idx_running_plans_trainer_active
 ON running_plans(trainer_id,active,target_date);

CREATE INDEX IF NOT EXISTS idx_wearable_metrics_user_type_date
 ON wearable_metrics(user_id,metric_type,measured_at DESC);

CREATE INDEX IF NOT EXISTS idx_business_expenses_trainer_status_due
 ON business_expenses(trainer_id,status,due_date);

CREATE INDEX IF NOT EXISTS idx_inventory_products_trainer_low_stock
 ON inventory_products(trainer_id,quantity,minimum_quantity)
 WHERE active=true;

CREATE INDEX IF NOT EXISTS idx_community_posts_created
 ON community_posts(created_date DESC);

CREATE INDEX IF NOT EXISTS idx_community_comments_post_created
 ON community_comments(post_id,created_date ASC);

CREATE INDEX IF NOT EXISTS idx_challenge_participants_challenge_progress
 ON challenge_participants(challenge_id,progress DESC);

CREATE INDEX IF NOT EXISTS idx_gamification_events_client_created
 ON gamification_events(account_id,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_billing_schedules_due
 ON billing_schedules(status,next_charge_at);

CREATE INDEX IF NOT EXISTS idx_billing_attempts_retry
 ON billing_attempts(status,next_retry_at);

CREATE INDEX IF NOT EXISTS idx_product_purchases_user_date
 ON product_purchases(buyer_user_id,purchased_at DESC);
