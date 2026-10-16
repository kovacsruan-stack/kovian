-- A credit is consumed when the replacement appointment is confirmed.
-- If policy permits after a cancellation, staff append one auditable restore.
ALTER TABLE customer_makeup_credit_entries
    ADD CONSTRAINT chk_makeup_credit_restore_has_booking
    CHECK (entry_type <> 'RESTORE' OR booking_id IS NOT NULL);

ALTER TABLE customer_makeup_credit_entries
    ADD CONSTRAINT chk_makeup_credit_booking_event_quantity
    CHECK (entry_type NOT IN ('REDEMPTION', 'RESTORE') OR quantity = 1);

CREATE UNIQUE INDEX uq_makeup_credit_booking_restore
    ON customer_makeup_credit_entries(tenant_id, booking_id)
    WHERE entry_type = 'RESTORE';

CREATE FUNCTION validate_customer_makeup_credit_booking_event()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    booking_status TEXT;
    has_redemption BOOLEAN;
BEGIN
    IF NEW.entry_type = 'REDEMPTION' THEN
        SELECT status INTO booking_status
          FROM bookings
         WHERE tenant_id = NEW.tenant_id AND id = NEW.booking_id
           AND customer_id = NEW.customer_id
           AND starts_at > now()
         FOR UPDATE;
        IF booking_status IS DISTINCT FROM 'CONFIRMED' THEN
            RAISE EXCEPTION 'Make-up credits can only be applied to a future confirmed appointment for the same customer.';
        END IF;
    ELSIF NEW.entry_type = 'RESTORE' THEN
        SELECT status INTO booking_status
          FROM bookings
         WHERE tenant_id = NEW.tenant_id AND id = NEW.booking_id
           AND customer_id = NEW.customer_id
         FOR UPDATE;
        IF booking_status IS DISTINCT FROM 'CANCELLED' THEN
            RAISE EXCEPTION 'A make-up credit can only be restored for a cancelled appointment of the same customer.';
        END IF;

        SELECT EXISTS (
            SELECT 1 FROM customer_makeup_credit_entries
             WHERE tenant_id = NEW.tenant_id AND customer_id = NEW.customer_id
               AND booking_id = NEW.booking_id AND entry_type = 'REDEMPTION'
        ) INTO has_redemption;
        IF NOT has_redemption THEN
            RAISE EXCEPTION 'A cancelled appointment has no make-up credit redemption to restore.';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_validate_makeup_credit_booking_event
    BEFORE INSERT ON customer_makeup_credit_entries
    FOR EACH ROW EXECUTE FUNCTION validate_customer_makeup_credit_booking_event();
