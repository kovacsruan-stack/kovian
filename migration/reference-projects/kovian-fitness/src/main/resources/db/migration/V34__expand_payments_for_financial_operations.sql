ALTER TABLE payments ADD COLUMN IF NOT EXISTS payment_method VARCHAR(30);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS due_date TIMESTAMP;
ALTER TABLE payments ADD COLUMN IF NOT EXISTS paid_at TIMESTAMP;
ALTER TABLE payments ADD COLUMN IF NOT EXISTS description VARCHAR(500);
UPDATE payments SET payment_method = 'CRYPTO' WHERE payment_method IS NULL;
ALTER TABLE payments ALTER COLUMN payment_method SET DEFAULT 'OTHER';
ALTER TABLE payments ALTER COLUMN payment_method SET NOT NULL;
DROP INDEX IF EXISTS uk_payments_membership_id;
ALTER TABLE payments DROP CONSTRAINT IF EXISTS payments_membership_id_key;
CREATE INDEX IF NOT EXISTS idx_payments_client_status_due ON payments(client_id, payment_status, due_date);
CREATE INDEX IF NOT EXISTS idx_payments_membership ON payments(membership_id);
CREATE TABLE IF NOT EXISTS financial_settings (
    id VARCHAR(255) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    trainer_id VARCHAR(255) NOT NULL UNIQUE,
    pix_key VARCHAR(255),
    pix_holder_name VARCHAR(160),
    bank_name VARCHAR(160),
    bank_holder_name VARCHAR(160),
    iban VARCHAR(80),
    bic_swift VARCHAR(40),
    bank_instructions VARCHAR(1000),
    default_currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    CONSTRAINT fk_financial_settings_trainer FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id)
);
