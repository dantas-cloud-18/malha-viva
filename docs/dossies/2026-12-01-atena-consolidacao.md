PAPEL: ATENA

# Consolidação das extrações — 2026-12-01

Entrada: `docs/dossies/extracoes.md` (Chat principal, Fork 1, Fork 2).
Regra de precedência (sua): forks mais recentes prevalecem. **[PRESSUPOSTO]** ordem de recência = Chat principal < Fork 1 < Fork 2 (o arquivo rotula o Fork 1 como "mais antigo" e o Fork 2 vem depois).
Nenhum arquivo do repositório foi alterado. Este arquivo é só a proposta.

---

## 1. Decisões deduplicadas (D-001…D-025)

Fontes: CP = Chat principal · F1 = Fork 1 · F2 = Fork 2.

| ID | Decisão | Fontes | Obs. |
|---|---|---|---|
| D-001 | Backend próprio Kotlin + Ktor na AWS sa-east-1 (ECS/Fargate, RDS PostgreSQL/PostGIS, ElastiCache). Escolha do Luciano, contra a recomendação inicial | CP, F2 | **Conflito C-1** com D-014 |
| D-002 | Supabase segue no ar para o PWA até a paridade ser comprovada | CP, F2 | F1 trata como Fase 7 (P2) |
| D-003 | @handle público; senha, telefone e e-mail verificados ocultos, só para recuperação | CP, F2 | |
| D-004 | Compartilhamento de viagem depois da V1, com RIPD próprio, bloqueado para menores | CP, F2 | Adiado, não descartado |
| D-005 | Ingestão por HTTPS em lote no Ktor; MQTT só se a medição exigir | CP, F2 | |
| D-006 | Retenção de telemetria bruta: 24 h no backend novo; Supabase mantém 30 dias | CP, F2 | Máximo real 25 h (partições horárias) |
| D-007 | Partições de telemetria por hora (UTC), mantidas pelo backend (`PartitionMaintenance`, a cada 15 min). Sem pg_cron/pg_partman/TimescaleDB (RDS não tem) | CP, F2 | F2 marca TimescaleDB "a verificar" |
| D-008 | Redis/Valkey só como cache; `expires_at` no Postgres é a fonte de verdade | CP, F2 | |
| D-009 | Monorepo local em `C:\dev\malha-viva`, fora do Drive | CP, F1, F2 | C-3 parcialmente resolvido: local oficial = `C:\dev\malha-viva` (Luciano, 2026-12-01) |
| D-010 | Plano da Fase 1 aprovado; instalações aprovadas: JDK 21, Docker Desktop, Android Studio, gh, Terraform, AWS CLI, Gradle 9.9.2 | CP | |
| D-011 | Mediana ponderada ou média aparada no lugar de média ponderada | CP, F2* | *F2 não cita; só CP |
| D-012 | Critério da BRIEF 3.5 no lugar de "96% / zero gaps" | CP, F2 | |
| D-013 | Tempos da viagem v-08d8e02a como asset JSON no APK (`viagens-medidas.json`), não em Room nem no backend | F2 | App ainda não lê o asset |
| D-014 | Hospedagem do piloto: Oracle Always Free (São Paulo) + fallback com servidor no PC via túnel Cloudflare ("junte as duas") | F1 | **Conflito C-1** com D-001 |
| D-015 | Tela escondida "Servidor" (long-press) para trocar endereço sem novo APK (`f2cb97a`, `ad9256b`) | F1 | |
| D-016 | Build de piloto com token de integridade de teste (`-Pmalhaviva.pilot=true`, `173f816`). Play Integrity real fica como stub até a loja | F1 | CP lista como risco |
| D-017 | Polling de 5 s atrás de `trycloudflare.com` (túnel não entrega SSE, `3c86e36`) | F1 | |
| D-018 | Máscaras de data e celular, botão mostrar senha (`85cf062`) | F1 | |
| D-019 | Envio ao vivo a cada 5 s (`fdda0b3`) | F1 | `PARIDADE.md` ainda diz 15 s |
| D-020 | Mapa OSM com silhueta de trem, toggle Lista/Mapa, traçado real da linha (`09782db`) | F1 | |
| D-021 | Trem parado entre estações não é descartado como pedestre; `MAX_AGE` 180 s (`58785b2`) | F1 | |
| D-022 | APK distribuído direto, sem release no GitHub | F1 | |
| D-023 | K=1 para publicar trens | F1 | RIPD: risco residual alto |
| D-024 | Gênero em stand-by (`GENDER_ENABLED=false`) | F1 | |
| D-025 | Limite lateral: 60 m no app, 150 m no servidor | F1 | Listado como pendência no F1; tratado aqui como parâmetro vigente **[INCERTO]** |

