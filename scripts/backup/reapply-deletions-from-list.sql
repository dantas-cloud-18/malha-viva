-- Depois de restaurar um dump ANTIGO quando o banco anterior se perdeu: apaga do restaurado as contas que NAO estao na
-- lista de contas vivas mais recente (malhaviva-<data>.vivas, decifrada; so UUIDs). Exclusoes feitas depois da ULTIMA lista
-- (menos de 24 h) nao sao recuperaveis por aqui: recupere os pedidos por outro meio.
-- Uso: docker cp <vivas> <container>:/tmp/mv-vivas.txt
--      docker exec <container> psql -U <usuario> -d <banco restaurado> -f /tmp/reapply-deletions-from-list.sql
--      docker exec <container> rm -f /tmp/mv-vivas.txt
\set ON_ERROR_STOP on
BEGIN;
CREATE TEMP TABLE vivas (account_id uuid PRIMARY KEY) ON COMMIT DROP;
\copy vivas FROM '/tmp/mv-vivas.txt'
-- trava: lista vazia apagaria tudo
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM vivas) THEN RAISE EXCEPTION 'lista de contas vivas vazia: nada apagado'; END IF; END $$;
-- trava: nenhuma conta em comum indica lista de outro banco
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM vivas JOIN accounts USING (account_id)) THEN RAISE EXCEPTION 'lista sem conta em comum com o restaurado: nada apagado'; END IF; END $$;
CREATE TEMP TABLE apagar ON COMMIT DROP AS
    SELECT account_id FROM accounts WHERE status <> 'deleted' AND account_id NOT IN (SELECT account_id FROM vivas);
SELECT count(*) AS contas_apagadas FROM apagar;
DELETE FROM session_audit WHERE device_id IN (SELECT device_id FROM devices WHERE account_id IN (SELECT account_id FROM apagar));
DELETE FROM accounts WHERE account_id IN (SELECT account_id FROM apagar);
COMMIT;
