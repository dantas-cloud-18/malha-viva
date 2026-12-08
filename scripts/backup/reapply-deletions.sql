-- Depois de restaurar sobre um banco que ainda existe: apaga do restaurado as contas excluidas depois do dump.
-- Uso (conectado no banco RESTAURADO): psql -v old=<banco_antigo> -f reapply-deletions.sql
\set ON_ERROR_STOP on
\set novo :DBNAME
\connect :old
\copy (SELECT account_id FROM accounts WHERE status <> 'deleted') TO '/tmp/mv-contas-vivas.txt'
\connect :novo
BEGIN;
CREATE TEMP TABLE vivas (account_id uuid PRIMARY KEY) ON COMMIT DROP;
\copy vivas FROM '/tmp/mv-contas-vivas.txt'
\! rm -f /tmp/mv-contas-vivas.txt
-- trava: lista vazia indica banco antigo errado, e apagaria tudo
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM vivas) THEN RAISE EXCEPTION 'banco antigo sem contas ativas: nada apagado'; END IF; END $$;
-- trava: nenhuma conta em comum indica banco antigo que nao e a origem deste dump
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM vivas JOIN accounts USING (account_id)) THEN RAISE EXCEPTION 'banco antigo sem conta em comum com o restaurado: nada apagado'; END IF; END $$;
CREATE TEMP TABLE apagar ON COMMIT DROP AS
    SELECT account_id FROM accounts WHERE status <> 'deleted' AND account_id NOT IN (SELECT account_id FROM vivas);
SELECT count(*) AS contas_apagadas FROM apagar;
DELETE FROM session_audit WHERE device_id IN (SELECT device_id FROM devices WHERE account_id IN (SELECT account_id FROM apagar));
DELETE FROM accounts WHERE account_id IN (SELECT account_id FROM apagar);
COMMIT;
