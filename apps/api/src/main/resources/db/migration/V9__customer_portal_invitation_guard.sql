-- Enforce at most one outstanding portal invitation per customer at the database boundary.
-- Expired invitations are revoked by the invitation endpoint before a replacement is inserted.
CREATE UNIQUE INDEX uq_customer_portal_one_outstanding_invitation
    ON customer_portal_invitations(tenant_id, customer_id)
    WHERE consumed_at IS NULL AND revoked_at IS NULL;

COMMENT ON INDEX uq_customer_portal_one_outstanding_invitation IS
    'Prevents concurrent invite requests from creating multiple outstanding invitations for the same tenant customer.';
