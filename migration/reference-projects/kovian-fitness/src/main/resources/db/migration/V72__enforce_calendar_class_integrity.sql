-- Calendar and recurring class database invariants.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM training_classes WHERE name IS NULL OR btrim(name) = '') THEN
        RAISE EXCEPTION 'Cannot enforce training class name constraint: blank name exists';
    END IF;
    IF EXISTS (SELECT 1 FROM training_classes WHERE training_type IS NULL OR day_of_week IS NULL) THEN
        RAISE EXCEPTION 'Cannot enforce training class enum constraints: null training type/day exists';
    END IF;
    IF EXISTS (SELECT 1 FROM training_classes WHERE start_time IS NULL OR duration_minutes IS NULL OR duration_minutes <= 0) THEN
        RAISE EXCEPTION 'Cannot enforce training class schedule constraints: invalid start/duration exists';
    END IF;
    IF EXISTS (SELECT 1 FROM training_classes WHERE max_participants IS NULL OR max_participants <= 0) THEN
        RAISE EXCEPTION 'Cannot enforce training class capacity constraint: invalid capacity exists';
    END IF;
    IF EXISTS (SELECT 1 FROM training_classes WHERE recurrence_interval_weeks IS NULL OR recurrence_interval_weeks < 1 OR recurrence_interval_weeks > 52) THEN
        RAISE EXCEPTION 'Cannot enforce training class recurrence constraint: invalid recurrence interval exists';
    END IF;
    IF EXISTS (SELECT 1 FROM training_classes WHERE repeat_until IS NOT NULL AND repeat_until < DATE(created_date)) THEN
        RAISE EXCEPTION 'Cannot enforce training class recurrence date constraint: repeat_until precedes creation date';
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM calendar_integrations WHERE encrypted_access_token IS NULL OR btrim(encrypted_access_token) = '' OR encrypted_refresh_token IS NULL OR btrim(encrypted_refresh_token) = '') THEN
        RAISE EXCEPTION 'Cannot enforce calendar integration token constraint: blank encrypted token exists';
    END IF;
    IF EXISTS (SELECT 1 FROM calendar_event_links WHERE external_event_id IS NULL OR btrim(external_event_id) = '') THEN
        RAISE EXCEPTION 'Cannot enforce calendar event link constraint: blank external event id exists';
    END IF;
END $$;

ALTER TABLE training_classes
    ADD CONSTRAINT ck_training_classes_name_not_blank CHECK (btrim(name) <> ''),
    ADD CONSTRAINT ck_training_classes_duration_positive CHECK (duration_minutes > 0),
    ADD CONSTRAINT ck_training_classes_capacity_positive CHECK (max_participants > 0),
    ADD CONSTRAINT ck_training_classes_recurrence_interval CHECK (recurrence_interval_weeks BETWEEN 1 AND 52),
    ADD CONSTRAINT ck_training_classes_repeat_until_valid CHECK (repeat_until IS NULL OR repeat_until >= DATE(created_date));

CREATE INDEX IF NOT EXISTS idx_training_classes_trainer_schedule
    ON training_classes (trainer_id, active, day_of_week, start_time);

CREATE INDEX IF NOT EXISTS idx_training_classes_repeat_until
    ON training_classes (repeat_until)
    WHERE active = TRUE AND repeat_until IS NOT NULL;

ALTER TABLE calendar_integrations
    ADD CONSTRAINT ck_calendar_integrations_access_token_not_blank CHECK (btrim(encrypted_access_token) <> ''),
    ADD CONSTRAINT ck_calendar_integrations_refresh_token_not_blank CHECK (btrim(encrypted_refresh_token) <> '');

ALTER TABLE calendar_event_links
    ADD CONSTRAINT ck_calendar_event_links_external_id_not_blank CHECK (btrim(external_event_id) <> '');
