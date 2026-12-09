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
