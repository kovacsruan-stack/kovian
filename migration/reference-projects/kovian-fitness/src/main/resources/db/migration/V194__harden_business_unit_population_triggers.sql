-- Correct the shared insert trigger so each table accesses only columns
-- that actually exist on that table. Use JSON record access for optional fields.
CREATE OR REPLACE FUNCTION set_business_unit_from_owner()
RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    row_data JSONB := to_jsonb(NEW);
    resolved_business_unit_id VARCHAR(36);
    owner_trainer_id VARCHAR(36);
    trainer_id VARCHAR(36);
    membership_id VARCHAR(36);
    client_id VARCHAR(36);
BEGIN
    resolved_business_unit_id := row_data ->> 'business_unit_id';

    IF resolved_business_unit_id IS NULL THEN
        CASE TG_TABLE_NAME
            WHEN 'team_members' THEN
                owner_trainer_id := row_data ->> 'owner_trainer_id';
                IF owner_trainer_id IS NOT NULL THEN
                    SELECT bu.id
                      INTO resolved_business_unit_id
                      FROM business_units bu
                      JOIN trainer_profiles tp ON tp.user_id = bu.owner_user_id
                     WHERE tp.id = owner_trainer_id
                       AND bu.active = TRUE
                     ORDER BY bu.created_date, bu.id
                     LIMIT 1;
                END IF;
            WHEN 'payments' THEN
                membership_id := row_data ->> 'membership_id';
                IF membership_id IS NOT NULL THEN
                    SELECT m.business_unit_id
                      INTO resolved_business_unit_id
                      FROM memberships m
                     WHERE m.id = membership_id;
                END IF;
            WHEN 'memberships' THEN
                client_id := row_data ->> 'client_id';
                IF client_id IS NOT NULL THEN
                    SELECT c.business_unit_id
                      INTO resolved_business_unit_id
                      FROM client_profiles c
                     WHERE c.id = client_id;
                END IF;
            ELSE
                trainer_id := row_data ->> 'trainer_id';
                IF trainer_id IS NOT NULL THEN
                    SELECT bu.id
                      INTO resolved_business_unit_id
                      FROM business_units bu
                      JOIN trainer_profiles tp ON tp.user_id = bu.owner_user_id
                     WHERE tp.id = trainer_id
                       AND bu.active = TRUE
                     ORDER BY bu.created_date, bu.id
                     LIMIT 1;
                END IF;
        END CASE;

        NEW.business_unit_id := resolved_business_unit_id;
    END IF;

    RETURN NEW;
END $$;

-- PostgreSQL fires same-event triggers alphabetically. Population must run
-- before the V154 integrity guards validate the resolved business-unit scope.
DROP TRIGGER IF EXISTS trg_team_members_business_unit ON team_members;
DROP TRIGGER IF EXISTS aaa_team_members_business_unit ON team_members;
CREATE TRIGGER aaa_team_members_business_unit
BEFORE INSERT ON team_members
FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_memberships_business_unit ON memberships;
DROP TRIGGER IF EXISTS aaa_memberships_business_unit ON memberships;
CREATE TRIGGER aaa_memberships_business_unit
BEFORE INSERT ON memberships
FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_payments_business_unit ON payments;
DROP TRIGGER IF EXISTS aaa_payments_business_unit ON payments;
CREATE TRIGGER aaa_payments_business_unit
BEFORE INSERT ON payments
FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_training_sessions_business_unit ON training_sessions;
DROP TRIGGER IF EXISTS aaa_training_sessions_business_unit ON training_sessions;
CREATE TRIGGER aaa_training_sessions_business_unit
BEFORE INSERT ON training_sessions
FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

CREATE OR REPLACE FUNCTION enforce_team_member_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM trainer_profiles tp
          JOIN business_units bu ON bu.id = NEW.business_unit_id
         WHERE tp.id = NEW.owner_trainer_id
           AND tp.active = TRUE
           AND (
               bu.owner_user_id = tp.user_id
               OR EXISTS (
                   SELECT 1
                     FROM team_members tm
                    WHERE tm.user_id = tp.user_id
                      AND tm.business_unit_id = NEW.business_unit_id
                      AND tm.active = TRUE
                      AND tm.id <> NEW.id
               )
           )
    ) THEN
        RAISE EXCEPTION USING ERRCODE = '23514',
            MESSAGE = 'Team member owner does not belong to business unit';
    END IF;
    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION enforce_membership_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM client_profiles c
         WHERE c.id = NEW.client_id
           AND c.business_unit_id = NEW.business_unit_id
    ) THEN
        RAISE EXCEPTION USING ERRCODE = '23514',
            MESSAGE = 'Membership client does not belong to business unit';
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM business_units bu
         WHERE bu.id = NEW.business_unit_id
           AND bu.active = TRUE
    ) THEN
        RAISE EXCEPTION USING ERRCODE = '23514',
            MESSAGE = 'Membership business unit does not exist or is inactive';
    END IF;
    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION enforce_payment_business_unit_integrity()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.membership_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
             FROM memberships m
            WHERE m.id = NEW.membership_id
              AND m.business_unit_id = NEW.business_unit_id
       ) THEN
        RAISE EXCEPTION USING ERRCODE = '23514',
            MESSAGE = 'Payment membership does not belong to business unit';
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
           AND tp.active = TRUE
           AND (
               bu.owner_user_id = tp.user_id
               OR EXISTS (
                   SELECT 1
                     FROM team_members tm
                    WHERE tm.user_id = tp.user_id
                      AND tm.business_unit_id = NEW.business_unit_id
                      AND tm.active = TRUE
               )
           )
    ) THEN
        RAISE EXCEPTION USING ERRCODE = '23514',
            MESSAGE = 'Training session trainer does not belong to business unit';
    END IF;
    RETURN NEW;
END $$;