### Descartadas (consolidadas)

| ID | Descartado | Motivo |
|---|---|---|
| X-001 | Recomendação inicial de backend | Você escolheu backend próprio |
| X-002 | Compartilhamento antes da V1 | Adiado |
| X-003 | MQTT como padrão | HTTPS em lote |
| X-004 | TimescaleDB, pg_cron, pg_partman | Não existem no RDS |
| X-005 | Redis como fonte de verdade | `expires_at` no Postgres |
| X-006 | Média ponderada; critério 96%/zero gaps | Ver D-011, D-012 |
| X-007 | Pay As You Go agora; VM E2.1.Micro (1 GB) | Tentar VM A1 depois; RAM insuficiente |
| X-008 | Release no GitHub como pre-release | D-022 |
| X-009 | Config do servidor só por Gradle; mapa com linhas retas | Tela no app; traçado real |
| X-010 | Assistente criar conta Oracle / digitar senha ou cartão | Proibido; feito por você |
| X-011 | Trailer de IA nos commits (regra 8 do BRIEF) | **Conflito C-2**: não resolvido |

---

## 2. Conflitos (não resolvidos)

Coluna "Prevalece pela sua regra" aplica só a precedência por recência; **não** é decisão.

| # | Tema | Posição A | Posição B | Prevalece pela regra | Falta para fechar |
|---|---|---|---|---|---|
| C-1 | Hospedagem | CP/F2: AWS sa-east-1 (D-001) | F1: Oracle Free + túnel no PC (D-014) | F2 (AWS) sobre F1? Ordem F1<F2 aponta AWS, mas F1 descreve o piloto em operação | Se Oracle/túnel é só ponte do piloto ou substitui a AWS. Custo AWS cabe nos R$ 100 (contexto.md)? |
| C-2 | Trailer `Co-Authored-By` | BRIEF regra 8: proíbe | Lembrete de atribuição da sessão: manda incluir; commits antigos sem | Sem fork que decida | Qual regra vale |
| C-3 | Local/nome do repo | CP/F1/F2: `C:\dev\malha-viva`, remoto `malha-viva-monorepo` | Remoto real: `dantas-cloud-18/malha-viva` | **RESOLVIDO**: `C:\dev\malha-viva`, remoto `malha-viva`; `C:\Projetos\malha-viva` arquivado | — |
| C-4 | Visibilidade e autorização do repo | F2: ESTADO.md dizia "público (24/11)" | Luciano: repositório privado | **RESOLVIDO**: privado (Luciano, 2026-12-01) | Quem autorizou a criação segue sem registro |
| C-5 | Status do Android | CP: Fase 3 aguarda aprovação; sessão parou por limite semanal | F2: `fase1-android` "failed"; faltam 6 componentes (`TrainMarker` etc.) | F2 | Qual estado real; o que foi entregue |
| C-6 | Migrações | CP/F2: V1–V3 | F1: Flyway V1–V12 | F1 (V1–V12) — F2 só citou três | Conferir `backend/` |
| C-7 | Intervalo de envio | D-019: 5 s | `docs/fase7/PARIDADE.md`: 15 s | F1 (5 s) | Atualizar doc |
| C-8 | TimescaleDB | CP: descartado | F2: "(a verificar)" | — | Confirmar compatibilidade RDS |
| C-9 | Stack do repo vs docs atuais | Extrações: Kotlin/Ktor, AWS, Supabase | `CLAUDE.md`: backend "[CONFIRMAR]", InstantDB "[CONFIRMAR]", iOS pausado | — | Atualizar CLAUDE.md |
| C-10 | iOS | CP: Fase 1 item 5 (iOS no CI macOS), CI `check` iOS falhando | CLAUDE.md: iOS PAUSADO, não alterar | CLAUDE.md é mais atual no repo | Confirmar pausa e ajustar CI |
| C-11 | Motivo de D-001 / D-006 | CP: "escolha sua" | F2: motivo não registrado | — | Registrar motivo se existir |

---

## 3. Itens [INCERTO] para sua confirmação

