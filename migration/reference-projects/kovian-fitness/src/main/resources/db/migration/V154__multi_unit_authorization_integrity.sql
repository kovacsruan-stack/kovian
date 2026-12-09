-- Block 44: multi-unit authorization and cross-unit integrity hardening.

-- Existing data must already respect the unit boundaries before the runtime
-- guards are tightened.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM team_members tm
        JOIN trainer_profiles tp ON tp.id = tm.owner_trainer_id
        WHERE tm.business_unit_id IS NULL
           OR NOT EXISTS (
               SELECT 1
               FROM business_units bu
               WHERE bu.id = tm.business_unit_id
                 AND (
                     bu.owner_user_id = tp.user_id
                     OR EXISTS (
                         SELECT 1 FROM team_members member
                         WHERE member.user_id = tp.user_id
                           AND member.business_unit_id = tm.business_unit_id
                           AND member.active = true
                     )
                 )
           )
    ) THEN RAISE EXCEPTION 'team_members contains cross-unit ownership'; END IF;

    IF EXISTS (
        SELECT 1
        FROM memberships m
        JOIN client_profiles c ON c.id = m.client_id
        WHERE m.business_unit_id IS NULL
           OR c.business_unit_id IS DISTINCT FROM m.business_unit_id
    ) THEN RAISE EXCEPTION 'memberships contains cross-unit client references'; END IF;

    IF EXISTS (
        SELECT 1
        FROM payments p
        JOIN memberships m ON m.id = p.membership_id
        WHERE p.membership_id IS NOT NULL
          AND p.business_unit_id IS DISTINCT FROM m.business_unit_id
    ) THEN RAISE EXCEPTION 'payments contains cross-unit membership references'; END IF;

    IF EXISTS (
        SELECT 1
        FROM training_sessions s
        JOIN trainer_profiles tp ON tp.id = s.trainer_id
        WHERE s.business_unit_id IS NULL
           OR NOT EXISTS (
               SELECT 1 FROM business_units bu
               WHERE bu.id = s.business_unit_id
                 AND (
                     bu.owner_user_id = tp.user_id
                     OR EXISTS (
                         SELECT 1 FROM team_members tm
                         WHERE tm.user_id = tp.user_id
                           AND tm.business_unit_id = s.business_unit_id
                           AND tm.active = true
                     )
                 )
           )
    ) THEN RAISE EXCEPTION 'training_sessions contains cross-unit trainer references'; END IF;
END $$;

CREATE OR REPLACE FUNCTION enforce_team_member_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM trainer_profiles tp
        JOIN business_units bu ON bu.id = NEW.business_unit_id
        WHERE tp.id = NEW.owner_trainer_id
          AND tp.active = true
          AND (
              bu.owner_user_id = tp.user_id
              OR EXISTS (
                  SELECT 1 FROM team_members tm
                  WHERE tm.user_id = tp.user_id
                    AND tm.business_unit_id = NEW.business_unit_id
                    AND tm.active = true
                    AND tm.id <> NEW.id
              )
          )
    ) THEN
        RAISE EXCEPTION 'Team member owner does not belong to business unit';
    END IF;
    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION enforce_membership_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM client_profiles c
        WHERE c.id = NEW.client_id
          AND c.business_unit_id = NEW.business_unit_id
    ) THEN
        RAISE EXCEPTION 'Membership client does not belong to business unit';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM business_units bu
        WHERE bu.id = NEW.business_unit_id
          AND bu.active = true
    ) THEN
        RAISE EXCEPTION 'Membership business unit does not exist or is inactive';
    END IF;

    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION enforce_payment_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.membership_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1 FROM memberships m
           WHERE m.id = NEW.membership_id
             AND m.business_unit_id = NEW.business_unit_id
       ) THEN
        RAISE EXCEPTION 'Payment membership does not belong to business unit';
    END IF;
    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION enforce_training_session_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM trainer_profiles tp
        JOIN business_units bu ON bu.id = NEW.business_unit_id
        WHERE tp.id = NEW.trainer_id
          AND tp.active = true
          AND (
              bu.owner_user_id = tp.user_id
              OR EXISTS (
                  SELECT 1 FROM team_members tm
                  WHERE tm.user_id = tp.user_id
                    AND tm.business_unit_id = NEW.business_unit_id
                    AND tm.active = true
              )
          )
    ) THEN
        RAISE EXCEPTION 'Training session trainer does not belong to business unit';
    END IF;
    RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_team_member_unit_integrity ON team_members;
CREATE TRIGGER trg_team_member_unit_integrity
BEFORE INSERT OR UPDATE OF owner_trainer_id,business_unit_id ON team_members
FOR EACH ROW EXECUTE FUNCTION enforce_team_member_business_unit_integrity();

DROP TRIGGER IF EXISTS trg_membership_unit_integrity ON memberships;
CREATE TRIGGER trg_membership_unit_integrity
BEFORE INSERT OR UPDATE OF client_id,business_unit_id ON memberships
FOR EACH ROW EXECUTE FUNCTION enforce_membership_business_unit_integrity();

DROP TRIGGER IF EXISTS trg_payment_unit_integrity ON payments;
CREATE TRIGGER trg_payment_unit_integrity
BEFORE INSERT OR UPDATE OF membership_id,business_unit_id ON payments
FOR EACH ROW EXECUTE FUNCTION enforce_payment_business_unit_integrity();

DROP TRIGGER IF EXISTS trg_training_session_unit_integrity ON training_sessions;
CREATE TRIGGER trg_training_session_unit_integrity
BEFORE INSERT OR UPDATE OF trainer_id,business_unit_id ON training_sessions
FOR EACH ROW EXECUTE FUNCTION enforce_training_session_business_unit_integrity();
