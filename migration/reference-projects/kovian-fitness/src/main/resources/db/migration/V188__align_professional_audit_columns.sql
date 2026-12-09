DO $$
DECLARE
    v_table_name text;
BEGIN
    FOR v_table_name IN
        SELECT t.table_schema || '.' || t.table_name
        FROM information_schema.tables t
        WHERE t.table_schema = 'public'
          AND t.table_type = 'BASE TABLE'
          AND t.table_name LIKE 'professional_%'
    LOOP
        EXECUTE format('ALTER TABLE %s ADD COLUMN IF NOT EXISTS created_by VARCHAR(255)', v_table_name);
        EXECUTE format('UPDATE %s SET created_by = ''system'' WHERE created_by IS NULL', v_table_name);
        EXECUTE format('ALTER TABLE %s ALTER COLUMN created_by SET DEFAULT ''system''', v_table_name);
        EXECUTE format('ALTER TABLE %s ALTER COLUMN created_by SET NOT NULL', v_table_name);
        EXECUTE format('ALTER TABLE %s ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP', v_table_name);
        EXECUTE format('ALTER TABLE %s ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255)', v_table_name);
    END LOOP;
END $$;