| # | Item | Fonte |
|---|---|---|
| I-1 | Hospedagem: AWS, Oracle+túnel ou ambos em fases (C-1) — **aguardando decisão** | CP, F1 |
| I-2 | **RESOLVIDO** (2026-12-01): repo oficial `C:\dev\malha-viva`, privado; remoto `dantas-cloud-18/malha-viva` (confirmado por `git remote`); `C:\Projetos\malha-viva` arquivado | CP, F2 |
| I-3 | Trailer `Co-Authored-By`: vale ou não (C-2) — **aguardando decisão** | CP, F2 |
| I-4 | Resultado do CI: `31fef38`, `de337b4`, commits da Fase 4 e PR #1 (check falhando em `84b61c8093`) | CP, F1, F2 |
| I-5 | Fase 1 itens 5, 7, 8, 9, 10: completos? | CP, F2 |
| I-6 | Estado real do Android e da sessão `fase1-android` (C-5) | CP, F2 |
| I-7 | "Nada testado em aparelho nem contra o backend real" (relato das sessões, não verificado); F1 diz APK 0.1.4 em campo (`CAMPO-2026-11-25.md`) | CP, F1 |
| I-8 | TimescaleDB inviável no RDS (C-8) | F2 |
| I-9 | D-025 (60/150 m) é parâmetro vigente? | F1 |
| I-10 | Reextração completa do grafo (553 arquivos) e atualização de `graphify-out/merged-graph.json` | F2 |
| I-11 | Arquivo `docs/prompts/extracao-thread-antiga.md` "não existe" — existe hoje (471 B) | CP, F2 |
| I-12 | Registrar as 3 decisões de arquitetura no BRIEF.md (oferecido, sem resposta) | CP |

Nota I-11: **[FATO]** o arquivo existe em `docs/prompts/extracao-thread-antiga.md` neste repo; a pendência parece obsoleta.

---

## 4. Pendências consolidadas (para sprint, tudo PROPOSTO)

| ID | Tarefa | Resp. | Origem |
|---|---|---|---|
| S-001 | Decidir hospedagem (I-1) e registrar em decisoes.md | Luciano | C-1 |
| S-002 | Criar VM Oracle quando houver capacidade; IP público, portas 80/443, `setup.sh` | Luciano | F1 |
| S-003 | Testar APK 0.1.4 em campo (mapa, silhueta, envio 5 s); confirmar posições no banco | Luciano/<TESTADOR> | F1 |
| S-004 | Gravar paradas em `train_events` (tabela vazia) | Hefesto | F1 |
| S-005 | Atualizar `docs/fase7/PARIDADE.md` (15 s → 5 s) | Hefesto | F1, C-7 |
| S-006 | Backup do `malhaviva-piloto.jks` e da senha | Luciano | F1 |
| S-007 | Fase 7: P2 (PWA/Supabase), P3 (clientes URL antiga), corte e revogação de credenciais | Hefesto | F1 |
| S-008 | RIPD R1/R2: revisão do Encarregado (K=1, risco alto) | Luciano | F1 |
| S-009 | Investigar check `check` do PR #1 e `trivy-config`; conferir CI de `31fef38`/`de337b4` | Hefesto | CP, F1 |
| S-010 | Fase 4: recuperação de conta (4.2) e atualizar `THREAT-MODEL.md` | Hefesto | CP |
| S-011 | Fase 3 Android: lacunas (Play Integrity real, estado persistente, teste com Docker, texto jurídico, teste contra backend real e em aparelho) | Hefesto | CP |
| S-012 | Android: `TrainMarker`, `LineTimeline`, `CheckInButton`, `EmptyState`, `LineHeader`, `RefreshIndicator` + testes visuais | Íris/Hefesto | F2 |
| S-013 | App ler `viagens-medidas.json`; conferir contagem da viagem v-08d8e02a e as 2 rodadas com erro no Supabase | Hefesto | F2 |
| S-014 | Validar telefone colado sem `+` (DDI errado) e menores bloqueados também no servidor | Hefesto | F1 |
| S-015 | Endurecer piloto: cadastro aberto/OTP só em log, senha em texto plano no `gradle.properties` | Hefesto | F1 |

Ordem sugerida de prioridade (INFERÊNCIA, confiança M): S-001, S-009, S-003, S-006, S-011.

---

## 5. Riscos consolidados

| Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|
| Telemetria sem proteção real (Play Integrity stub, build de piloto com token de teste) | Alta | Alto | S-011; limitar distribuição do APK |
| Cadastro aberto + OTP só em log + menores bloqueados só no app | Alta | Alto (LGPD) | S-014, S-015 |
| PC precisa ficar ligado; túnel muda de URL; Oracle pode recuperar VM ociosa | Alta | Médio | S-001, S-002 |
| Supabase e backend novo em paralelo: dados divergentes | Média | Médio | S-007 |
| CI não conferido em vários commits | Média | Médio | S-009 |
| K=1 com risco residual alto no RIPD | Média | Alto (LGPD) | S-008 |
| Retenção 24 h depende de a manutenção de partições rodar | Baixa | Médio | Alarme na rotina de 15 min |
| Posições do PWA ficam 30 dias no Supabase; registro de teste não pode ir a canal público | Média | Médio (LGPD) | Anonimizar (regra 6 do contexto) |
| Prazo 2 meses e orçamento R$ 100 vs AWS (ECS+RDS+ElastiCache) **[INFERÊNCIA]** | Média | Alto | Resolver C-1 antes de provisionar |

