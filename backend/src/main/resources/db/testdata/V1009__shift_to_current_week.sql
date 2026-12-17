DO $$
DECLARE
    shift_days integer := 7 * floor((current_date - date '2026-11-30') / 7.0)::integer;
    tbl record;
BEGIN
    IF shift_days = 0 THEN
        RETURN;
    END IF;
    FOR tbl IN
        SELECT table_name,
               string_agg(format('%I = %I + %s', column_name, column_name,
                   CASE WHEN data_type = 'date' THEN '{d}' ELSE 'make_interval(days => {d})' END), ', ') AS changes
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name <> 'flyway_schema_history'
          AND is_generated = 'NEVER'
          AND data_type IN ('date', 'timestamp without time zone', 'timestamp with time zone')
        GROUP BY table_name
    LOOP
        EXECUTE format('UPDATE %I SET %s', tbl.table_name, replace(tbl.changes, '{d}', '100000'));
        EXECUTE format('UPDATE %I SET %s', tbl.table_name, replace(tbl.changes, '{d}', (shift_days - 100000)::text));
    END LOOP;
END $$;
