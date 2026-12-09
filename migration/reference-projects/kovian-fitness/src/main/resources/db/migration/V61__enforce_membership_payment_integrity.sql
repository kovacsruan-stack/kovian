DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM payments
        WHERE payment_status = 'PENDING'
          AND membership_id IS NOT NULL
        GROUP BY membership_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'payments contains multiple PENDING payments for the same membership; resolve duplicates before enforcing the unique index';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_payments_membership_pending
    ON payments (membership_id)
    WHERE payment_status = 'PENDING'
      AND membership_id IS NOT NULL;