---

## 6. Lacunas

| Dado | Impacto | Como obter | Resp. |
|---|---|---|---|
| Lista de estações Realengo ↔ Santa Cruz (`docs/trecho.md` vazio) | Bloqueia análise de campo | <TESTADOR> envia ordem das estações | Luciano |
| Custo mensal real da AWS | Define C-1 | Estimativa Terraform/calculadora | Hefesto |
| Resultado dos testes de campo (n de viagens, 1 testador, 1 trecho) | Conclusões só locais | Registros em `docs/testes/` (hoje só `.gitkeep`) | Heimdall |

---

## 7. Diff proposto (NÃO aplicado)

### docs/decisoes.md

```diff
 | ID | Data | Decisão | Motivo |
 |---|---|---|---|
+| D-001 | [DATA AUSENTE] | Backend próprio Kotlin + Ktor, AWS sa-east-1 (ECS/Fargate, RDS PostgreSQL/PostGIS, ElastiCache) | Escolha do Luciano. Pendente: C-1 (Oracle/túnel) |
+| D-002 | [DATA AUSENTE] | Supabase segue no ar para o PWA até paridade comprovada | Validar antes de trocar |
+| D-003 | [DATA AUSENTE] | @handle público; senha/telefone/e-mail ocultos, só recuperação | Privacidade |
+| D-004 | [DATA AUSENTE] | Compartilhamento de viagem após a V1, com RIPD próprio, bloqueado para menores | LGPD |
+| D-005 | [DATA AUSENTE] | Ingestão HTTPS em lote no Ktor; MQTT só se a medição exigir | Simplicidade |
+| D-006 | [DATA AUSENTE] | Retenção de telemetria bruta 24 h no backend novo (Supabase 30 d) | Escolha do Luciano; máx. real 25 h |
+| D-007 | [DATA AUSENTE] | Partições por hora (UTC) mantidas pelo backend; sem pg_cron/pg_partman/TimescaleDB | RDS não oferece |
+| D-008 | [DATA AUSENTE] | Redis/Valkey só cache; `expires_at` no Postgres é a verdade | Consistência |
+| D-009 | 2026-12-01 | Monorepo oficial em `C:\dev\malha-viva`, fora do Drive | Evitar sincronização; confirmado pelo Luciano |
+| D-010 | [DATA AUSENTE] | Plano da Fase 1 e instalações aprovados (JDK 21, Docker, Android Studio, gh, Terraform, AWS CLI, Gradle 9.9.2) | — |
+| D-011 | [DATA AUSENTE] | Mediana ponderada ou média aparada, no lugar da média ponderada | Robustez a outliers |
+| D-012 | [DATA AUSENTE] | Critério da BRIEF 3.5 no lugar de "96% / zero gaps" | — |
+| D-013 | [DATA AUSENTE] | Tempos da viagem v-08d8e02a como asset JSON no APK | Simples, sem backend |
+| D-014 | [DATA AUSENTE] | Piloto: Oracle Always Free (SP) + fallback PC via túnel Cloudflare. [CONFLITO C-1] | Custo zero |
+| D-015 | [DATA AUSENTE] | Tela escondida "Servidor" para trocar endereço | Evitar novo APK |
+| D-016 | [DATA AUSENTE] | Build de piloto com integridade de teste; Play Integrity real só na loja | Piloto sem Play |
+| D-017 | [DATA AUSENTE] | Polling 5 s atrás de trycloudflare (sem SSE) | Túnel não entrega SSE |
+| D-018 | [DATA AUSENTE] | Máscaras de data/celular e mostrar senha | Pedido do Luciano |
+| D-019 | [DATA AUSENTE] | Envio ao vivo a cada 5 s | Pedido do Luciano |
+| D-020 | [DATA AUSENTE] | Mapa OSM, silhueta de trem, toggle Lista/Mapa, traçado real | Pedido do Luciano |
+| D-021 | [DATA AUSENTE] | Trem parado não é descartado; MAX_AGE 180 s | Trem sumia em campo |
+| D-022 | [DATA AUSENTE] | APK direto, sem release no GitHub | Escolha do Luciano |
+| D-023 | [DATA AUSENTE] | K=1 para publicar trens | Decisão de produto |
+| D-024 | [DATA AUSENTE] | Gênero em stand-by (`GENDER_ENABLED=false`) | Escolha do Luciano |
+| D-025 | [DATA AUSENTE] | Limite lateral 60 m (app) / 150 m (servidor) [INCERTO] | — |
```

