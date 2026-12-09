-- Business finance integrity and reporting indexes.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM business_expenses WHERE amount<=0) THEN RAISE EXCEPTION 'Invalid expense amount'; END IF;
 IF EXISTS(SELECT 1 FROM business_expenses WHERE status='PAID' AND paid_at IS NULL) THEN RAISE EXCEPTION 'Paid expense without paid_at'; END IF;
 IF EXISTS(SELECT 1 FROM business_expenses WHERE status<>'PAID' AND paid_at IS NOT NULL) THEN RAISE EXCEPTION 'Unpaid expense with paid_at'; END IF;
END $$;

ALTER TABLE business_expenses ADD CONSTRAINT ck_business_expense_paid_consistency
 CHECK ((status='PAID')=(paid_at IS NOT NULL)) NOT VALID;
ALTER TABLE business_expenses VALIDATE CONSTRAINT ck_business_expense_paid_consistency;

CREATE INDEX IF NOT EXISTS idx_business_expenses_finance
 ON business_expenses(trainer_id,paid_at,due_date);

CREATE INDEX IF NOT EXISTS idx_payments_finance_paid
 ON payments(membership_id,payment_status,paid_at DESC);

CREATE INDEX IF NOT EXISTS idx_platform_payments_finance
 ON platform_payments(subscription_id,payment_status,billing_period_start DESC);

CREATE INDEX IF NOT EXISTS idx_memberships_finance_trainer
 ON memberships(client_id,start_date,end_date);
