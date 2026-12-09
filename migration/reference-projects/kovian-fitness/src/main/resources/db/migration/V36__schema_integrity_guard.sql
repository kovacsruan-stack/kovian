DO $$
DECLARE
    required_table TEXT;
    target_schema TEXT;
BEGIN
    SELECT table_schema INTO target_schema
    FROM information_schema.tables
    WHERE table_name = 'flyway_schema_history'
      AND table_schema NOT IN ('pg_catalog', 'information_schema')
    ORDER BY CASE WHEN table_schema = current_schema() THEN 0 ELSE 1 END
    LIMIT 1;

    IF target_schema IS NULL THEN
        RAISE EXCEPTION 'FitHub schema integrity failure: Flyway schema history is missing';
    END IF;

    FOREACH required_table IN ARRAY ARRAY[
        'users','client_profiles','trainer_profiles','memberships','payments',
        'training_sessions','training_classes','class_enrollments','session_waitlist',
        'replacement_credits','notifications','contracts'
    ] LOOP
        IF to_regclass(format('%I.%I', target_schema, required_table)) IS NULL THEN
            RAISE EXCEPTION 'FitHub schema integrity failure: required table % is missing', required_table;
        END IF;
    END LOOP;
END $$;

DO $$
DECLARE
    required_column TEXT;
    target_schema TEXT;
BEGIN
    SELECT table_schema INTO target_schema
    FROM information_schema.tables
    WHERE table_name = 'flyway_schema_history'
      AND table_schema NOT IN ('pg_catalog', 'information_schema')
    ORDER BY CASE WHEN table_schema = current_schema() THEN 0 ELSE 1 END
    LIMIT 1;

    FOREACH required_column IN ARRAY ARRAY[
        'payments.payment_method','payments.due_date','payments.paid_at','payments.description',
        'training_sessions.training_class_id','replacement_credits.valid_until',
        'contracts.accepted_at','contracts.accepted_by_user_id'
    ] LOOP
        IF NOT EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = target_schema
              AND table_name = split_part(required_column, '.', 1)
              AND column_name = split_part(required_column, '.', 2)
        ) THEN
            RAISE EXCEPTION 'FitHub schema integrity failure: required column % is missing', required_column;
        END IF;
    END LOOP;
END $$;
