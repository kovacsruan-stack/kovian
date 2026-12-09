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
