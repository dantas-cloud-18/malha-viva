# S-025: servidor pronto para teste técnico (02/12, manhã)

Responsável: Hefesto (itens 1, 2 e 6 e este registro); itens 3, 4 e 5 executados por outras sessões (divisão pedida pelo Luciano via ATENA), com registros próprios em `feat/s-025-backup`: `docs/testes/2026-12-02-s025-cliente-externo.md` (8ed9ce0) e `docs/testes/2026-12-02-s025-backup.md` (c446ecb). Branch desta pilha: `feat/s-017-observabilidade` (base `da1558d`). É teste TÉCNICO (D-033): sem teste de campo com o Vinicius, sem merge, sem tocar nos `oracle-*`. Só dados sintéticos.

## Resumo
| Item | Resultado |
|---|---|
| 1. Pilha limpa só com docker compose | **PASSOU** |
| 2. Flyway V1 a V14 e PartitionMaintenance | **PASSOU** |
| 3. Cliente externo: health, cadastro, login, refresh, `session_audit` | **PASSOU com ressalva: NÃO foi um 2º computador.** O "cliente externo" foi um container descartável em outra rede docker, no mesmo PC. O 2º computador na LAN segue **PENDENTE** (não haverá) |
| 4. GPS simulado em `POST /v1/telemetry/*` | **PASSOU** (6 de 6 lotes com 202; log sem coordenadas nem token; `telemetry_points` = 0) |
| 5. Backup sem telemetria bruta, com restauração | **PASSOU** (banco descartável, não a pilha) |
| 6. Retenção | **PASSOU nos testes de retenção**; 1 falha de teste fora do escopo; 2 lacunas |

## Item 1: pilha limpa só com compose
- Comando único, sem passo manual: `infra/local/up.ps1` (arquivos novos em `infra/local/`). Gera os segredos uma vez em `infra/local/.runtime/stack.env` (ignorado pelo git; confirmado com `git check-ignore`), constrói o backend e roda `docker compose up -d --build --wait`.
- [FATO] Projeto compose `mv-s025`, volume e rede novos; containers `mv-s025-db-1` (`postgis/postgis:17-3.5`), `mv-s025-cache-1` (`valkey/valkey:8`, só cache) e `mv-s025-backend-1`, os três `healthy`/`Up`. Banco e cache sem porta publicada; backend em `0.0.0.0:8081` (a 8080 do servidor antigo ficou intacta).
- [FATO] `GET /v1/health` = 200 `{"status":"ok"}` em `http://127.0.0.1:8081` e em `http://192.168.0.208:8081` (IP da LAN, chamado do próprio PC).
- [FATO] Nenhum segredo apareceu no log da subida (0 ocorrências de `PASSWORD=`, `SECRET=`, `PEPPER=`, `OTP_KEY=`).
- A pilha estava vazia quando subiu. **Depois ela recebeu dados sintéticos dos itens 3 e 4** (ver "Dados de teste na pilha").
- A primeira subida inclui o build do backend e o download das imagens. Os containers têm `restart: unless-stopped`.

## Item 2: Flyway e manutenção de partições
- [FATO] `flyway_schema_history`: versões 1 a 14 (`network`, `telemetry`, `accounts`, `sessions`, `recovery`, `roles totp`, `totp lockout`, `admin enroll code`, `totp backup codes`, `lgpd`, `ramal santa cruz network`, `gender`, `fix partition maintenance`, `session audit`), todas `success`; 0 falhas. Log: "Successfully applied 14 migrations ... now at version v14", sobre schema vazio.
- [FATO] PostGIS 3.5.2; malha do ramal com 23 estações e 22 trechos (V11).
- [FATO] `session_audit` com colunas `audit_id`, `event`, `device_id`, `result`, `occurred_at` (sem IP nem token) e CHECKs: `event` em REFRESH/RESTORE; `result` em OK, FAIL, REUSE, EXPIRED, REVOKED, UNKNOWN.
- [FATO] `PartitionMaintenance` (V13) roda ao subir e a cada 15 min: 4 partições horárias de `telemetry_points`, sem erro no log.
- [FATO] TTL da telemetria bruta: o padrão do código é 24 h; o compose define `MALHAVIVA_POSITION_TTL_HOURS=168` (7 dias, D-028).

