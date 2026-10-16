-- Retire duplicate outstanding invitations left by older application versions before
-- installing the invariant. Keep the newest invitation per tenant/customer pair.
WITH ranked AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY tenant_id, customer_id
               ORDER BY created_at DESC, id DESC
           ) AS position
      FROM customer_portal_invitations
     WHERE consumed_at IS NULL AND revoked_at IS NULL
)
UPDATE customer_portal_invitations i
   SET revoked_at = now()
  FROM ranked r
 WHERE i.id = r.id AND r.position > 1;

-- Enforce at most one outstanding portal invitation per customer at the database boundary.
-- Expired invitations are revoked by the invitation endpoint before a replacement is inserted.
CREATE UNIQUE INDEX uq_customer_portal_one_outstanding_invitation
    ON customer_portal_invitations(tenant_id, customer_id)
    WHERE consumed_at IS NULL AND revoked_at IS NULL;

COMMENT ON INDEX uq_customer_portal_one_outstanding_invitation IS
    'Prevents concurrent invite requests from creating multiple outstanding invitations for the same tenant customer.';
