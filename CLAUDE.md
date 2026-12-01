# Malha Viva — CLAUDE.md

App de rastreamento de trens do Rio de Janeiro. Escopo atual: Ramal Santa Cruz.
Monorepo: `android/` (app) e `backend/` (API). Branch de trabalho: `feat/fase-1`.

## Stack
- Android: Kotlin 2.4, Jetpack Compose + Material 3, Hilt (KSP), Coroutines, osmdroid (mapa OSM), Play Services Location.
- Módulos: `app`, `core/designsystem`, `feature/auth`, `feature/tracking`, `feature/trains`.
- Backend: Ktor 3.6 (Netty), SSE para dados ao vivo, kotlinx.serialization.
- Banco: PostgreSQL + PostGIS 17-3.5, JDBC + HikariCP (sem ORM), migrações Flyway.
- Cache: Caffeine (in-process) e Valkey 8.
- Infra: Oracle Always Free (arm64), Docker Compose, Caddy (HTTPS), Cloudflare Tunnel.

## Regras
- Versões só nos version catalogs (`libs.versions.toml`). Android e backend têm catálogos separados.
- Schema só muda via nova migração Flyway (`V<n>__descricao.sql`). Nunca editar migração já aplicada.
- SQL sempre parametrizado (PreparedStatement). Nunca concatenar entrada do usuário.
- Geometria/distância: usar funções PostGIS, não calcular no Kotlin.
- Telemetria: lotes a cada 5 s; respeitar o rate limit por token (refill 0,5/s).
- Imagens Docker devem ter build arm64 (produção é Oracle Ampere).
- Segredos só via variáveis de ambiente / `.env` (fora do git). Nunca commitar chaves.
- LGPD: localização e dados de cadastro são dados pessoais. Coletar o mínimo, não logar.
- Novo código Android vai em módulo `feature/*`; componentes visuais em `core/designsystem`.

## Comandos
- Android: `cd android; ./gradlew assembleDebug ktlintCheck detekt test`
- Backend: `cd backend; ./gradlew build test` (Testcontainers exige Docker rodando)
- Dev local: `docker compose up -d`

## Antes de concluir uma tarefa
1. ktlint e detekt sem erros. 2. Testes passando. 3. Migração nova se o schema mudou.
4. Commit no padrão Conventional Commits: `feat(escopo): ...`, `fix(escopo): ...`.
