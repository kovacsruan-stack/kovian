-- Commercial, membership and platform billing invariants.
-- Existing bad data is rejected before constraints are introduced.

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM commercial_plans WHERE price IS NULL OR price <= 0) THEN
        RAISE EXCEPTION 'commercial_plans contains non-positive prices';
    END IF;
    IF EXISTS (SELECT 1 FROM memberships WHERE visits_left IS NOT NULL AND visits_left < 0) THEN
        RAISE EXCEPTION 'memberships contains negative visits_left';
    END IF;
    IF EXISTS (SELECT 1 FROM memberships WHERE start_date IS NOT NULL AND end_date IS NOT NULL AND end_date < start_date) THEN
        RAISE EXCEPTION 'memberships contains invalid date ranges';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM payments p
        JOIN memberships m ON m.id = p.membership_id
        WHERE p.client_id <> m.client_id
    ) THEN
        RAISE EXCEPTION 'payments contains membership/client ownership mismatches';
    END IF;
    IF EXISTS (SELECT 1 FROM payments WHERE amount IS NULL OR amount <= 0) THEN
        RAISE EXCEPTION 'payments contains non-positive amounts';
    END IF;
    IF EXISTS (SELECT 1 FROM payments WHERE payment_status = 'PAID' AND paid_at IS NULL) THEN
        RAISE EXCEPTION 'paid payments must have paid_at';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM platform_payments p
        JOIN platform_subscriptions s ON s.id = p.subscription_id
        WHERE p.user_id <> s.user_id
    ) THEN
        RAISE EXCEPTION 'platform_payments contains subscription/user ownership mismatches';
    END IF;
    IF EXISTS (SELECT 1 FROM platform_subscriptions WHERE monthly_price IS NULL OR monthly_price <= 0) THEN
        RAISE EXCEPTION 'platform_subscriptions contains non-positive prices';
    END IF;
    IF EXISTS (SELECT 1 FROM platform_subscriptions WHERE current_period_start IS NOT NULL AND current_period_end IS NOT NULL AND current_period_end <= current_period_start) THEN
        RAISE EXCEPTION 'platform_subscriptions contains invalid periods';
    END IF;
    IF EXISTS (SELECT 1 FROM platform_payments WHERE amount IS NULL OR amount <= 0) THEN
        RAISE EXCEPTION 'platform_payments contains non-positive amounts';
    END IF;
    IF EXISTS (SELECT 1 FROM platform_payments WHERE billing_period_start IS NOT NULL AND billing_period_end IS NOT NULL AND billing_period_end <= billing_period_start) THEN
        RAISE EXCEPTION 'platform_payments contains invalid billing periods';
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_commercial_plans_price_positive') THEN
        ALTER TABLE commercial_plans ADD CONSTRAINT ck_commercial_plans_price_positive CHECK (price > 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_memberships_visits_left_nonnegative') THEN
        ALTER TABLE memberships ADD CONSTRAINT ck_memberships_visits_left_nonnegative CHECK (visits_left >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_memberships_date_order') THEN
        ALTER TABLE memberships ADD CONSTRAINT ck_memberships_date_order CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_payments_amount_positive') THEN
        ALTER TABLE payments ADD CONSTRAINT ck_payments_amount_positive CHECK (amount > 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_payments_paid_at_consistency') THEN
        ALTER TABLE payments ADD CONSTRAINT ck_payments_paid_at_consistency CHECK ((payment_status = 'PAID') = (paid_at IS NOT NULL));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_platform_subscriptions_price_positive') THEN
        ALTER TABLE platform_subscriptions ADD CONSTRAINT ck_platform_subscriptions_price_positive CHECK (monthly_price > 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_platform_subscriptions_period_order') THEN
        ALTER TABLE platform_subscriptions ADD CONSTRAINT ck_platform_subscriptions_period_order CHECK (current_period_end IS NULL OR current_period_start IS NULL OR current_period_end > current_period_start);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_platform_payments_amount_positive') THEN
        ALTER TABLE platform_payments ADD CONSTRAINT ck_platform_payments_amount_positive CHECK (amount > 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_platform_payments_period_order') THEN
        ALTER TABLE platform_payments ADD CONSTRAINT ck_platform_payments_period_order CHECK (billing_period_end IS NULL OR billing_period_start IS NULL OR billing_period_end > billing_period_start);
    END IF;
END $$;

-- A payment's user must be the same user that owns its platform subscription.
CREATE UNIQUE INDEX IF NOT EXISTS uk_platform_subscription_id_user
    ON platform_subscriptions (id, user_id);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_platform_payment_subscription_user') THEN
        ALTER TABLE platform_payments
            ADD CONSTRAINT fk_platform_payment_subscription_user
            FOREIGN KEY (subscription_id, user_id)
            REFERENCES platform_subscriptions (id, user_id);
    END IF;
END $$;

-- A service payment linked to a membership must belong to that membership's client.
CREATE UNIQUE INDEX IF NOT EXISTS uk_membership_id_client
    ON memberships (id, client_id);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_payment_membership_client') THEN
        ALTER TABLE payments
            ADD CONSTRAINT fk_payment_membership_client
            FOREIGN KEY (membership_id, client_id)
            REFERENCES memberships (id, client_id);
    END IF;
END $$;
