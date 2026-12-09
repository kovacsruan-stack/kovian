-- Backfill legacy paid payments before V67 billing invariants.
UPDATE payments
SET paid_at = COALESCE(paid_at, payment_date)
WHERE payment_status = 'PAID'
  AND paid_at IS NULL;
