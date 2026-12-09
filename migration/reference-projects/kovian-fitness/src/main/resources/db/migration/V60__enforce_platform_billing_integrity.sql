DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM platform_subscriptions
        WHERE subscription_status IN ('ACTIVE', 'PENDING')
        GROUP BY user_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'platform_subscriptions contains multiple ACTIVE/PENDING subscriptions for the same user; resolve duplicates before enforcing the unique index';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM platform_payments
        WHERE payment_status = 'PENDING'
        GROUP BY subscription_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'platform_payments contains multiple PENDING payments for the same subscription; resolve duplicates before enforcing the unique index';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_platform_subscription_user_active_pending
    ON platform_subscriptions (user_id)
    WHERE subscription_status IN ('ACTIVE', 'PENDING');

CREATE UNIQUE INDEX IF NOT EXISTS uk_platform_payment_subscription_pending
    ON platform_payments (subscription_id)
    WHERE payment_status = 'PENDING';
