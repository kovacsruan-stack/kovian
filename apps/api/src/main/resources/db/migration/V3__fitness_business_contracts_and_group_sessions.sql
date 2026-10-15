-- Business memberships are contracts; payment events and balances remain owned by kovian-finance.
CREATE TABLE membership_contracts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    customer_id UUID NOT NULL,
    plan_name VARCHAR(180) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('PENDING', 'ACTIVE', 'FROZEN', 'EXPIRED', 'CANCELLED')),
    billing_interval VARCHAR(24) NOT NULL DEFAULT 'MONTHLY'
        CHECK (billing_interval IN ('ONE_TIME', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'YEARLY')),
    agreed_price NUMERIC(12,2) NOT NULL CHECK (agreed_price >= 0),
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    starts_on DATE NOT NULL,
    ends_on DATE,
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_on IS NULL OR ends_on >= starts_on),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customers(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_membership_contracts_tenant_status
    ON membership_contracts(tenant_id, status, starts_on DESC);
CREATE INDEX idx_membership_contracts_tenant_customer
    ON membership_contracts(tenant_id, customer_id, starts_on DESC);

-- A group class is a schedulable event in the same Agenda domain, not a second calendar.
CREATE TABLE scheduled_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    service_id UUID NOT NULL,
    staff_membership_id UUID,
    title VARCHAR(180) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity BETWEEN 1 AND 10000),
    status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    idempotency_key VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, service_id)
        REFERENCES services(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, staff_membership_id)
        REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_scheduled_sessions_tenant_start
    ON scheduled_sessions(tenant_id, starts_at, status);

CREATE TABLE session_enrollments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    session_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'BOOKED'
        CHECK (status IN ('BOOKED', 'WAITLISTED', 'CANCELLED', 'ATTENDED', 'NO_SHOW')),
    checked_in_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, session_id)
        REFERENCES scheduled_sessions(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customers(tenant_id, id) ON DELETE RESTRICT
);

CREATE UNIQUE INDEX uq_session_enrollments_active_customer
    ON session_enrollments(tenant_id, session_id, customer_id)
    WHERE status <> 'CANCELLED';

CREATE INDEX idx_session_enrollments_tenant_session_status
    ON session_enrollments(tenant_id, session_id, status);
