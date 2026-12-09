-- Enforce one pending membership and one accepted contract per lifecycle.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM memberships
        WHERE membership_status = 'CREATED'
        GROUP BY client_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'memberships contains multiple CREATED rows for the same client; resolve duplicates before enforcing the unique index';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM contracts
        WHERE accepted_at IS NOT NULL
          AND membership_id IS NOT NULL
        GROUP BY membership_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'contracts contains multiple accepted rows for the same membership; resolve duplicates before enforcing the unique index';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_memberships_one_created_client
    ON memberships (client_id)
    WHERE membership_status = 'CREATED';

CREATE UNIQUE INDEX IF NOT EXISTS uk_contracts_one_accepted_membership
    ON contracts (membership_id)
    WHERE accepted_at IS NOT NULL
      AND membership_id IS NOT NULL;