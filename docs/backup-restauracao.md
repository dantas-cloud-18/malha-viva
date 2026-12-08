# Backup e restauração do Postgres (S-025)

## Backup e teste

```powershell
$env:MV_PG_CONTAINER = '<container-do-banco>'; $env:MV_DB_USER = '<usuario>'
.\scripts\backup\backup-postgres.ps1    # gera .dump e .manifest em ~/malhaviva-backups; retenção de 14 dias
.\scripts\backup\restore-test.ps1       # restaura o mais recente num container descartável; exit 1 se falhar
```

Guarde o `.manifest` sempre junto do `.dump`.

## Restaurar de verdade

1. **Segredos não estão no dump.** Tenha a cópia separada e segura do `.env`: `MALHAVIVA_PEPPER`, `MALHAVIVA_JWT_SECRET`, `MALHAVIVA_OTP_KEY`, demais chaves do arquivo e a senha do banco. Sem os mesmos valores, os dados cifrados e as senhas restaurados não funcionam.
2. Pare o backend; deixe o banco no ar.
3. Rode (o banco criado pelo compose já existe, então a substituição precisa de confirmação):

   ```powershell
   .\scripts\backup\restore-database.ps1 -Dump <arquivo.dump> -Container <container> -User <usuario> -TargetDatabase malhaviva -Replace -ConfirmDatabase malhaviva
   ```

   O script restaura num banco novo (`template0`), confere e só então troca os nomes. O anterior fica como `malhaviva_antes_<data>`; nada é apagado. Não use `pg_restore` direto no banco do compose (falha em `schema "tiger" already exists`).
4. **Reaplique as exclusões de contas feitas depois do dump**, antes de religar o backend. **NÃO execute este passo** se o banco `malhaviva_antes_<data>` não for o banco real em uso até a restauração:

   ```powershell
   docker cp .\scripts\backup\reapply-deletions.sql <container>:/tmp/
   docker exec <container> psql -U <usuario> -d malhaviva -v old=malhaviva_antes_<data> -f /tmp/reapply-deletions.sql
   ```

   Se o banco antigo se perdeu, não há registro das exclusões posteriores ao dump: recupere os pedidos por outro meio. Revogações de consentimento posteriores ao dump também não são reaplicadas pelo script.
5. Religue o backend (o Flyway aplica só as migrações que faltarem) e teste o login.
6. Conferido o resultado, remova o banco `malhaviva_antes_<data>` manualmente: ele contém dados pessoais.

## Dumps `pre-purge*`

Os scripts `scripts/pilot/purge-*.ps1` podem gerar `pre-purge*.dump` em `~/malhaviva-backups/purge-logs`. São dumps **completos** (com telemetria), sem manifesto e **fora da retenção automática**. Apague em até 24 horas e registre a remoção. Não os use como backup.
