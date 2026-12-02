# Pilha local do teste técnico (S-025)

Postgres/PostGIS 17 + Valkey (só cache) + backend Ktor, só com `docker compose`. Projeto `mv-s025` (não mexe no projeto `oracle` do piloto).

| Script | O que faz |
|---|---|
| `up.ps1 [-Port 8081] [-Loopback]` | Gera os segredos uma vez em `.runtime/stack.env` (fora do git), constrói o backend e sobe tudo, esperando o health. Idempotente. |
| `down.ps1` | Para a pilha **sem apagar** o banco (o volume `mv-s025_dbdata` continua). |
| `smoke.ps1 -BaseUrl <url>` | Health, cadastro, login, refresh (com e sem `X-Auth-Reason: restore`), token desconhecido e reuso. Executado: 7 de 7 (2026-12-02). |
| `gps-sim.ps1 -BaseUrl <url>` | GPS simulado pelo traçado da API, com token e lotes assinados em `/v1/telemetry/*`. Executado: 6 de 6 lotes com 202 (2026-12-02). |

- URL local: `http://127.0.0.1:8081/v1/health`. Pela LAN, `http://<IP do PC>:8081`; outro aparelho precisa da regra de firewall que o `up.ps1` imprime (administrador).
- Banco só na rede interna do compose: `docker compose -f docker-compose.yml --env-file .runtime\stack.env exec db psql -U malhaviva -d malhaviva`.
- **Só LAN.** Captcha e integridade de mentira (`MALHAVIVA_DEV_*`); não expor na internet.
- Telemetria bruta: `MALHAVIVA_POSITION_TTL_HOURS=168` (D-028). `session_audit`: 30 dias, sem IP e sem token.
- Para apagar tudo (destrutivo, só à mão): `docker compose -f docker-compose.yml --env-file .runtime\stack.env down -v`.
