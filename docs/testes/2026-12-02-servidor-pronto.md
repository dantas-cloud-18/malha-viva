# S-025: servidor pronto para teste técnico (02/12, manhã)

Responsável: Hefesto. Branch `feat/s-017-observabilidade` (base `da1558d`). É teste TÉCNICO (D-033): sem teste de campo com o Vinicius, sem merge, sem tocar nos `oracle-*`. Os itens 3, 4 e 5 ficaram com outras sessões (divisão pedida pelo Luciano via ATENA); este registro cobre os itens 1, 2 e 6 e deixa os demais marcados.

## Resumo
| Item | Resultado |
|---|---|
| 1. Pilha limpa só com docker compose | **PASSOU** |
| 2. Flyway V1 a V14 e PartitionMaintenance | **PASSOU** |
| 3. Cliente externo (health, cadastro, login, refresh, `session_audit`) | **PENDENTE no 2º computador** (causa abaixo). Pelo IP da LAN a partir do próprio PC: só o health (200). Resto: outra sessão |
| 4. GPS simulado em `POST /v1/telemetry/*` | **NÃO feito por mim** (outra sessão) |
| 5. Backup sem `telemetry_points` e `telemetry_nonces`, com restauração | **NÃO feito por mim** (outra sessão, `feat/s-025-backup`) |
| 6. Retenção | **PASSOU nos testes de retenção**; 1 falha de teste fora do escopo (item "Falhas"); 2 lacunas anotadas |

## Item 1: pilha limpa só com compose
- Comando único, sem passo manual: `infra/local/up.ps1` (arquivos novos em `infra/local/`). Ele gera os segredos uma vez em `infra/local/.runtime/stack.env` (ignorado pelo git; confirmado com `git check-ignore`), constrói o backend e roda `docker compose up -d --build --wait`.
- [FATO] Projeto compose `mv-s025`, volume e rede novos; containers `mv-s025-db-1` (`postgis/postgis:17-3.5`), `mv-s025-cache-1` (`valkey/valkey:8`, só cache) e `mv-s025-backend-1`, os três `healthy`/`Up`. Banco e cache sem porta publicada; backend em `0.0.0.0:8081` (a 8080 do servidor antigo ficou intacta).
- [FATO] `GET /v1/health` = 200 `{"status":"ok"}` em `http://127.0.0.1:8081` e em `http://192.168.0.208:8081` (IP da LAN, chamado do próprio PC).
- [FATO] Nenhum segredo apareceu no log da subida (0 ocorrências de `PASSWORD=`, `SECRET=`, `PEPPER=`, `OTP_KEY=`).
- Observações: a primeira subida inclui o build do backend e o download das imagens. Os containers têm `restart: unless-stopped`.

## Item 2: Flyway e manutenção de partições
- [FATO] `flyway_schema_history`: versões 1 a 14 (`network`, `telemetry`, `accounts`, `sessions`, `recovery`, `roles totp`, `totp lockout`, `admin enroll code`, `totp backup codes`, `lgpd`, `ramal santa cruz network`, `gender`, `fix partition maintenance`, `session audit`), todas `success`; 0 falhas. Log: "Successfully applied 14 migrations ... now at version v14", aplicadas sobre schema vazio.
- [FATO] PostGIS 3.5.2; malha do ramal com 23 estações e 22 trechos (V11).
- [FATO] `session_audit` com colunas `audit_id`, `event`, `device_id`, `result`, `occurred_at` (sem IP nem token) e CHECKs: `event` em REFRESH/RESTORE; `result` em OK, FAIL, REUSE, EXPIRED, REVOKED, UNKNOWN.
- [FATO] `PartitionMaintenance` (V13) roda ao subir e a cada 15 min: 4 partições horárias de `telemetry_points` (`2026120201` a `2026120204`), sem erro no log. `telemetry_points` = 0 linhas (esperado: a gravação depende do consentimento da S-020).
- [FATO] TTL da telemetria bruta: o padrão do código é 24 h; o compose define `MALHAVIVA_POSITION_TTL_HOURS=168` (7 dias, D-028).

## Item 3: segundo computador na LAN
- **PENDENTE.** Causa: o Luciano informou que não haverá 2º computador (2026-12-02 01:08 UTC).
- Alternativa aprovada e executada: chamar o IP da LAN do próprio PC (só leitura): 200. Isso prova que o servidor escuta fora do loopback; **não prova o firewall nem outro aparelho**.
- [FATO] Existe a regra de firewall "Malha Viva backend 8080" (perfil Any). **Não existe regra para a 8081**: outro aparelho na rede não alcançaria esta pilha até alguém rodar (administrador) o comando que o `up.ps1` imprime.
- Cadastro, login, refresh (com e sem `X-Auth-Reason: restore`) e conferência do `session_audit`: ficam com a outra sessão. Deixei `infra/local/smoke.ps1`, **escrito mas não executado por mim**.

