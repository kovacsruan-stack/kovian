-- Auditable staff-recorded payments for the tenant's own customers.
-- This does not imply provider settlement: only staff may record funds actually received offline.
ALTER TABLE customer_payment_charges
    ADD CONSTRAINT uq_customer_payment_charges_tenant_id UNIQUE (tenant_id, id);

CREATE TABLE customer_payment_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    charge_id UUID NOT NULL,
    event_type VARCHAR(32) NOT NULL
        CHECK (event_type IN ('CHARGE_CREATED', 'MANUAL_PAYMENT_RECORDED')),
    from_status VARCHAR(24)
        CHECK (from_status IS NULL OR from_status IN ('PENDING','REQUIRES_ACTION','AUTHORIZED','PAID','FAILED','CANCELLED','REFUNDED','PARTIALLY_REFUNDED','OVERDUE')),
    to_status VARCHAR(24) NOT NULL
        CHECK (to_status IN ('PENDING','REQUIRES_ACTION','AUTHORIZED','PAID','FAILED','CANCELLED','REFUNDED','PARTIALLY_REFUNDED','OVERDUE')),
    idempotency_key VARCHAR(160) NOT NULL
        CHECK (idempotency_key ~ '^[A-Za-z0-9._:-]{16,160}$'),
    actor_membership_id UUID NOT NULL,
    reference VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, charge_id)
        REFERENCES customer_payment_charges(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, actor_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_customer_payment_events_charge
    ON customer_payment_events(tenant_id, charge_id, created_at, id);

CREATE FUNCTION reject_customer_payment_event_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Customer payment events are immutable; record a compensating event instead.';
END;
$$;

CREATE TRIGGER trg_customer_payment_events_immutable
    BEFORE UPDATE OR DELETE ON customer_payment_events
    FOR EACH ROW EXECUTE FUNCTION reject_customer_payment_event_mutation();

COMMENT ON TABLE customer_payment_events IS
    'Append-only audit trail for tenant customer charges; staff-recorded payment entries are not provider-verified settlements.';
