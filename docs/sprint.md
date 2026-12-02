# Sprint

| ID | Tarefa | Responsável | Status (PROPOSTO/APROVADO/FEITO) |
|---|---|---|---|
| S-001 | Decidir hospedagem (AWS vs Oracle/túnel) e registrar | Luciano | FEITO (evidência: D-026 registrada em docs/decisoes.md, commit ca3274b) |
| S-002 | Criar VM Oracle ARM; IP público, portas 80/443, setup.sh (pendente; não bloqueia o teste local de 2026-12-01) | Luciano | PROPOSTO |
| S-003 | Testar APK 0.1.4 em campo; confirmar posições no banco | Luciano/Vinicius | PROPOSTO |
| S-004 | Gravar paradas em train_events | Hefesto | PROPOSTO |
| S-005 | Atualizar PARIDADE.md (15 s → 5 s) | Hefesto | PROPOSTO |
| S-006 | Backup do .jks e da senha | Luciano | PROPOSTO |
| S-007 | Fase 7: P2, P3, corte e revogação de credenciais | Hefesto | PROPOSTO |
| S-008 | RIPD R1/R2: revisão do Encarregado | Luciano | PROPOSTO |
| S-009 | Investigar CI: PR #1 (check, trivy-config), 31fef38, de337b4 | Hefesto | PROPOSTO |
| S-010 | Fase 4: recuperação de conta (4.2) + THREAT-MODEL.md | Hefesto | PROPOSTO |
| S-011 | Fase 3 Android: Play Integrity real, estado persistente, teste Docker, texto jurídico, teste em aparelho/backend real | Hefesto | PROPOSTO |
| S-012 | Componentes Android faltantes + testes visuais | Íris/Hefesto | PROPOSTO |
| S-013 | App ler viagens-medidas.json; conferir viagem v-08d8e02a | Hefesto | PROPOSTO |
| S-014 | Telefone sem `+`; bloquear menores também no servidor | Hefesto | PROPOSTO |
| S-015 | Endurecer piloto (cadastro aberto, OTP em log, senha em gradle.properties) | Hefesto | PROPOSTO |
| S-016 | Meta: Primeiro teste do servidor hoje (local + 2º computador) | Hefesto | APROVADO (Luciano, 2026-12-01). Campo de 01/12 abortado às 17:03; parecer HUGIN: o celular chegou ao servidor (24 `train_events`), mas o backend `0bec954` não grava `telemetry_points`; critérios C1/C3 v2 aprovados |
| S-017 | Observabilidade parte 1 (.1 log de POST /v1/telemetry; .2 auditoria `session_audit` V14; .3 diagnóstico no app 0.1.9; .4 docs). Branch `feat/s-017-observabilidade` (da1558d), sem PR | Hefesto | APROVADA (2026-12-01 17:44); implementada, falta relatório de ktlint/detekt/testes e parecer da TÊMIS |
| S-018 | `TrackingTest` (4 falhas), fora da S-017; o PR da S-017 só entra com o check android verde (D-031) | Hefesto | PROPOSTO |
| S-019 | Segurança (3 a 4 dias; depende da S-017 e do domínio): flavors dev/release, menu Servidor e Gist só no dev, host exato `api.malhaviva.com.br`, rotação do refresh com detecção de reuso, refresh vinculado ao `device_id`, IP só em FAIL/REUSE truncado por 30 dias (D-030) | Hefesto | PLANEJADA (handoff pendente) |
| S-020 | [Bloco 3 explícito: a gravação de posição bruta é decisão futura do Luciano] Telemetria "C reduzida" (2 a 4 dias): V15 (índices + consentimento), ingestão com opt-in e modo "estou no trem", filtro de 300 m da via, expurgo com TTL de 7 dias, exclusão por titular, RIPD/runbook/coletar.ps1; persistir `telemetry_points`; `segment_stats` só com k ≥ 5 | Hefesto | PLANEJADA (handoff pendente) |
| S-023 | Infra: domínio `malhaviva.com.br` + Cloudflare + túnel nomeado `api.malhaviva.com.br` + 2FA (GitHub, Registro.br, Cloudflare) + alertas de DNS, até 08/12 | Luciano | PROPOSTO |
| S-024 | D-029: confirmar 2FA na conta dona do Gist e escopo do token só `gist`, antes do reteste | Luciano | PROPOSTO |
| S-021 | Backup diário do Postgres (obrigatório, ver D-026; antiga S-017 local) | Hefesto | PROPOSTO |
| S-022 | Deploy 100% em Docker, para migração futura à AWS (ver D-026; antiga S-018 local) | Hefesto | PROPOSTO |
| S-025 | Servidor pronto para teste técnico 02/12 manhã (ver docs/dossies/2026-12-02-handoff-teste-servidor.md) | Hefesto | APROVADO (Luciano, 2026-12-01 22:02 BRT) |
| S-026 | Deploy do backend da1558d nos oracle-*: backup completo do oracle-db local fora do repo, subir só o backend, túnel intocado, health pela URL pública, rollback se falhar | Hefesto | APROVADO (Luciano, resposta "Sim" às 22:26 BRT) |
| S-027 | Expurgo provisório do campo de 02/12: a posição não é persistida (só memória); excluir train_events e sessões da janela do teste por exclusão manual, com log. Retenção de 7 dias só se a gravação (Bloco 3) for implementada | Hefesto | APROVADO (Luciano, resposta "Sim" às 22:28 BRT, cmsg_01Xq4q2sVdNcLy6xvVzArHro8CWkrxWBkrjAfdvhJmqmjH; mitigação proposta pela ATENA) |
| S-028 | UI E1: tokens novos em `contracts/brand-tokens.json`, geração Compose, `ColorScheme` completo e teste de papéis (nenhum papel no padrão do Material 3); também aprovação do diff pela ATENA; regra "selecionado nunca só por cor" (depende do Portão 0: S-018 (TrackingTest) verde; entrega em build separado, o APK de campo 0.1.8 fica congelado (decisão da ATENA)) [Bloco 3 liberado, D-039] | Hefesto | PROPOSTO |
| S-029 | UI E2: `StatusPill`/`StatusBadge` com texto `text` e glifo na cor, `TrainMarker` 32 dp e `SharingRing` 100%; medir fps no ASUS A001D antes e depois (depende do Portão 0: S-018 (TrackingTest) verde; entrega em build separado, o APK de campo 0.1.8 fica congelado (decisão da ATENA)) | Hefesto | PROPOSTO |
| S-030 | UI E4: barra de abas com ícones, rótulo sempre visível e ponto "ao vivo" só com o compartilhamento ativo de fato (depende do Portão 0: S-018 (TrackingTest) verde; entrega em build separado, o APK de campo 0.1.8 fica congelado (decisão da ATENA)) | Hefesto | PROPOSTO |
| S-031 | UI E7: linha do tempo com altura que cresce com a fonte e teto de `fontScale` 1,3 só nos componentes de linha (depende do Portão 0: S-018 (TrackingTest) verde; entrega em build separado, o APK de campo 0.1.8 fica congelado (decisão da ATENA)) | Hefesto | PROPOSTO |
| S-032 | UI E3: `StatusStrip` e erro do mapa (fundo `surface`, tempo limite de 8 s, "Ver lista" e "Tentar agora" com limite de 1 por 3 s); validar o limite no 4G real (depende do Portão 0: S-018 (TrackingTest) verde; entrega em build separado, o APK de campo 0.1.8 fica congelado (decisão da ATENA)) | Hefesto | PROPOSTO |
| S-033 | UI E5: `ThumbBar` (sentido, seguir/visão geral e Lista/Mapa na faixa inferior) e cabeçalho compacto; maior mudança de fluxo, mexe na tela principal; sentido, seguir e Lista/Mapa continuam acessíveis com fonte 130% (Bloco 3 liberado (D-039); depende do Portão 0 e do aceite mapa ≥ 45% em 360×640; build separado, APK 0.1.8 congelado) | Hefesto | PROPOSTO |
| S-034 | Passo de retenção de train_events no RetentionJob (hoje não existe). Prazo DECIDIDO pelo Luciano: 30 dias (D-044). No campo de 02/12 o purge manual apaga train_events da janela após o teste. Configurável por variável de ambiente, com teste que apaga fora do prazo e mantém dentro | Hefesto | APROVADO (Luciano, "agora", 2026-12-02 02:35 UTC, cmsg_01Xq4q2sVdNcLy6xvVzArHroNZ78k4nwBYfjse2999TRcH) |
| S-035 | Corrigir o LgpdRoutesTest, que falha entre 21h e 23h59 BRT por diferença UTC × BRT | Hefesto | APROVADO (Luciano, "agora", 2026-12-02 02:35 UTC, cmsg_01Xq4q2sVdNcLy6xvVzArHroNZ78k4nwBYfjse2999TRcH) |
| S-036 | Campo de 02/12: confrontar a lacuna de 40,1 s (08:14:52 a 08:15:32 BRT) e as demais com `train_events` (chegada e pausa em estação) e, se coincidirem, ajustar o C3-T para classificá-las como "parado por estação" (corte de 300 m do `TripPipeline`: nada sai até o trem andar 300 m) | Heimdall (dados do Hefesto) | APROVADO (Luciano, "Estão todas aprovadas", 2026-12-02 12:06 UTC, cmsg_01Xq4q2sVdNcLy6xvVzArHro8dVDeABzT3vK9LQbdGZXUW) |
| S-037 | Diagnóstico do app: contagem de envios aceitos e de falhas e hora do último aceito, para separar "não enviou" de "não havia o que enviar"; build separado, não vai ao campo de 02/12 (APK 0.1.8 congelado, D-037) [escopo fundido no E8 (D-049); executa junto com o E8, após Portão 0 (S-018)] | Hefesto | APROVADO (Luciano, "Estão todas aprovadas", 2026-12-02 12:06 UTC, cmsg_01Xq4q2sVdNcLy6xvVzArHro8dVDeABzT3vK9LQbdGZXUW) |
| S-038 | Travar o processo do campo: nenhum início sem o LIBERADO do Heimdall; "INICIEI hh:mm" registrado; conta nova do Vinicius (G3) antes de sair. O `TrackingTest` (4 falhas) segue na S-018 | Heimdall | APROVADO (Luciano, "Estão todas aprovadas", 2026-12-02 12:06 UTC, cmsg_01Xq4q2sVdNcLy6xvVzArHro8dVDeABzT3vK9LQbdGZXUW) |
| S-039 | App: respeitar o `Retry-After` do 429 e reenviar o acúmulo de lotes em ritmo controlado, com jitter (campo de 02/12: 10 envios em ~1 s e 3 respostas 429 depois do reinício do túnel); `HttpBatchUploader.upload` passa a devolver resultado tipado (aceito, limite de taxa com espera, não autorizado, erro transitório) em vez de `true`/`false`; confirmar se o lote que falha é reenfileirado. Build separado, não vai ao campo com o APK 0.1.8 congelado (D-037) | Hefesto | APROVADO (Luciano, resposta "Aprovadas", 2026-12-02 12:11 UTC; mensagem do Luciano cmsg_01Xq4q2sVdNcLy6xvVzArHroBkud3c3ZqCsTfhXn2vhxAh (2026-12-02 12:11 UTC), texto literal: "1. No mesmo horário 08:33 2. Aprovadas 3. 60s 4. Não"; a numeração não coincide com as perguntas e o mapeamento foi feito pela coordenação) |
| S-040 | Backend: acrescentar ao log de acesso da telemetria as contagens por lote (`accepted`, `rejected`, número de amostras), sem coordenadas, token nem IP, para identificar reenvios e duplicados | Hefesto | APROVADO (Luciano, resposta "Aprovadas", 2026-12-02 12:11 UTC; mensagem do Luciano cmsg_01Xq4q2sVdNcLy6xvVzArHroBkud3c3ZqCsTfhXn2vhxAh (2026-12-02 12:11 UTC), texto literal: "1. No mesmo horário 08:33 2. Aprovadas 3. 60s 4. Não"; a numeração não coincide com as perguntas e o mapeamento foi feito pela coordenação) |
| S-041 | Backend: não emitir `STATION_DEPARTURE` no terminal em `passEvents`, com teste (correção (b) do Hefesto, achada no campo de 02/12: `ARRIVAL` e `DEPARTURE` no mesmo instante em `santa-cruz`) | Hefesto | APROVADO (Luciano, mensagem do Luciano cmsg_01Xq4q2sVdNcLy6xvVzArHroXhNcNncWrTtdChtiXtDLnt (2026-12-02 12:20 UTC), texto literal: "Corrija tudo e acerte a situação do graphify para todo o app, código e informações. Precisamos finalizar e seguir com Íris depois."; o mapeamento (vale como aprovação dos itens propostos pela análise do campo) foi feito pela coordenação) |

## Ordem de execução (D-051)
1. **S-018 (Portão 0):** `TrackingTest` verde primeiro; sem isso nenhum PR faz merge (D-035).
2. Depois, nesta ordem: **S-041**, **S-039**, **S-040**, **S-034**, **S-035**, **S-036**, **S-038**.
3. **S-037** (APROVADA, escopo fundido no E8, D-049) executa junto com o E8, depois do Portão 0.
4. **S-028 a S-033 (UI)** seguem PROPOSTO e ficam para a etapa da ÍRIS; só o Luciano as aprova.
5. Rotação do log do `oracle` e qualquer mudança em `oracle-*` seguem exigindo ordem do Luciano.

## Bloqueios externos
- Reteste Santa Cruz → Central: depois de S-017, S-019, S-020 e do domínio (previsto após 10/12). Plano reserva: build dev com URL fixa do túnel.
- RIPD v0.2 e termo de consentimento (MÍMIR): sem commit e sem aprovação do Encarregado.
- docs/trecho.md (lista de estações Realengo ↔ Santa Cruz) depende do Vinicius.
- docs/testes/ receberá o primeiro registro hoje (2026-12-01), depois do teste do Hefesto (S-016).
