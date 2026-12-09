-- pg_dump e contagens no MESMO snapshot: o manifesto descreve exatamente o conteudo do dump.
\set ON_ERROR_STOP on
BEGIN TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY;
SELECT pg_export_snapshot() AS snap \gset
\setenv MV_SNAP :snap
\! pg_dump --username="$MV_USER" --dbname="$MV_DB" --snapshot="$MV_SNAP" --format=custom --no-owner --no-privileges --exclude-table-data='telemetry_points*' --exclude-table-data=telemetry_nonces --exclude-table-data=train_events --file="$MV_DIR/db.dump"
\if :SHELL_ERROR
    DO $$ BEGIN RAISE EXCEPTION 'pg_dump falhou'; END $$;
\endif
\getenv dir MV_DIR
\set manifest :dir '/db.manifest'
\o :manifest
\ir counts.sql
\o
COMMIT;
