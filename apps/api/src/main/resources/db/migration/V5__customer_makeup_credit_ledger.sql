-- Makeup-session entitlements are an auditable operational ledger, separate from cash/finance.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_bookings_tenant_id_id'
    ) THEN
        ALTER TABLE bookings ADD CONSTRAINT uq_bookings_tenant_id_id UNIQUE (tenant_id, id);
    END IF;
END $$;

CREATE TABLE customer_makeup_credit_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    booking_id UUID,
    entry_type VARCHAR(24) NOT NULL
        CHECK (entry_type IN ('GRANT', 'REDEMPTION', 'RESTORE', 'ADJUSTMENT', 'EXPIRY')),
    direction SMALLINT NOT NULL CHECK (direction IN (-1, 1)),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 1000),
    reason VARCHAR(240) NOT NULL CHECK (length(btrim(reason)) BETWEEN 2 AND 240),
    idempotency_key VARCHAR(160) NOT NULL
        CHECK (idempotency_key ~ '^[A-Za-z0-9._:-]{16,160}$'),
    actor_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customers(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, booking_id)
        REFERENCES bookings(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, actor_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CHECK (entry_type <> 'REDEMPTION' OR (booking_id IS NOT NULL AND direction = -1)),
    CHECK (entry_type NOT IN ('GRANT', 'RESTORE') OR direction = 1),
    CHECK (entry_type <> 'EXPIRY' OR direction = -1)
);

CREATE UNIQUE INDEX uq_makeup_credit_booking_redemption
    ON customer_makeup_credit_entries(tenant_id, booking_id)
    WHERE entry_type = 'REDEMPTION';

CREATE INDEX idx_makeup_credit_customer_history
    ON customer_makeup_credit_entries(tenant_id, customer_id, created_at DESC, id DESC);

COMMENT ON TABLE customer_makeup_credit_entries IS
    'Append-only, tenant-scoped service entitlement ledger. Entries are not money and never affect the financial ledger.';


CREATE FUNCTION reject_customer_makeup_credit_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Make-up credit ledger entries are immutable; append a compensating event instead.';
END;
$$;

CREATE TRIGGER trg_customer_makeup_credit_entries_immutable
    BEFORE UPDATE OR DELETE ON customer_makeup_credit_entries
    FOR EACH ROW EXECUTE FUNCTION reject_customer_makeup_credit_mutation();
