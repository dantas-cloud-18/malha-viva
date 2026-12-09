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

## Backup diario automatico (S-025b)

Decisoes do Luciano (09/12/2026): roda no PC (VM depois), 03:30, alerta por e-mail, copia externa no Google Drive via `rclone`, criptografia `age`, retencao de 14 dias (aguarda revisao juridica).

- `scripts/backup/run-daily.ps1`: dump, SHA-256 + `pg_restore --list`, lista de contas vivas (so UUIDs), `age` com a chave PUBLICA, `rclone copyto`, apaga os arquivos em claro. Falha = e-mail + `logs/alerts.log` + exit 1. Sucesso = e-mail "OK" (some o e-mail, algo falhou).
- `run-daily.ps1 -CheckOnly` (tarefa separada, ex. 09:00): alerta se o ultimo sucesso tem mais de 26 h.
- Configuracao em arquivo `.ps1` FORA do repositorio (`MV_BACKUP_CONFIG`), com as variaveis listadas no cabecalho do script. A chave PRIVADA do `age` fica so no gerenciador de senhas e no pendrive, nunca neste PC.
- Teste semanal: `restore-offsite-test.ps1` (modo `Hash`, sem chave): baixa a copia externa e confere o SHA-256 registrado no envio. Teste mensal, manual: `restore-offsite-test.ps1 -Mode Full -Identity <chave>` decifra, restaura num banco descartavel e confere o manifesto. Apague o arquivo da chave depois.
- Tarefa agendada (NAO criada ainda): Agendador de Tarefas, diaria 03:30, "executar assim que possivel se perdeu", usuario logado (Docker Desktop ativo).

### Restaurar a partir da copia externa
1. Baixe `malhaviva-<data>.dump.age`, `.manifest.age` e `.vivas.age` do Drive e decifre com `age -d -i <chave>` (mesmo nome sem `.age`).
2. Siga "Restaurar de verdade" acima com o `.dump`.
3. Se o banco anterior se perdeu, reaplique as exclusoes com a lista de contas vivas MAIS RECENTE: copie para `/tmp/mv-vivas.txt` no container e rode `scripts/backup/reapply-deletions-from-list.sql` no banco restaurado. Exclusoes feitas nas ultimas 24 h antes do desastre nao constam na lista: recupere os pedidos por outro meio.

## Dumps `pre-purge*`

Os scripts `scripts/pilot/purge-*.ps1` podem gerar `pre-purge*.dump` em `~/malhaviva-backups/purge-logs`. São dumps **completos** (com telemetria), sem manifesto e **fora da retenção automática**. Apague em até 24 horas e registre a remoção. O `run-daily.ps1` só ALERTA por e-mail quando houver algum com mais de 24 h; não apaga. Não os use como backup.

## Decisões de agenda e retenção (S-025b, 2026-12-09)

- Backup diário às 03:30; verificação `-CheckOnly` às 09:00.
- Retenção no destino externo: 14 diários + 8 semanais. O `run-daily.ps1` aplica `KeepDays` (14) e `KeepWeeks` (8): mantém todos os dos últimos 14 dias e o mais recente de cada semana (seg-dom) das últimas 8, no destino e na pasta local. Teste sintético: `scriptsackupetention-test.ps1` (sem Docker nem Drive). A lógica real contra o Drive ainda não foi exercitada.
- Tarefa agendada ainda NÃO criada.
