-- Identity / profile / group integrity hardening after V64.
-- All uniqueness rules below are backed by database constraints so concurrent
-- requests cannot bypass the service-level checks.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (
            SELECT LOWER(TRIM(name)) AS normalized_name
            FROM student_groups
            GROUP BY LOWER(TRIM(name))
            HAVING COUNT(*) > 1
        ) duplicates
    ) THEN
        RAISE EXCEPTION 'student_groups contains duplicate names ignoring case/whitespace; resolve duplicates before enforcing uniqueness';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT LOWER(TRIM(cref)) AS normalized_cref,
                   UPPER(TRIM(cref_state)) AS normalized_state
            FROM trainer_profiles
            WHERE cref IS NOT NULL
              AND TRIM(cref) <> ''
            GROUP BY LOWER(TRIM(cref)), UPPER(TRIM(cref_state))
            HAVING COUNT(*) > 1
        ) duplicates
    ) THEN
        RAISE EXCEPTION 'trainer_profiles contains duplicate CREF/state pairs; resolve duplicates before enforcing uniqueness';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT regexp_replace(TRIM(phone), '[^0-9+]', '', 'g') AS normalized_phone
            FROM client_profiles
            WHERE phone IS NOT NULL
              AND TRIM(phone) <> ''
            GROUP BY regexp_replace(TRIM(phone), '[^0-9+]', '', 'g')
            HAVING COUNT(*) > 1
        ) duplicates
    ) THEN
        RAISE EXCEPTION 'client_profiles contains duplicate normalized phone numbers; resolve duplicates before enforcing uniqueness';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_student_groups_name_normalized
    ON student_groups (LOWER(REGEXP_REPLACE(TRIM(name), '\s+', ' ', 'g')));

CREATE UNIQUE INDEX IF NOT EXISTS uk_trainer_profiles_cref_state_normalized
    ON trainer_profiles (LOWER(TRIM(cref)), UPPER(TRIM(cref_state)))
    WHERE cref IS NOT NULL AND TRIM(cref) <> '';

CREATE UNIQUE INDEX IF NOT EXISTS uk_client_profiles_phone_normalized
    ON client_profiles (REGEXP_REPLACE(TRIM(phone), '[^0-9+]', '', 'g'))
    WHERE phone IS NOT NULL AND TRIM(phone) <> '';
