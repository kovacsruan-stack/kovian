DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_bookings_tenant_id_id'
    ) THEN
        ALTER TABLE bookings ADD CONSTRAINT uq_bookings_tenant_id_id UNIQUE (tenant_id, id);
    END IF;
END $$;

CREATE TABLE schedulable_resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    name VARCHAR(160) NOT NULL,
    resource_type VARCHAR(32) NOT NULL CHECK (resource_type IN ('PROFESSIONAL','ROOM','CHAIR','EQUIPMENT','VEHICLE','COURT','CUSTOM')),
    unit_name VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, resource_type, name)
);
CREATE INDEX idx_schedulable_resources_tenant_type_active
    ON schedulable_resources(tenant_id, resource_type, active, name);

CREATE TABLE booking_resource_assignments (
    tenant_id UUID NOT NULL,
    booking_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, booking_id, resource_id),
    FOREIGN KEY (tenant_id, booking_id) REFERENCES bookings(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, resource_id) REFERENCES schedulable_resources(tenant_id, id) ON DELETE RESTRICT
);
CREATE INDEX idx_booking_resource_assignments_resource
    ON booking_resource_assignments(tenant_id, resource_id, booking_id);

COMMENT ON TABLE schedulable_resources IS
    'Tenant-scoped universal resources that can be assigned to bookings: staff, rooms, chairs, equipment, vehicles, courts or custom resources.';
COMMENT ON TABLE booking_resource_assignments IS
    'Resources reserved by a booking. Assignments are changed only through the scheduling API, which locks resources and checks interval conflicts transactionally.';

CREATE TABLE tenant_business_hours (
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 1 AND 7),
    is_open BOOLEAN NOT NULL DEFAULT TRUE,
    opens_at TIME,
    closes_at TIME,
    slot_interval_minutes INTEGER NOT NULL DEFAULT 30 CHECK (slot_interval_minutes BETWEEN 5 AND 480),
    buffer_minutes INTEGER NOT NULL DEFAULT 0 CHECK (buffer_minutes BETWEEN 0 AND 240),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, weekday),
    CHECK ((is_open = FALSE AND opens_at IS NULL AND closes_at IS NULL)
        OR (is_open = TRUE AND opens_at IS NOT NULL AND closes_at IS NOT NULL AND closes_at > opens_at))
);

CREATE TABLE tenant_calendar_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    exception_date DATE NOT NULL,
    is_closed BOOLEAN NOT NULL DEFAULT TRUE,
    opens_at TIME,
    closes_at TIME,
    reason VARCHAR(240),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, exception_date),
    CHECK ((is_closed = TRUE AND opens_at IS NULL AND closes_at IS NULL)
        OR (is_closed = FALSE AND opens_at IS NOT NULL AND closes_at IS NOT NULL AND closes_at > opens_at))
);
CREATE INDEX ix_calendar_exceptions_tenant_date ON tenant_calendar_exceptions (tenant_id, exception_date);

CREATE TABLE tenant_timezone_settings (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    timezone_id VARCHAR(80) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (length(timezone_id) BETWEEN 1 AND 80)
);
CREATE INDEX idx_tenant_timezone_settings_timezone ON tenant_timezone_settings(timezone_id);
COMMENT ON TABLE tenant_timezone_settings IS
    'IANA timezone used for local business hours, calendar exceptions and availability slots per tenant.';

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

-- Supports bounded cleanup of old hashed-client throttling rows without scanning the full table.
CREATE INDEX idx_public_booking_rate_limits_window_started
    ON public_booking_rate_limits(window_started_at);
