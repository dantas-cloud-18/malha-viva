# Visão geral do Malha Viva

Base: branch `claude/project-thread-49oug9`, commit `9d3ad24` (2026-12-02). Gerado em 2026-12-03.

Legenda: **[V]** VERIFICADO (com arquivo, commit ou registro citado) · **[I]** INFERIDO (raciocínio explicado) · **[D]** DESCONHECIDO (o que falta para verificar).

Ordem das fontes (regra do projeto): (1) repositório; (2) `docs/runbook.md` e `docs/testes/`; (3) evidências citadas; (4) memória do projeto. Divergências estão na seção 8.

---

## 1. O que é o produto

- App nativo de rastreamento colaborativo de trens. V1: Ramal Santa Cruz (Realengo ↔ Santa Cruz, ida e volta). **[V]** `README.md`, `ARCHITECTURE.md`, `docs/contexto.md`.
- Os dados vêm do GPS dos próprios passageiros que optam por compartilhar. Não há fonte de dados de empresa. **[V]** `docs/contexto.md`.
- Problemas conhecidos declarados: imprecisão, travamentos e baixo fps. **[V]** `docs/contexto.md`. No aparelho de teste ASUS_A001D, o mapa ficou entre 6 e 30 fps no trecho denso. **[V]** `docs/ESTADO.md`, seção 26/11.
- Estado funcional declarado: rastreamento do trem e mapa 3D. Em desenvolvimento: novos ramais, precisão e novos usuários. **[V]** `docs/contexto.md`.
- Fase de teste: teste de campo em 02/12/2026. Resultado parcial: critério C1 (reconexão do túnel) passou como amostra única; C3-T (lacunas) ficou parcial; expurgo de dados pendente. **[V]** registros em `docs/testes/2026-12-02-*.md`; consolidado do campo no arquivo de projeto `2026-12-02-resultado-campo.md` (fonte 3, fora do repositório).
- Dono do produto: Luciano. Testador de campo: Vinicius. **[V]** papéis nos registros; nomes usados aqui apenas como papéis.

## 2. Arquitetura e componentes

| Componente | Tecnologia | Estado | Fonte |
|---|---|---|---|
| Backend | Kotlin + Ktor, JDK 21, Gradle | Código em `backend/src/main/kotlin/br/malhaviva/` | [V] |
| Banco | PostgreSQL + PostGIS (`postgis/postgis:17-3.5`) | Em `docker-compose.yml` | [V] |
| Cache | Valkey 8, só cache (`expires_at` no Postgres é a verdade) | Em `docker-compose.yml`; decisão D-008 | [V] |
| Migrações | Flyway, V1 a V14 | `backend/src/main/resources/db/migration` | [V] |
| API | OpenAPI 3 em `contracts/openapi.yaml` (cerca de 45 caminhos) | Contrato vem antes do código (CLAUDE.md) | [V] |
| Tempo real | `LiveHub`, `TrainClusterer`, SSE e polling | SSE existe no contrato; o app usa polling de 5 s (D-017) | [V] código e D-017; [I] uso do polling |
| Android | Kotlin, Jetpack Compose, módulos `core` e `feature` | `settings.gradle.kts` inclui `:core:{ui,designsystem,data,domain}` e nove `:feature:*` | [V] |
| iOS | SwiftUI, `MalhaVivaKit`, XcodeGen | Estrutura em `ios/`; build exige macOS | [V] estrutura; [D] estado funcional (ESTADO: "macOS para o iOS" pendente) |
| Túnel e descoberta | Cloudflare Tunnel; URL pública descoberta por um arquivo de configuração | `scripts/tunnel.ps1`; registro de `ServerDiscovery` | [V] `docs/ESTADO.md`, `docs/sessoes/2026-12-02-hefesto-estado.md` |
| Infra local | Scripts PowerShell e compose | `infra/local/` (projeto `mv-s025`) | [V] |
| Infra piloto | VM Ubuntu ARM com Postgres, backend e Caddy | `infra/oracle/` | [V] arquivos; [D] onde roda hoje (seção 8) |
| Infra futura | AWS sa-east-1 (ECS/Fargate, RDS, ElastiCache) em Terraform | `infra/terraform/`; destino futuro (D-001, D-026) | [V] arquivos; [I] não em uso |
| CI | GitHub Actions: `android`, `backend`, `ios`, `repo`, `security` | `.github/workflows/` | [V] |

