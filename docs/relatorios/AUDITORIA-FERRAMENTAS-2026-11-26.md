# Auditoria com ferramentas: parcial (2026-11-26)

Base: branch `feat/fase-1`, HEAD `ceedb93`. Alcance: só leitura. Nada de código foi alterado. Esta é a primeira passada (Bloco 2); o que não rodou está marcado como NÃO EXECUTADO.

## 1. Fatos confirmados (com evidência)
- Desde `db40a5d`: 132 arquivos, +5872/-250 (`git diff --stat db40a5d..HEAD`).
- Token de teste do piloto: `android/app/src/release/kotlin/br/malhaviva/app/IntegrityProvider.kt:11` só devolve `"dev-integrity"` se `BuildConfig.PILOT_INTEGRITY` (flag `-Pmalhaviva.pilot=true`, padrão `false`, `android/app/build.gradle.kts:144-145`). Build de loja envia `null`. O servidor só aceita com `MALHAVIVA_DEV_INTEGRITY=true`. Risco: build de piloto nunca pode ir à loja. Falta uma checagem na CI que barre `pilot=true` em release publicável.
- Pendência de campo (parada fora de estação sem gravar em `train_events`): o código atual gera `PAUSE_START`/`PAUSE_END` na transição de situação (`backend/.../tracking/live/TrainEvents.kt:97-114`). Aparenta corrigida pelos commits `ea6199e`/`ceedb93`; **não confirmado por teste nem por campo**.
- Mapa Android: osmdroid 6.1.20, tiles raster 2D (`android/feature/trains/.../TrainsMap.kt:147`); trem é `Marker` com ícone tingido; posição vem de `alongToLatLon(line, view.alongM)` (linha 62) e muda de uma vez a cada atualização (sem interpolação).
- iOS: nenhuma ocorrência de MapKit/MapLibre em `ios/`. Não há mapa equivalente.
- Cobertura Kover e contagem Android/iOS: continuam `[PENDENTE]` no `FINAL.md`; não rodei os testes.

## 2. Instant e Nhost (doc oficial via Context7)
| | Instant (InstantDB) | Nhost |
|---|---|---|
| Natureza | BaaS em tempo real, banco em grafo/triple-store, sincronização e cache offline no cliente | BaaS: Postgres + Hasura GraphQL + Auth + Storage + Functions |
| Self-hosting | Documentado (`apiURI`, `websocketURI` próprios) | Sim, 100% open source, exemplo docker-compose |
| PostGIS | Não aplicável (modelo próprio, não é Postgres relacional) | Suportado (`CREATE EXTENSION postgis`) |
| SDK observado na doc | JS/React e Python; Kotlin/Swift nativos não apareceram na consulta | SDK TypeScript; GraphQL serve a Android/iOS por HTTP |
- Encaixe no Malha Viva (leitura, sem decisão): o backend atual já tem ingestão assinada, k-anonimato, LGPD e SSE em Ktor + PostGIS + Valkey. Trocar por Instant perderia PostGIS e o controle de k-anonimato/retenção no servidor. Nhost é tecnicamente compatível com PostGIS, mas duplicaria auth (argon2id, MFA, recuperação já feitos) e exigiria reavaliar RIPD/operadores (dados de localização, região, transferência internacional R11).
- Recomendação provisória: **não adotar nenhum dos dois no núcleo de rastreamento**. Nhost poderia servir só a algo periférico (ex.: storage), se houver necessidade real. Papel de cada um continua `[A PREENCHER]` até você decidir. Não verifiquei preços, região em sa-east-1 nem SDK Kotlin/Swift (não confirmado na consulta).

## 3. NÃO EXECUTADO (aguardam autorização ou ambiente)
- `42crunch-audit` e `42crunch-scan` em `contracts/openapi.yaml`.
- `security-review` e `code-review` do diff `db40a5d..HEAD`.
- Testes Android/iOS e Kover (comandos longos; pedir confirmação).
- Reconciliar THREAT-MODEL §9 e RIPD §8 com os commits novos: **Bloco 3, espera "liberado"**.
- Fase 7/Google Sheets e Supabase (P2): faltam o link da planilha e o projeto Supabase [A PREENCHER].
- Ferramentas indisponíveis nesta sessão: aikido, alloydb, playwright (timeout de conexão), github (erro 400 de autorização), gitlab/vercel/airtable (sem OAuth).

## 4. Não se aplicam
Expo skills (app é nativo Compose/SwiftUI), Vercel (sem frontend web no escopo), promptfoo, ferramentas de vídeo, ActiveCampaign.

## 5. Frente F (mapa 3D e repaginação): só plano
Proposta e decisões pendentes estão no plano da sessão: fonte de tiles vetoriais (custo, ODbL, offline), 3D por extrusão MapLibre ou glTF, escopo da repaginação. Nada implementado.
