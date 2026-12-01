# Teste do servidor local (S-016), 2026-12-01

Responsável: Hefesto. Procedimento: `docs/runbook.md`.

## Resultado
| Item | Resultado |
|---|---|
| JDK 21 (Temurin 21.0.13) | OK |
| Docker Desktop | Estava parado; Dantas abriu manualmente. OK depois disso |
| Portas 8080 e 5432 | Livres |
| Postgres via `docker compose up -d --wait db` (projeto `malha-viva`) | OK, healthy |
| `gradlew.bat test` | BUILD SUCCESSFUL (2 min 7 s) |
| Servidor (`gradlew.bat run`) | Subiu em 3,8 s, 13 migrações Flyway aplicadas (v13) |
| `GET /v1/health` em 127.0.0.1:8080 | 200 `{"status":"ok"}` |
| `GET /v1/health` em 192.168.0.208:8080 (IP da LAN, do próprio PC) | 200 `{"status":"ok"}` |
| Escuta em todas as interfaces | Sim (`::`:8080, java) |
| 2º computador | **PENDENTE**: precisa da regra de firewall (admin) e do teste manual |

## Achados
- [FATO] O endpoint de saúde já existia, mas em `/v1/health`, não `/health`.
- [FATO] A rede do PC está classificada como "Pública" e não há regra de entrada para 8080. Sem a regra do runbook (seção 7), o 2º computador deve falhar.
- [FATO] Containers `oracle-backend-1`, `oracle-tunnel-1` e `oracle-db-1` subiram sozinhos com o Docker Desktop. Não foram tocados.
- [FATO] Mudança de código: `Application.kt` agora lê `HOST` (padrão `0.0.0.0`).
- [PENDENTE] `.env.example`: a permissão da sessão bloqueia ler/escrever `.env*`. O modelo de variáveis está em `docs/runbook.md`, seção 3.
- [PENDENTE] Contagem exata de testes não registrada (leitura de `build/test-results` bloqueada); só o status do Gradle.