Endpoints relevantes (`contracts/openapi.yaml`):
- Saúde: `GET /v1/health`. **[V]** `docs/runbook.md`.
- Conta e sessão: `/auth/accounts`, `/auth/token`, `/auth/login/mfa`, `/auth/refresh`, `/auth/logout`, `/auth/recovery*`. **[V]**
- Perfil e dados: `/me`, `/me/devices`, `/me/contacts`, `/me/mfa/totp*`, `/me/consents*`, `/me/export`. **[V]**
- Telemetria: `/telemetry/tokens` (token anônimo), `/telemetry/batches` (lote assinado). **[V]**
- Leitura pública: `/corridors/{corridor}/trains`, `/trains/stream` (SSE), `/stations/crowding`, `/stations/{id}/checkins`. **[V]**
- Rede: `/network/corridors/{corridor}`. **[V]**

Segurança de ingestão (estado do código, conforme o modelo de ameaças): token anônimo sem conta; lote assinado com nonce e janela de ±60 s; validação de sinais (MOCK, ACCURACY, STALE, velocidade implausível, fora do corredor). **[V]** `docs/THREAT-MODEL.md`, seção 2.

Limites conhecidos (não implementado, segundo o modelo de ameaças): CAPTCHA real; atestação real (Play Integrity, App Attest); armazenamento compartilhado de nonces e tokens (hoje em memória de um nó); pinning TLS; CORS; limite de taxa nas leituras públicas; detecção de mock location no cliente. **[V]** `docs/THREAT-MODEL.md`, seção 1 e tabelas de ameaças.

## 3. Fluxo do usuário

1. **Cadastro.** Handle `@usuário` público; senha com argon2id e pepper; telefone e e-mail opcionais, usados só para segurança e recuperação. **[V]** `docs/lgpd/RIPD.md`, D-003. CAPTCHA e atestação ainda são stubs de desenvolvimento; o release não emite token de atestação. **[V]** `docs/THREAT-MODEL.md`.
2. **Login.** Senha, depois TOTP opcional, com códigos de backup de uso único. Trava por conta após 10 erros (15 min). **[V]** `docs/THREAT-MODEL.md`, seção 2 e 3.
3. **Consentimento.** Consentimento por finalidade (`/me/consents/{purpose}`), com histórico. Faixa etária e consentimento parental existem no código (`lgpd/AgeGate.kt`, `lgpd/ParentalConsent.kt`). **[V]** código. Fluxo exato de tela: **[D]**.
4. **Rastreio.** Opt-in. Check-in na estação com raio de 150 m, precisão ≤ 50 m, ≥ 2 leituras em 30 s. Envio em lote a cada 5 s (D-019). Descarte de 300 m no início e no fim da viagem. **[V]** `docs/THREAT-MODEL.md` e `docs/ESTADO.md`. Serviço em primeiro plano: **[V]** `docs/relatorios/FINAL.md`.
5. **Encerramento perto da estação.** A regra esperada é 3 leituras a mais de ~150 m da linha, em ~2 min. **[D]** confirmação no código. A parada automática em Santa Cruz **não foi medida** no campo de 02/12. **[V]** registro do campo (`2026-12-02-resultado-campo.md`).
6. **Mapa.** MapLibre 13.7.1 com tiles OpenFreeMap; vagões 3D em Filament, com fallback para extrusão. Prédios 3D escondidos por decisão do usuário (`hideBuildings3d`). Alternância Lista/Mapa (D-020). **[V]** `docs/ESTADO.md` (registro de 26/11).
7. **Sem sinal e diagnóstico.** Tela de diagnóstico em tela cheia (E8) e faixa de status de conexão (E3). **[V]** mensagens de commit `d2113de`, `6846724`.