## Item 3: cliente externo (registro completo na `feat/s-025-backup`, 8ed9ce0)
- **O que foi:** container descartável `nginx:alpine` numa rede docker própria, acessando o IP da LAN `http://192.168.0.208:8081`. O tráfego sai do mesmo PC. **Não é um segundo computador nem um celular; prova a API pela LAN, não o firewall nem um aparelho real.**
- Resultado: health 200; cadastro 201; login 200; refresh sem cabeçalho 200; refresh com `X-Auth-Reason: restore` 200; token desconhecido 401. O `smoke.ps1` completo passou 7 de 7 (com uma cópia corrigida, ver "Falhas").
- `session_audit` (colunas sem IP nem token): REFRESH OK ×2, REFRESH REUSE ×1, REFRESH REVOKED ×1, REFRESH UNKNOWN ×2 (com `device_id` nulo), RESTORE OK ×2; bate com o que foi executado.
- **2º computador na LAN: PENDENTE.** Causa: o Luciano informou que não haverá 2º computador (2026-12-02 01:08 UTC).
- [FATO] Existe a regra de firewall "Malha Viva backend 8080" (perfil Any). **Não existe regra para a 8081**: outro aparelho na rede não alcançaria esta pilha até alguém rodar (administrador) o comando que o `up.ps1` imprime.

## Item 4: GPS simulado (registro completo na `feat/s-025-backup`, 8ed9ce0)
- `gps-sim.ps1`: traçado vindo da API, token anônimo com integridade de desenvolvimento e lotes assinados (HMAC). 6 lotes de 5 pontos, **6 de 6 com 202; 30 pontos aceitos, 0 rejeitados.** Roda no próprio PC, não em outro aparelho.
- Log `br.malhaviva.telemetry.access`: 8 de 8 linhas com timestamp, endpoint, status, latência e `token_ref`. Buscas por coordenadas, `Bearer`, `X-Signature`, `refresh_token`, `password`, `signing_key` e `integrity_token`: 0 ocorrências.
- [FATO] `telemetry_points` = 0 linhas. Os pontos vão só para a memória (`LiveHub`) e geraram 2 `train_events`; o backend de `da1558d` não persiste a telemetria bruta (persistência com opt-in e TTL de 7 dias é a S-020).
- O `gps_trajeto.py` existente fala com o emulador por `adb`; não foi usado.

## Item 5: backup (registro completo na `feat/s-025-backup`, c446ecb)
- Banco descartável isolado, **não** a pilha `mv-s025`. Scripts `scripts/backup/backup-postgres.ps1` e `restore-test.ps1`. Dump de 93 KB; restauração OK (exit 0); controle negativo com dump completo reprova como deve (exit 1).
- Contagens origem × restaurado: `telemetry_points` 25 → 0; `telemetry_nonces` 10 → 0; `accounts` 3 → 3; `session_audit` 7 → 7; `stations` 23 → 23; `track_segments` 22 → 22.
- **Achado:** `telemetry_points` é particionada por hora; `--exclude-table-data=telemetry_points` sozinho **não** exclui as partições (25 linhas ficaram). O script usa o padrão `telemetry_points*`. Consequência: nenhuma tabela futura pode ter nome começando por `telemetry_points`, senão perde os dados no backup.
- Limitações (do registro deles): migrações aplicadas com `psql`, não com Flyway; só contagens por tabela; não testado na VM Oracle ARM; agendamento diário fica para a S-021.

## Item 6: retenção
- [FATO] Rodei na branch: `br.malhaviva.lgpd.*` (inclui `RetentionJobTest`), `JdbcTrackingIntegrationTest` (partições e TTL, V13) e `JdbcSessionAuditIntegrationTest`: 26 testes, 25 passaram, 1 falhou (ver "Falhas").
- [FATO] Cobertura do que importa aqui: dado fora do prazo é apagado e o recente fica (`RetentionJobTest`, inclusive `session_audit` com 31 dias apagado e 5 dias mantido; padrão de 30 dias); partição vencida de telemetria é removida (`JdbcTrackingIntegrationTest`).
- [FATO] A telemetria bruta sai por **descarte de partições horárias** (`telemetry_maintain_partitions`), não por `DELETE`; vale a mesma restrição de nome do item 5.
- [FATO] `RetentionJob` e `PartitionMaintenance` estão ligados no `Application.kt` e rodam na pilha viva, sem erro no log. Não esperei um ciclo real de 1 h; a evidência é por teste.
- **Lacuna 1:** a D-028 diz `train_events` por 30 dias, mas o `RetentionJob` não tem passo para `train_events`. Nada apaga essa tabela hoje; ela já tem 2 linhas dos testes (a S-020 vai usá-la).
- **Lacuna 2:** a D-028 menciona log de refresh com IP e user-agent por 30 dias; a S-017 não grava IP (D-030) e a S-019 trata o IP. Nada a fazer agora.

