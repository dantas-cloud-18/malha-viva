-- Corrige telemetry_maintain_partitions (V2): o filtro to_timestamp(right(relname, 10)) ficava no WHERE e o
-- planner podia avaliá-lo no pg_class inteiro antes do JOIN (ex.: hash join), quebrando com nomes de outras
-- tabelas ("invalid value \"metr\" for \"YYYY\""). Agora só filhos com sufixo de 10 dígitos chegam à conversão,
-- e ela acontece dentro do laço, fora do alcance do planner.
CREATE OR REPLACE FUNCTION telemetry_maintain_partitions(retention interval, hours_ahead int DEFAULT 3)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    h    timestamptz;
    part record;
BEGIN
    FOR i IN 0..hours_ahead LOOP
        h := date_trunc('hour', now() AT TIME ZONE 'UTC') AT TIME ZONE 'UTC' + make_interval(hours => i);
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS %I PARTITION OF telemetry_points FOR VALUES FROM (%L) TO (%L)',
            'telemetry_points_' || to_char(h AT TIME ZONE 'UTC', 'YYYYMMDDHH24'), h, h + interval '1 hour');
    END LOOP;

    FOR part IN
        SELECT c.relname
        FROM pg_inherits i
        JOIN pg_class c ON c.oid = i.inhrelid
        WHERE i.inhparent = 'telemetry_points'::regclass
    LOOP
        CONTINUE WHEN part.relname !~ '^telemetry_points_[0-9]{10}$';
        IF (to_timestamp(right(part.relname, 10), 'YYYYMMDDHH24')::timestamp AT TIME ZONE 'UTC') + interval '1 hour'
            <= now() - retention THEN
            EXECUTE format('DROP TABLE %I', part.relname);
        END IF;
    END LOOP;
END;
$$;