## 4. Dados, privacidade e retenção

Dois planos separados por desenho: identidade (conta, sessão) e telemetria (posições com ID efêmero, sem conta, aparelho ou IP). **[V]** `docs/THREAT-MODEL.md`, seção 1.

| Dado | Prazo | Fonte |
|---|---|---|
| Posições brutas (`telemetry_points`) | 24 h pelos documentos; ver divergência D1 | [V] `docs/lgpd/RETENCAO.md`, D-006 |
| Eventos de trem (`train_events`) | 30 dias (commit `df8c556`, S-034) | [V] commit; RETENCAO.md dizia "a definir" (versão antiga) |
| Auditoria de sessão (`session_audit`, V14) | 30 dias (D-028) | [V] `RETENCAO.md`, `RetentionJob` |
| OTP | Expira em até 10 min; limpeza física não implementada | [V] `RETENCAO.md` |
| Logs de acesso (IP, rota) | 6 meses, Marco Civil art. 15; configuração na infra pendente | [V] `RETENCAO.md` |
| Backup do banco | D-026: backup diário obrigatório (S-017) | [V] `docs/decisoes.md`, `docs/sprint.md` |

- Menores de 18 anos: compartilhamento bloqueado (`sharingBlocked`). Verificação de idade e perfil de idade estão marcados como não implementados. **[V]** `docs/THREAT-MODEL.md`.
- Gênero: opcional, em stand-by (`GENDER_ENABLED=false`, D-024). **[V]**
- RIPD, LIA, retenção, política de privacidade e termos em `docs/lgpd/` são **rascunhos que exigem revisão jurídica**; há placeholders (`[RAZÃO SOCIAL]`, `[CNPJ]`, `[NOME DO ENCARREGADO]`). **[V]**. Parecer jurídico: **[D]**.
- Registro de consentimento versionado e exclusão de conta completa: marcados como NÃO IMPLEMENTADO no modelo de ameaças e no RETENCAO. **[V]**
- Política de versão do termo: valor divergente entre fontes (D2). **[D]** qual vale.

## 5. Distribuição e versões do APK

- Versão no código: `versionName` padrão `0.1.9`, `versionCode` padrão `10`. **[V]** `android/app/build.gradle.kts`.
- Tag `v0.1.8`, commit `0bec954`, APK assinado, `versionCode` 9. **[V]** `docs/sessoes/2026-12-02-hefesto-estado.md`. Divergência: `docs/ESTADO.md` diz "código 8" (D3).
- APK de campo: 0.1.8 (congelado, D-037 pela memória do projeto; não há D-037 em `docs/decisoes.md`). **[V]** memória (fonte 4); **[D]** registro no repositório.
- Distribuição: `docs/decisoes.md` D-022 diz "APK direto, sem release no GitHub". `docs/publicacao/APK-PILOTO.md` descreve um pré-release no GitHub (D4).
- Build de release exige keystore nas variáveis de ambiente e URL `https`; sem assinatura o APK não instala. **[V]** `docs/publicacao/APK-PILOTO.md`.
- Publicação em loja: rascunhos de Data Safety, classificação, ficha e localização em segundo plano. Submissão pendente. **[V]** `docs/publicacao/`, `docs/relatorios/FINAL.md`.

## 6. Processo de trabalho e papéis

