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
