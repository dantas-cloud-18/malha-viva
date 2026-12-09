# S-025b: backup diario, prova com dados sinteticos (2026-12-09)

Ambiente: container `postgis/postgis:17-3.5` descartavel com tabelas sinteticas; `age` e `rclone` SUBSTITUIDOS por stubs (copia de arquivos). A criptografia real e o Google Drive NAO foram testados (age/rclone nao instalados; nada instalado nem criado). Nenhum container `oracle-*` foi tocado. Containers de teste removidos.

| Caso | Resultado |
|---|---|
| `run-daily.ps1` completo | exit 0; 3 arquivos `.age` enviados; nenhum arquivo em claro restou; `last-success.json` e `offsite-hashes.log` gravados |
| `-CheckOnly` logo apos o backup | exit 0 |
| `-CheckOnly -MaxAgeHours 0` | exit 1, alerta no log |
| Container inexistente (falha simulada) | exit 1; alerta em `alerts.log`; sem arquivo gerado |
| SMTP invalido | alerta tentado, falha do envio registrada sem expor dados, exit 1 |
| `restore-offsite-test.ps1` modo Hash | exit 0 |
| modo Full (decifra stub, `restore-test.ps1`) | exit 0; 9 itens iguais ao manifesto; telemetria 0 |
| Copia externa corrompida | exit 1; alerta "Copia externa corrompida" |
| `reapply-deletions-from-list.sql`, lista com 3 de 5 contas | 2 contas apagadas, 3 restam |
| Lista vazia | erro, nada apagado |

Nao testado: age real, rclone/Drive real, envio de e-mail real, Agendador de Tarefas, PC desligado/Docker fechado, disco cheio, banco real.

## Teste real (2026-12-09, mesma data, apos instalar age 1.4.0 e rclone 1.76.0)

Banco: container descartavel com dados sinteticos (nao o banco real). Destino: pasta `G:\Meu Drive\MalhaViva-Backups` (Google Drive para computador, remote `local` do rclone; o OAuth do rclone foi bloqueado pelo Google).

| Caso | Resultado |
|---|---|
| `run-daily.ps1` com age e rclone reais | exit 0; 3 `.age` no Drive; SHA-256 conferem; nada em claro |
| Primeira tentativa | falhou: rclone pre-alocava e o Drive gravava zeros (tamanho e hash errados). Corrigido com `RCLONE_LOCAL_NO_PREALLOCATE=true` |
| `restore-offsite-test.ps1` Hash e Full (chave descartavel de teste) | exit 0; 10 itens iguais ao manifesto; telemetria 0 |
| `reapply-deletions-from-list.sql` (dump antigo + lista nova) | 1 conta apagada com cascata; sobraram 3 ativas e 1 excluida |
| Alerta por e-mail | NAO testado (SMTP nao configurado); alerta so em `alerts.log` |

Nao testado: chave de producao, e-mail real, Agendador, sincronizacao completa do Drive na nuvem, retencao semanal (nao implementada). Container, chave descartavel e pastas de teste foram removidos.
