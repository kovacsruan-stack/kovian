ALTER TABLE payment_gateway_transactions ADD COLUMN IF NOT EXISTS refunded_at TIMESTAMP;
CREATE INDEX IF NOT EXISTS idx_gateway_tx_refunded ON payment_gateway_transactions(refunded_at);
