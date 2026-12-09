-- Identity/profile integrity hardening.
-- Specialization names are case-insensitive unique at the database boundary.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (
            SELECT LOWER(TRIM(name)) AS normalized_name
            FROM specializations
            GROUP BY LOWER(TRIM(name))
            HAVING COUNT(*) > 1
        ) duplicates
    ) THEN
        RAISE EXCEPTION 'specializations contains duplicate names ignoring case/whitespace; resolve duplicates before enforcing uniqueness';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_specializations_name_normalized
    ON specializations (LOWER(TRIM(name)));

-- Keep profile-to-user relationships explicitly unique at the database boundary.
CREATE UNIQUE INDEX IF NOT EXISTS uk_client_profiles_user
    ON client_profiles (user_id);

CREATE UNIQUE INDEX IF NOT EXISTS uk_trainer_profiles_user
    ON trainer_profiles (user_id);