## Item 4: GPS simulado
- Não executado por mim. Deixei `infra/local/gps-sim.ps1` (traçado vindo da API, token com integridade de desenvolvimento e lotes assinados), **também não executado**. O `gps_trajeto.py` existente fala com o emulador por `adb`, não com a API.
- Nota para quem executar: a ingestão atual não grava em `telemetry_points` (as posições vão para o `LiveHub`, em memória); o log de `POST /v1/telemetry/*` é a evidência.

## Item 5: backup
- Não executado por mim. Fica com a sessão em `feat/s-025-backup` (D-034: excluir `telemetry_points` e `telemetry_nonces`, com teste de restauração).

## Item 6: retenção
- [FATO] Rodei na branch: `br.malhaviva.lgpd.*` (inclui `RetentionJobTest`), `JdbcTrackingIntegrationTest` (partições e TTL, V13) e `JdbcSessionAuditIntegrationTest`: 26 testes, 25 passaram, 1 falhou (ver "Falhas").
- [FATO] Cobertura do que importa aqui: dado fora do prazo é apagado e o recente fica (`RetentionJobTest`, inclusive `session_audit` com 31 dias apagado e 5 dias mantido; padrão de 30 dias); partição vencida de telemetria é removida (`JdbcTrackingIntegrationTest`).
- [FATO] O `RetentionJob` e o `PartitionMaintenance` estão ligados no `Application.kt` e rodam na pilha viva (sem erro no log). Não esperei um ciclo real de 1 h; a evidência é por teste.
- **Lacuna 1:** a D-028 diz `train_events` por 30 dias, mas o `RetentionJob` não tem passo para `train_events`. Nada apaga essa tabela hoje (hoje ela fica vazia; a S-020 vai usá-la).
- **Lacuna 2:** a D-028 menciona log de refresh com IP e user-agent por 30 dias; a S-017 não grava IP (D-030) e a S-019 trata o IP. Nada a fazer agora.

## Falhas e riscos (nada escondido)
1. **`LgpdRoutesTest > signup requires a valid birth date ...` falhou nesta noite.** Causa: o teste calcula "amanhã" com `LocalDate.now()` (fuso do PC, BRT, `LgpdRoutesTest.kt:78`), mas o servidor valida a data de nascimento pela data UTC (`AuthRoutes.kt:139`). Entre 21h e 23h59 BRT o "amanhã" do teste é o "hoje" do servidor, e a data não é rejeitada. Passou à tarde. [INFERÊNCIA forte; não confirmei trocando o relógio.] Correção provável de uma linha (`LocalDate.now(ZoneOffset.UTC)`), **não aplicada** (fora do escopo).
2. **Exposição pública que continua ligada (anterior a esta pilha).** O servidor antigo da 8080 (build V13) e o `scripts/tunnel.ps1` + container `mv-tunnel` seguem de pé há horas. O Gist aponta para `https://transcript-nails-shoe-years.trycloudflare.com`, que leva a esse servidor antigo, com captcha e integridade de mentira. Não é a pilha S-025 e eu não mexi, mas é o risco da S-015 e da D-029 acontecendo agora.
3. A pilha S-025 também sobe com captcha e integridade de mentira (`MALHAVIVA_DEV_*`), em `0.0.0.0:8081`: qualquer um na mesma rede, com a regra de firewall criada, consegue se cadastrar. Só LAN.
4. `smoke.ps1` e `gps-sim.ps1` nunca rodaram: podem ter erro.
5. O log da subida tem uma linha `ERROR` esperada do captcha de teste ("NoopCaptchaVerifier ativo") e um `WARN` de recuperação sem provedor de SMS/e-mail (fail-closed). Não são falhas.

## DECISÕES PENDENTES
1. **Parar a exposição pública atual?** Recomendo parar o `tunnel.ps1`/`mv-tunnel` e o servidor antigo da 8080 (reversível: sobem de novo) e esvaziar o Gist, já que não há teste de campo antes do termo M3, da S-019, da S-020 e do domínio (D-033, D-029). Não fiz porque não foi pedido.
2. **Porta da pilha nova:** ficou 8081 para não derrubar a 8080 antiga. Se quiserem a 8080 (e o túnel apontando para ela), isso depende da decisão 1.
3. **Regra de firewall da 8081** (administrador): só necessária se algum dia houver outro aparelho. Sem 2º computador, não criar.
4. **Teste de `LgpdRoutesTest`** e **passo de `train_events` na retenção:** entram em qual sprint (S-018, S-020)?

## PRÓXIMO PASSO
1. A sessão do PC executa os itens 3, 4 e 5 contra `http://127.0.0.1:8081` (ou o IP da LAN) e completa este registro.
2. O Luciano decide a exposição pública (decisão 1).
3. Se a pilha for usada amanhã cedo: `infra/local/up.ps1` (idempotente) a deixa de pé; `down.ps1` para sem apagar o banco.
