ALTER TABLE bookings ADD CONSTRAINT uq_bookings_tenant_id_id UNIQUE (tenant_id, id);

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