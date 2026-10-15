CREATE TABLE tenant_public_booking_settings (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    max_days_ahead INTEGER NOT NULL DEFAULT 90 CHECK (max_days_ahead BETWEEN 1 AND 366),
    minimum_notice_minutes INTEGER NOT NULL DEFAULT 60 CHECK (minimum_notice_minutes BETWEEN 0 AND 10080),
    hold_minutes INTEGER NOT NULL DEFAULT 5 CHECK (hold_minutes BETWEEN 2 AND 15),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE public_booking_holds (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    service_id UUID NOT NULL,
    resource_id UUID,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    customer_name VARCHAR(180) NOT NULL,
    customer_email VARCHAR(320),
    customer_phone VARCHAR(40) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'HELD' CHECK (status IN ('HELD','CONFIRMED','EXPIRED','CANCELLED')),
    expires_at TIMESTAMPTZ NOT NULL,
    booking_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    UNIQUE (tenant_id, idempotency_key),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, service_id) REFERENCES services(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, resource_id) REFERENCES schedulable_resources(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, booking_id) REFERENCES bookings(tenant_id, id) ON DELETE RESTRICT
);
CREATE INDEX idx_public_booking_holds_active_resource
    ON public_booking_holds(tenant_id, resource_id, starts_at, ends_at, expires_at)
    WHERE status = 'HELD';
CREATE INDEX idx_public_booking_holds_expiry ON public_booking_holds(expires_at) WHERE status = 'HELD';

CREATE TABLE public_booking_rate_limits (
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_hash CHAR(64) NOT NULL,
    window_started_at TIMESTAMPTZ NOT NULL,
    request_count INTEGER NOT NULL CHECK (request_count >= 1),
    PRIMARY KEY (tenant_id, client_hash)
);
COMMENT ON TABLE public_booking_holds IS
    'Short-lived public scheduling holds. Token hashes are stored, never raw bearer tokens; expired holds stop reserving slots even before cleanup.';
COMMENT ON TABLE public_booking_rate_limits IS
    'Database-backed per-tenant client throttling for public booking endpoints; client addresses are stored only as SHA-256 hashes.';