- Papéis de agentes: ATENA (integra), MÍMIR (arquitetura e backend), ÍRIS (UX), HEFESTO (implementa só o aprovado), TÊMIS (revisa), HEIMDALL (testa), HUGIN (segurança), ARGOS (tokens). **[V]** `docs/contexto.md`, `docs/prompts/`, `docs/sessoes/`.
- Há duas taxonomias de papéis. `docs/contexto.md` e as instruções do projeto nomeiam papéis com pequenas diferenças (por exemplo, MÍMIR só propõe em um e faz backend em outro). **[V]** D5.
- Fluxo: pedido → análise → proposta → aprovação do Luciano → implementação → revisão → teste → relatório. Só o Luciano aprova; merge na main só com aprovação. **[V]** instruções do projeto; `docs/sessoes/2026-12-02-hefesto-estado.md`.
- Regras de código (CLAUDE.md): Conventional Commits; commits pequenos; antes de commit, `ktlintCheck` e `detekt` no módulo alterado e testes verdes; contrato antes do código; sem segredo nem `.env`. **[V]**
- Níveis de modelo por tipo de tarefa e trava de aprovação de nível (Bloco 1, 2 e 3). **[V]** `CLAUDE.md`.
- Testes de campo registrados em `docs/testes/AAAA-MM-DD-<tema>.md`. **[V]**
- Sprints (`docs/sprint.md`) e decisões (`docs/decisoes.md`) são registros de status PROPOSTO, APROVADO ou FEITO. **[V]**

## 7. Estado atual e pendências

**Repositório.**
- `claude/project-thread-49oug9` está em `9d3ad24`, 69 commits à frente de `main` (`51a54c3`). O trabalho de app e backend está nesse branch, sem merge na main. **[V]** `git rev-list --count main..HEAD`.
- O clone local tem só este branch e `main`. Outros branches citados nos registros (`feat/s-017-observabilidade`, `feat/mapa-3d-motion`) não estão aqui. **[V]**

**Sprints e decisões.**
- `docs/sprint.md` (no repositório): S-016 APROVADO; S-017 e S-018 PROPOSTO. **[V]**
- Memória do projeto: S-036 a S-041 aprovados e outras decisões até D-057. Não verificado no repositório. **[D]** (ver D6).

**Campo de 02/12.**
- Critérios no consolidado do campo (fonte 3): C1 passou; C2 passou pelo lado do PC, sem ponto de 4G; C3-T parcial, com lacuna de 40,1 s sem causa comprovada; C3-E não avaliável; C5 parcial; C8 expurgo pendente. **[V]** `2026-12-02-resultado-campo.md`.
- Achados técnicos registrados para correção: envio com cadência de ~10 s em vez de 5 s; rajada de 429 sem `Retry-After`; lacuna inicial de 80,2 s; reenvio do acúmulo. **[V]** mesmo arquivo; cadência e causa: **[D]**.
- `TrackingTest` com 4 falhas, já na tag `v0.1.8` (S-018). **[V]** `docs/ESTADO.md`.

**Pendências abertas.**
1. Destino da hospedagem: Oracle (D-026) ou AWS (D-001). **[V]** decisão; estado real **[D]** (D1).
2. Backup diário do Postgres (S-017) e deploy 100% Docker (S-018). **[V]** `docs/sprint.md`.
3. CAPTCHA, atestação e armazenamento compartilhado de limites: NÃO IMPLEMENTADO. **[V]** `docs/THREAT-MODEL.md`.
4. Lista de estações Realengo ↔ Santa Cruz: `docs/trecho.md` é um placeholder (`[DADO QUE FALTA]`). **[V]**
5. Papel de Expo, InstantDB e Nhost: `CLAUDE.md` marca como `[A PREENCHER]`. Não há integração com InstantDB ou Nhost no backend ou nos apps (a busca só achou palavras como "instantiate" em testes). **[V]** para a ausência no código; papel planejado **[D]**.
6. Design system: `docs/design.md` está vazio (`[DADO QUE FALTA]`). **[V]**
7. Revisão jurídica e aprovação do RIPD e da retenção. **[V]** pendência; prazo **[D]**.
8. Política de privacidade da localização (isenção de 250 m) pendente de decisão de RIPD. **[V]** memória (fonte 4).

## 8. Divergências entre fontes

