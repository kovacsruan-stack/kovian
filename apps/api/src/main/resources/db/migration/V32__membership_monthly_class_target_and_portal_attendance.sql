-- Monthly class quota is contractual and optional for legacy plans.
ALTER TABLE membership_contracts
    ADD COLUMN monthly_class_target INTEGER;

ALTER TABLE membership_contracts
    ADD CONSTRAINT ck_membership_contracts_monthly_class_target
    CHECK (monthly_class_target IS NULL OR monthly_class_target BETWEEN 1 AND 500);

-- Efficiently retrieve attended or missed classes for one customer and calendar month.
CREATE INDEX idx_bookings_portal_attendance
    ON bookings (tenant_id, customer_id, starts_at DESC)
    WHERE status IN ('COMPLETED', 'NO_SHOW');

CREATE INDEX idx_session_enrollments_portal_attendance
    ON session_enrollments (tenant_id, customer_id, session_id)
    WHERE status IN ('ATTENDED', 'NO_SHOW');
