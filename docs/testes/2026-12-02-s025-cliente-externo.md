# S-025 itens 3 e 4: cliente externo simulado e GPS simulado

Data: 2026-12-02 (execução em 2026-12-01, 22:17 a 22:25 BRT). Alvo: pilha local do Hefesto, projeto compose `mv-s025` (da1558d, dev, só LAN), em `http://192.168.0.208:8081`. Só contas e posições SINTÉTICAS. Nenhum segredo, token, coordenada ou IP real foi copiado para este arquivo. A pilha e os containers `oracle-*` não foram alterados (só `GET`/`POST` da API, `SELECT` e `docker logs`).

## Resultado

| Item | Resultado |
|---|---|
| 3. Health pela LAN, de container em outra rede docker | **OK** (200, `{"status":"ok"}`) |
| 3. Cadastro, login, refresh sem cabeçalho, refresh com `X-Auth-Reason: restore`, token desconhecido | **OK** (201, 200, 200, 200, 401) |
| 3. Fluxo completo do `smoke.ps1` (inclui reuso e revogação da família) | **OK** (7 de 7), com uma **cópia corrigida** do script (ver defeito 1) |
| 3. `session_audit` | **OK**: REFRESH e RESTORE com OK, UNKNOWN com `device_id` nulo, REUSE e REVOKED; sem IP e sem token |
| 4. GPS simulado (`gps-sim.ps1`), 6 lotes de 5 pontos | **OK** (6 de 6 com 202, 30 pontos aceitos, 0 rejeitados) |
| 4. Log do backend: timestamp, endpoint, status, latência e `token_ref` | **OK** (8 de 8 linhas com os 5 campos) |
| 4. Log sem coordenadas nem token | **OK** (0 ocorrências nas buscas abaixo) |
| 4. `telemetry_points` | **0 linhas**, como esperado (a gravação depende do consentimento da S-020) |

## Item 3: evidências

Cliente externo: container descartável `nginx:alpine` (wget do busybox) numa rede docker própria, acessando o IP da LAN. Conta `@s025x_17a4ed38` (senha aleatória, não registrada).

```
health                 200  {"status":"ok"}
cadastro               201
login                  200
refresh sem cabecalho  200
refresh restore        200
refresh desconhecido   401
token de telemetria    201
```

`session_audit` desde o início do teste (colunas: `audit_id, event, device_id, result, occurred_at`):

| event | result | device_id nulo | linhas |
|---|---|---|---|
| REFRESH | OK | não | 2 |
| REFRESH | REUSE | não | 1 |
| REFRESH | REVOKED | não | 1 |
| REFRESH | UNKNOWN | **sim** | 2 |
| RESTORE | OK | não | 2 |

O CHECK de `result` está alargado (`OK, FAIL, REUSE, EXPIRED, REVOKED, UNKNOWN`), como na D-031. Os números batem com o que foi executado: 2 refresh OK (1 externo + 1 do smoke), 2 restore OK, 2 tokens desconhecidos, 1 reuso e 1 token mais novo revogado com a família.

## Item 4: evidências

Log `br.malhaviva.telemetry.access` (somente leitura, `docker logs`): 2 × `POST /v1/telemetry/tokens` 201 e 6 × `POST /v1/telemetry/batches` 202. Exemplo (o `token_ref` é um prefixo não reversível):

```
ts=2026-12-02T01:17:38.821Z endpoint="POST /v1/telemetry/batches" status=202 latency_ms=78 token_ref=dded8ede reason=""
```

Buscas no log do período: coordenadas (`-22.xxx`, `-43.xxx`) = 0; `Bearer`, `X-Signature`, `refresh_token`, `password`, `signing_key`, `integrity_token` = 0.

Observação: 30 pontos aceitos e `telemetry_points` = 0. Os pontos vão só para a memória (`LiveHub`) e geraram 2 `train_events`. Isso confirma o parecer do HUGIN: o backend de `da1558d` não persiste a telemetria bruta. A persistência, com opt-in e TTL de 7 dias, é a S-020.

## Defeitos e limitações

1. **`infra/local/smoke.ps1` não roda no PowerShell 5.1.** Linha 38: `"$What: esperado ..."` é lido como referência a variável de drive (`$What:`), erro de análise antes de executar qualquer passo. Correção: `"${What}: esperado ..."`. O script original não foi alterado; rodei uma cópia corrigida fora do repositório. **Ação para o Hefesto.**
2. **Cliente "externo" parcial.** O fluxo da API (item 3) veio de um container em outra rede docker, mas o tráfego sai do mesmo PC pelo IP da LAN; não é um segundo computador nem um celular. Os lotes assinados com HMAC (item 4) foram enviados pelo `gps-sim.ps1` rodando no próprio PC (os containers locais não têm PowerShell nem `curl`, e baixar uma imagem nova exigiria aprovação). A assinatura, o token e a aceitação dos lotes foram validados; o caminho de rede de um aparelho real ainda não.
3. O `gps-sim.ps1` usa o traçado do ramal vindo da API, com posições sintéticas; o `gps_trajeto.py` (emulador) não foi usado.
4. A conferência de `session_audit` e de `telemetry_points` foi só de contagem por evento e resultado, não de conteúdo individual.

## Dados de teste deixados na pilha (avisar o Hefesto)

Não apaguei nada, porque a regra proíbe alterar a pilha `mv-s025`. Contas sintéticas criadas: `@s025x_17a4ed38` (cliente externo) e `@s025_8vFA7DZR` (smoke). O `gps-sim.ps1` não cria conta (usa só token anônimo). Também ficaram as linhas de `session_audit` e 2 `train_events` desse teste. O Hefesto pode limpar se quiser.

## Limpeza feita

Container descartável e rede `mv-s025-ext-net` removidos; script temporário apagado.
