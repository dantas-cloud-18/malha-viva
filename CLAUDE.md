# Malha Viva — CLAUDE.md

App de rastreamento de trens do Rio de Janeiro. Escopo atual: Ramal Santa Cruz.
Monorepo: `backend/` (Ktor), `android/`, `ios/`, `contracts/`, `infra/`. Responder em português do Brasil.

## Stack
- Android: Kotlin, Jetpack Compose + Material 3, Hilt (KSP), Coroutines, osmdroid, Play Services Location.
- Módulos Android: `app`, `core/designsystem`, `feature/auth`, `feature/tracking`, `feature/trains`.
- Backend: Ktor (Netty), SSE para dados ao vivo, kotlinx.serialization.
- Banco: PostgreSQL + PostGIS, JDBC + HikariCP (sem ORM), migrações Flyway.
- Cache: Caffeine (in-process) e Valkey.
- Infra: Oracle Always Free (arm64), Docker Compose, Caddy (HTTPS), Cloudflare Tunnel.

## Regras
- Contratos mandam: altere `contracts/*.yaml` antes do código.
- Versões: consulte Maven Central / Google Maven, não a memória. Altere só nos `libs.versions.toml` (Android e backend são separados).
- Schema muda só via nova migração Flyway (`V<n>__descricao.sql`). Nunca editar migração aplicada.
- SQL sempre parametrizado (PreparedStatement).
- Geometria/distância: funções PostGIS, não cálculo em Kotlin.
- Telemetria: lotes a cada 5 s; respeitar rate limit por token (refill 0,5/s).
- Imagens Docker com build arm64.
- Sem segredos, sem `.env` no git.
- LGPD: localização e cadastro são dados pessoais. Coletar o mínimo, não logar.
- Código de produção sem rastros de ferramentas de IA; este arquivo e `.claude/` ficam fora dos releases.
- Código Android novo em `feature/*`; componentes visuais em `core/designsystem`.

## Comandos (PowerShell)
- Android: `cd android; .\gradlew.bat assembleDebug ktlintCheck detekt test`
- Backend: `cd backend; .\gradlew.bat build test` (Testcontainers exige Docker rodando)
- Dev local: `docker compose up -d`

## Antes de commitar
1. `ktlintCheck` e `detekt` no módulo alterado. 2. Testes verdes. 3. Migração nova se o schema mudou.
4. Conventional Commits, commits pequenos, uma branch por fase.
