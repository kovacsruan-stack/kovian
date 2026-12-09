-- Backfill legacy paid payments on databases that already passed the historical V67 gate.
UPDATE payments
SET paid_at = COALESCE(paid_at, payment_date)
WHERE payment_status = 'PAID'
  AND paid_at IS NULL;