## Dados de teste na pilha `mv-s025`
Os itens 3 e 4 deixaram dados **sintéticos** na pilha, que eu não apaguei (apagar é destrutivo e não foi pedido). Contagens agora: `accounts` = 2 (`@s025x_17a4ed38` e `@s025_8vFA7DZR`), `session_audit` = 8, `train_events` = 2, `telemetry_points` = 0. Para voltar ao estado limpo (destrutivo, só com decisão): `docker compose -f infra/local/docker-compose.yml --env-file infra/local/.runtime/stack.env down -v` e `up.ps1` de novo.

## Falhas e riscos (nada escondido)
1. **`LgpdRoutesTest > signup requires a valid birth date ...` falhou nesta noite.** Causa: o teste calcula "amanhã" com `LocalDate.now()` (fuso do PC, BRT, `LgpdRoutesTest.kt:78`), mas o servidor valida a data de nascimento pela data UTC (`AuthRoutes.kt:139`). Entre 21h e 23h59 BRT o "amanhã" do teste é o "hoje" do servidor, e a data não é rejeitada. Passou à tarde. [INFERÊNCIA forte; não confirmei trocando o relógio.] Correção provável de uma linha (`LocalDate.now(ZoneOffset.UTC)`), **não aplicada** (fora do escopo).
2. **`infra/local/smoke.ps1` não rodava no PowerShell 5.1** (meu defeito): `"$What: esperado"` era lido como variável de drive. Corrigido para `"${What}:"` e a sintaxe dos quatro scripts conferida; a sessão que executou usou uma cópia corrigida e passou 7 de 7. A versão corrigida está nesta branch, mas **eu não reexecutei o script inteiro**.
3. **Exposição pública que continua ligada (anterior a esta pilha).** O servidor antigo da 8080 (build V13) e o `scripts/tunnel.ps1` + container `mv-tunnel` seguem de pé há horas. O Gist aponta para `https://transcript-nails-shoe-years.trycloudflare.com`, que leva a esse servidor antigo, com captcha e integridade de mentira. Não é a pilha S-025 e eu não mexi, mas é o risco da S-015 e da D-029 acontecendo agora.
4. A pilha S-025 também sobe com captcha e integridade de mentira (`MALHAVIVA_DEV_*`), em `0.0.0.0:8081`: só LAN.
5. O log da subida tem uma linha `ERROR` esperada do captcha de teste ("NoopCaptchaVerifier ativo") e um `WARN` de recuperação sem provedor de SMS/e-mail (fail-closed). Não são falhas.

## DECISÕES PENDENTES
1. **[ATUALIZAÇÃO 2026-12-01 22:30 BRT: o Luciano mandou o túnel e o Gist ficarem como estão para o campo de amanhã; nada foi parado.]** **Parar a exposição pública atual?** (pergunta original) Recomendo parar o `tunnel.ps1`/`mv-tunnel` e o servidor antigo da 8080 (reversível: sobem de novo) e esvaziar o Gist, já que não há teste de campo antes do termo M3, da S-019, da S-020 e do domínio (D-033, D-029). Não fiz porque não foi pedido.
2. **Limpar os dados sintéticos da pilha** (`down -v` e `up.ps1`) antes de usá-la amanhã cedo, ou deixá-los? Recomendo limpar na hora de usar, não antes.
3. **Porta da pilha nova:** ficou 8081 para não derrubar a 8080 antiga; ligar a 8080 depende da decisão 1.
4. **Regra de firewall da 8081** (administrador): só necessária se algum dia houver outro aparelho. Sem 2º computador, não criar.
5. **Agendamento do backup diário** (S-021) e o passo de `train_events` na retenção; correção do `LgpdRoutesTest`: em qual sprint (S-018, S-020, S-021)?

## PRÓXIMO PASSO
1. O Luciano decide a exposição pública (decisão 1).
2. Integrar os registros dos itens 3, 4 e 5 (da `feat/s-025-backup`) com este, quando as branches forem juntadas.
3. Se a pilha for usada amanhã cedo: `infra/local/up.ps1` (idempotente) a deixa de pé; `down.ps1` para sem apagar o banco.