Datas: o arquivo de extrações não traz datas das decisões. Preencher com sua indicação, ou manter [DATA AUSENTE].

### docs/sprint.md

```diff
 | ID | Tarefa | Responsável | Status (PROPOSTO/APROVADO/FEITO) |
 |---|---|---|---|
+| S-001 | Decidir hospedagem (AWS vs Oracle/túnel) e registrar | Luciano | PROPOSTO |
+| S-002 | Criar VM Oracle; IP público, portas 80/443, setup.sh | Luciano | PROPOSTO |
+| S-003 | Testar APK 0.1.4 em campo; confirmar posições no banco | Luciano/<TESTADOR> | PROPOSTO |
+| S-004 | Gravar paradas em train_events | Hefesto | PROPOSTO |
+| S-005 | Atualizar PARIDADE.md (15 s → 5 s) | Hefesto | PROPOSTO |
+| S-006 | Backup do .jks e da senha | Luciano | PROPOSTO |
+| S-007 | Fase 7: P2, P3, corte e revogação de credenciais | Hefesto | PROPOSTO |
+| S-008 | RIPD R1/R2: revisão do Encarregado | Luciano | PROPOSTO |
+| S-009 | Investigar CI: PR #1 (check, trivy-config), 31fef38, de337b4 | Hefesto | PROPOSTO |
+| S-010 | Fase 4: recuperação de conta (4.2) + THREAT-MODEL.md | Hefesto | PROPOSTO |
+| S-011 | Fase 3 Android: Play Integrity real, estado persistente, teste Docker, texto jurídico, teste em aparelho/backend real | Hefesto | PROPOSTO |
+| S-012 | Componentes Android faltantes + testes visuais | Íris/Hefesto | PROPOSTO |
+| S-013 | App ler viagens-medidas.json; conferir viagem v-08d8e02a | Hefesto | PROPOSTO |
+| S-014 | Telefone sem `+`; bloquear menores também no servidor | Hefesto | PROPOSTO |
+| S-015 | Endurecer piloto (cadastro aberto, OTP em log, senha em gradle.properties) | Hefesto | PROPOSTO |
```

---

## 8. Pressupostos

- **[PRESSUPOSTO]** Ordem de recência: Chat principal < Fork 1 < Fork 2.
- **[FATO]** Repositório oficial: `C:\dev\malha-viva` (Luciano). `C:\Projetos\malha-viva` é tratado como cópia/área de trabalho **[PRESSUPOSTO]**; diffs devem ser aplicados no oficial.
- **[FATO]** Todas as afirmações vêm das extrações; não verifiquei commits, CI, backend ou APKs.
- Conclusões de campo: n = 1 testador, 1 trecho → locais.

Próximo passo: você responde I-1, I-3 e a visibilidade do repo (I-2) e diz se aplico os dois diffs (decisoes.md e sprint.md).

### CONTRIBUIÇÃO
- Agente: ATENA · Data: 2026-12-01 · Thread: Atena — consolidação
- Escopo: analisado: `docs/dossies/extracoes.md`, `docs/prompts/atena-consolidacao.md`, docs de estado/decisões/sprint/trecho. Fora: código, CI, GitHub, APKs
- Finalidade: consolidar extrações, listar conflitos e [INCERTO], propor diff
- Conclusões:
  1. Há 25 decisões vigentes e 11 conflitos; o mais grave é hospedagem (AWS × Oracle/túnel) — FATO (nas extrações) — Confiança A
  2. CLAUDE.md está defasado em relação às decisões de stack — INFERÊNCIA — Confiança M
- Evidências: 3 extrações (1 chat + 2 forks), 0 registros de campo
- Limitações: nada verificado no repositório ou no GitHub
- Divergências: C-1 a C-11
- Dependências: respostas do Luciano a I-1 a I-3
- Riscos: Play Integrity stub, cadastro aberto, LGPD (K=1, menores)
- Questões em aberto: I-1 a I-12
- Recomendações: decidir hospedagem · Luciano · P · decisão registrada em decisoes.md
- Destino: MÍMIR, HEFESTO
