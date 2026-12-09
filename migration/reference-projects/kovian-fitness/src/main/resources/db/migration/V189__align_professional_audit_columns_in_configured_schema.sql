DO $$
DECLARE
    target_schema TEXT;
    target_table_name TEXT;
BEGIN
    SELECT history_table.table_schema
      INTO target_schema
      FROM information_schema.tables AS history_table
     WHERE history_table.table_name = 'flyway_schema_history'
       AND table_schema NOT IN ('pg_catalog', 'information_schema')
     ORDER BY CASE WHEN table_schema = current_schema() THEN 0 ELSE 1 END
     LIMIT 1;

    IF target_schema IS NULL THEN
        RAISE EXCEPTION 'Fitness schema integrity failure: Flyway schema history is missing';
    END IF;

    FOR target_table_name IN
        SELECT candidate.table_name
          FROM information_schema.tables AS candidate
         WHERE candidate.table_schema = target_schema
           AND candidate.table_type = 'BASE TABLE'
           AND candidate.table_name LIKE 'professional_%'
    LOOP
        EXECUTE format(
            'ALTER TABLE %I.%I ADD COLUMN IF NOT EXISTS created_by VARCHAR(255)',
            target_schema, target_table_name
        );

        EXECUTE format(
            'UPDATE %I.%I SET created_by = ''system'' WHERE created_by IS NULL',
            target_schema, target_table_name
        );

        EXECUTE format(
            'ALTER TABLE %I.%I ALTER COLUMN created_by SET DEFAULT ''system''',
            target_schema, target_table_name
        );

        EXECUTE format(
            'ALTER TABLE %I.%I ALTER COLUMN created_by SET NOT NULL',
            target_schema, target_table_name
        );

        EXECUTE format(
            'ALTER TABLE %I.%I ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP',
            target_schema, target_table_name
        );

        EXECUTE format(
            'ALTER TABLE %I.%I ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255)',
            target_schema, target_table_name
        );
    END LOOP;
END $$;
