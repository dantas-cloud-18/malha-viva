# Cobertura de testes

Ferramenta: Kotlin Kover 0.9.11 (`org.jetbrains.kotlinx.kover`, ultima versao no Maven Central em 25/11/2026; funciona com Gradle 9.9.2, Kotlin 2.4.21 e AGP 9.5.2). Sem meta minima: a medicao e informativa.

Medido em 25/11/2026, branch `feat/fase-1`, com mudancas nao commitadas de outra sessao no working tree (o numero reflete esse estado, nao um commit).

## Como rodar

- Backend: `cd backend; .\gradlew.bat koverXmlReport koverHtmlReport` (saida em `backend/build/reports/kover/`).
- Android: `cd android; .\gradlew.bat koverXmlReport koverHtmlReport` (agregado em `android/build/reports/kover/`; por modulo em `<modulo>/build/reports/kover/report.xml`). Para uma variante: `koverXmlReportDebug` dentro do modulo.
- CI: passo nao bloqueante (`continue-on-error`) em `backend.yml` e `android.yml`, com upload do relatorio como artefato.

## Resultados medidos

### Backend (modulo unico)

| Escopo | Linhas | Ramos |
|---|---|---|
| Total | 2329 / 3385 = 68,8% | 1321 / 2320 = 56,9% |

Pacotes (linhas cobertas / total): `tracking.live` 432/468, `tracking.ingest` 291/326, `auth` 840/1010, `auth.recovery` 708/907, `lgpd` 34/508, `network` 0/54, `platform` 17/38, `platform.health` 0/11, raiz `br.malhaviva` 7/63.

### Android (so testes unitarios JVM, variante debug)

| Modulo | Linhas | Ramos |
|---|---|---|
| core:domain | 220 / 220 = 100% | 160 / 186 = 86,0% |
| core:data | 47 / 123 = 38,2% | 43 / 82 = 52,4% |
| core:designsystem | 47 / 175 = 26,9% | 6 / 26 = 23,1% |
| core:ui | 4 / 4 = 100% | sem ramos |
| feature:auth | 1270 / 1402 = 90,6% | 788 / 922 = 85,5% |
| feature:tracking | 270 / 453 = 59,6% | 160 / 289 = 55,4% |
| feature:trains | 405 / 589 = 68,8% | 228 / 370 = 61,6% |
| app | 30 / 223 = 13,5% | 16 / 32 = 50,0% |
| feature:achievements, alerts, onboarding, privacy, stations, widgets | sem codigo/testes (0 linhas) | sem ramos |
| **Agregado (raiz)** | **2301 / 4559 = 50,5%** | **1402 / 3016 = 46,5%** |

Testes unitarios Android executados: 291, 0 falhas.

## Exclusoes (Android)

Em `android/build.gradle.kts`, para todos os modulos: classes geradas (`BuildConfig`, `R`, `*_Factory`, `*_MembersInjector`, `Hilt_*`, `*_HiltModules*`, `*_GeneratedInjector`, `hilt_aggregated_deps`, `dagger.hilt.internal`), `*ComposableSingletons*` e tudo anotado com `@Composable` (telas Compose nao sao exercitadas por teste unitario JVM). O backend nao tem codigo gerado nem DI para excluir; nada excluido.

## Limitacoes

- Backend: o ambiente local nao tem Docker. Os testes que dependem de Postgres/Testcontainers falharam e ficaram de fora da cobertura: 45 de 272 testes falharam (`DatabaseIntegrationTest`, `NetworkSeedIntegrationTest`, `JdbcAuthIntegrationTest`, `JdbcTotpIntegrationTest`, `JdbcRecoveryIntegrationTest`, `JdbcTrackingIntegrationTest`, `LgpdRoutesTest`, `RetentionJobTest`, `GenderStatsTest`), mais 1 em `TrainClustererHistoricalEtaTest` (`NoSuchElementException`, nao relacionado a Docker; codigo em edicao por outra sessao). Para medir sem derrubar o build usei um init script local com `ignoreFailures = true` nas tarefas de teste (nao versionado). Por isso `lgpd`, `network`, `platform.health` e parte de `auth` aparecem subcobertos; no CI (Ubuntu com Docker) o numero deve subir.
- Android: so testes unitarios JVM; testes instrumentados nao entram. `feature:tracking` inclui arquivos ainda nao commitados da outra sessao.
- Lockfiles do Gradle nao mudaram: o plugin e resolvido no classpath de build do projeto e nao entra nos lockfiles de dependencias.
- Sem meta minima (`koverVerify` nao configurado).