| ID | Tema | Fonte A | Fonte B | Tratamento |
|---|---|---|---|---|
| D1 | Retenção de posições | RETENCAO.md, D-006 e ARCHITECTURE: 24 h | Backend: nenhum código de `main/kotlin` referencia `telemetry_points` (só a V2 a cria). Memória: posição só em memória. `docs/sessoes/` configura TTL de 168 h para posições | **Não resolvido.** Confirmar se `telemetry_points` é gravado. |
| D2 | Versão do termo | Registro do Hefesto: `beta-interno-0.1` | Registro do campo: `beta-interno-0.2`; app grava `2026-11-25` | **Não resolvido.** Verificar `MALHAVIVA_POLICY_VERSION` e o app. |
| D3 | `versionCode` do 0.1.8 | `docs/sessoes/`: 9 | `docs/ESTADO.md`: 8 | **Não resolvido.** Conferir a tag. |
| D4 | Distribuição do APK | D-022: sem release no GitHub | `APK-PILOTO.md`: pré-release no GitHub | **Não resolvido.** Decisão do Luciano. |
| D5 | Papéis de agentes | `docs/contexto.md` | Instruções do projeto | Sem impacto no código. Unificar. |
| D6 | Decisões D-028 a D-057 | Citadas em `docs/` e na memória | `docs/decisoes.md` vai só até D-027 | Registrar as decisões no `decisoes.md`. |
| D7 | Hospedagem | README e ARCHITECTURE: AWS | D-026: Oracle + túnel; `infra/oracle/`: VM Ubuntu; memória: containers `oracle-*` no PC do desenvolvedor, sem VM | **Não resolvido.** Confirmar onde o servidor roda. |
| D8 | Stack declarada | `docs/contexto.md`: "InstantDB" e "GitHub Actions" | Código: Ktor e PostgreSQL; sem InstantDB | Atualizar `contexto.md`. |
| D9 | Plataforma | `docs/contexto.md`: "Android" | README: Android e iOS | Definir o escopo. |
| D10 | Valores de `docs/ESTADO.md` | Seção 26/11 marcada como "não reverificada" | Commits de 01 e 02/12 | Tratar a seção como histórica. |

## 9. Pontos DESCONHECIDOS

1. Se `telemetry_points` é gravado em produção (D1).
2. Valor de `policy_version` em produção (D2).
3. Local e forma de execução do servidor de piloto hoje (D7).
4. Versão e `versionCode` reais do APK de campo (D3).
5. Estado funcional do iOS.
6. Parecer jurídico sobre retenção e base legal (RIPD, LIA, termos).
7. Regra exata de parada automática em Santa Cruz (no código).
8. Causa das lacunas de envio do campo de 02/12 (cadência, 4G, segundo plano).
9. Estado dos sprints S-036 a S-041 e das decisões D-046 a D-057 no repositório.
10. Papel de Expo, InstantDB e Nhost.

## 10. Fontes

Repositório (`9d3ad24`): `README.md`, `ARCHITECTURE.md`, `SECURITY.md`, `CLAUDE.md`, `docker-compose.yml`, `contracts/openapi.yaml`, `backend/src/main/resources/db/migration/`, `android/settings.gradle.kts`, `android/app/build.gradle.kts`, `.github/workflows/`, `infra/local/README.md`, `infra/oracle/README.md`, `docs/ESTADO.md`, `docs/decisoes.md`, `docs/sprint.md`, `docs/contexto.md`, `docs/runbook.md`, `docs/THREAT-MODEL.md`, `docs/lgpd/RETENCAO.md`, `docs/lgpd/RIPD.md`, `docs/publicacao/APK-PILOTO.md`, `docs/relatorios/FINAL.md`, `docs/sessoes/2026-12-02-hefesto-estado.md`, `docs/testes/` (registros de 01 e 02/12).

Fora do repositório (citados como fonte 3 e 4): `2026-12-02-resultado-campo.md` (arquivo de projeto) e memória do projeto (resumo fornecido pelo coordenador, não verificado no repositório).
