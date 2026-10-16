-- Match the customer portal's tenant/customer filter and newest-first booking order.
-- The composite index also supports lookups that use only the leading tenant/customer columns.
DROP INDEX IF EXISTS idx_bookings_tenant_customer;

CREATE INDEX idx_bookings_tenant_customer_recent
    ON bookings(tenant_id, customer_id, starts_at DESC, id DESC);

COMMENT ON INDEX idx_bookings_tenant_customer_recent IS
    'Supports tenant-scoped customer booking history in the portal without a separate sort.';
