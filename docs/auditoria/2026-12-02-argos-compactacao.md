# ARGOS: plano de compactação e limpeza de contexto (2026-12-02)

Papel: ARGOS (auditor de tokens, auxiliar, fora do fluxo de entrega). Só leitura: não alterei código, prompts, containers nem commits. Este arquivo é novo e **não foi commitado**. Quem integra é a ATENA; quem aprova é o Luciano.

**Escopo em uma frase:** plano de compactação, encerramento ou reinício das threads dos papéis, com resumos de estado e até 5 achados de desperdício de tokens; é só proposta, sem mudança de código, prompt, decisão ou LGPD.

Método e rótulos: **[MEDIDO]** número lido no app (`get_usage`) ou no `wc` dos arquivos; **[ESTIMATIVA]** conta mostrada (bytes ÷ 4 ≈ tokens, ≈4 caracteres por token em PT; superestima um pouco por causa dos acentos); **[HIPÓTESE]** sem medição.

Limite real: não consigo executar `/compact` nem encerrar sessões dos outros papéis. Só o Luciano (ou cada sessão, por um comando seu) pode. Abaixo está o plano.

## 0. O que foi medido

Plano Pro: uso semanal 23% e janela de 5 h 24% [MEDIDO, 02/12 ~02:15Z]. Todas as sessões do projeto estão ociosas (`isRunning` falso).

| Sessão (título; papel é HIPÓTESE pelo título) | Contexto | Observação |
|---|---|---|
| "Subir backend local para teste S-016" (HEFESTO) | **772.007 tokens, 77%** [MEDIDO]; mensagens 677.197 | auto-compactação só em 97%; tem Remote Control ativo |
| "Revisar segurança do Gist e session_audit" (TÊMIS) | 332.343, 33% [MEDIDO] | Remote Control ativo |
| "Local session (from a project)" (papel não identificado) | 367.509, 37% [MEDIDO] | |
| "Testar APK 0.1.8 em campo às 17h" (HEIMDALL) | não legível (sem processo ativo) | |
| "Analisar UI e visual do app" (ÍRIS) | não legível | |
| "Analisar teste de campo 0.1.8 abortado" (HUGIN) | não legível; última atividade 21:00Z | |
| MÍMIR ("Atualizar RIPD e termo de consentimento") e ATENA | não aparecem na lista de sessões locais | provavelmente threads do projeto; sem medição |

Base fixa por sessão, sem nenhuma conversa: cerca de 91 mil tokens (HEFESTO: ferramentas do sistema 32.140 + MCP 27.882 + prompt 18.317 + skills 8.486 + memória 4.509 [MEDIDO]).

## 1. Achados (máximo 5, por economia)

| Achado | Evidência | Tokens desperdiçados | Economia estimada | Ação | Risco |
|---|---|---|---|---|---|
| 1. Sessão do HEFESTO carrega histórico inteiro a cada turno | 772.007 tokens, 677.197 só de mensagens; faltam ~198 mil para a auto-compactação em 97% | ~670 mil de contexto por turno [ESTIMATIVA: 772.007 − (91.334 base + ~10.000 de resumo)] | ~87% do contexto por turno | Compactar à mão (`/compact` com o resumo da seção 3) num ponto calmo, depois de entregar as pendências do item "HEFESTO" e **antes** do LIBERADO. Alternativa: não compactar e aceitar que a auto-compactação pode disparar no meio do campo, sem controle do que fica | Perder estado fino (nomes de scripts, flags). Mitigado pelo resumo e por `docs/testes/2026-12-02-roteiro-campo-vini.md`. Compactar no meio de uma operação nos `oracle-*` é o pior caso |
| 2. Conectores sem relação com o projeto em todas as sessões | MCP tools 25.060 + instruções MCP 9.292 = 34.352 nesta sessão; TÊMIS 23.613 + 9.292; HEFESTO 27.882 [MEDIDO]. Os conectores (mensagens/SMS, Wix, Figma, Canva, HeyGen, Higgsfield, planilhas, Supermetrics etc.) não são do Malha Viva | ~25 a 34 mil por sessão, em cada turno; 6 a 7 sessões ≈ 150 a 230 mil carregados por rodada [ESTIMATIVA] | ~20 a 29 mil por sessão se ficarem só codegraph e context7 (~5 mil) [ESTIMATIVA] | Desligar conectores não usados **por sessão** (nas sessões que reiniciarem). Decisão do Luciano | Baixo: só reativar se um papel precisar. Não mexe em prompt de papel |
| 3. Cadeia de handoff do design repete o mesmo conteúdo | ÍRIS análise 28.831 B + ÍRIS pacote 20.036 B + MÍMIR plano 12.655 B = 61.522 B ≈ 15,4 mil tokens [MEDIDO/ESTIMATIVA]. Os três têm bloco "DECISÕES PENDENTES"; o conflito 24 h × 7 dias é narrado em 4 lugares (ÍRIS §2, MÍMIR §5, D-038, termo) mesmo resolvido | ~12 mil por leitura integral dos três [ESTIMATIVA: 15,4 mil − ~3 mil de uma página-resumo] | ~12 mil por papel que leia a trilha (ATENA, HEFESTO, TÊMIS) | A ATENA mantém **uma** página "E1 a E11: estado" em `docs/design/` e marca as três como "fonte, não reler". Papéis só abrem a análise da ÍRIS se a etapa deles citar a seção | Perder nuance de wireframe. Mitigado: os arquivos continuam, só saem do caminho de leitura |
| 4. Documentos vivos misturam roteiro estático e histórico de status | Roteiro de campo 27.486 B (≈6,9 mil tokens); desse total, ~7.500 B (≈1,9 mil) são "estado dos portões", "decidido" e "pendências" que mudam a cada hora. `2026-12-01-servidor-local.md` 27.133 B, dos quais 21.847 B (80%) vêm depois da linha 53 (teste abortado de 01/12) e 15.002 B depois da "CORREÇÃO", boa parte superada pelo parecer do HUGIN; `relatorio-hugin` (5.665 B) está marcado "SUBSTITUÍDO" | ~13,6 mil por leitura dos dois; ~8 a 10 mil são histórico superado [ESTIMATIVA] | ~8 mil por leitura | Separar o status do roteiro (arquivo `docs/testes/ESTADO-CAMPO-02-12.md` curto, só o que vale hoje) e pôr no topo de `servidor-local` e `relatorio-hugin` "HISTÓRICO, ler só o parecer do HUGIN". Não apagar nada | Divergência entre cópias se o status for editado nos dois. Regra: status só no arquivo novo, roteiro só aponta |
| 5. Fontes de origem e rascunhos duplicados no caminho de leitura | `docs/ESTADO.md` 10.048 B: a parte de 26/11 (~5,7 mil B, "não reverificada") convive com a de 01/12; `docs/dossies/extracoes.md` 14.555 B + `atena-consolidacao.md` 17.616 B já viraram `decisoes.md` e `sprint.md`; `docs/prompts/hefesto-sessao-1.md` e `hefesto-sessao1.md` quase iguais (1.379 e 1.107 B); sprint repete 5 vezes a mesma frase do Portão 0 (S-028 a S-032) | ~1,4 mil (ESTADO velho) + ~8 mil (dossiês, só se lidos) + ~0,3 mil (prompts) + ~0,2 mil (frase) [ESTIMATIVA] | ~2 mil por leitura certa; até ~10 mil se um papel leria os dossiês | Criar `docs/INDEX.md` (1 tela) dizendo o que cada papel lê e o que é histórico; o Portão 0 vira uma linha única no topo do sprint. Duplicata de prompt: HEFESTO/ATENA escolhem uma (não mexo em prompt) | Baixo. Não toca decisão nem LGPD |

Sobreposição de papéis (parte do achado 3, sem número próprio): HEIMDALL × HUGIN gerou um relatório de 17:55 depois **substituído** pelo parecer; a trilha ÍRIS → MÍMIR → ATENA passa por três mãos para uma decisão que a ATENA já tem delegada (D-037). MÍMIR, de RIPD/termo, também planejou a implementação de UI. Sugestão: MÍMIR volta a LGPD/produto; sequenciamento de etapas fica com a ATENA.

## 2. Plano por papel

Regra do pedido: nenhuma sessão ativa é encerrada ou limpa antes de entregar o que está em andamento. Campo com o Vinicius amanhã cedo.

| Papel | Compactar, encerrar ou reiniciar | Quando | Risco de perder estado |
|---|---|---|---|
| ATENA | **Compactar** (ou reiniciar com o resumo da seção 3.1) | Depois de integrar o pacote ÍRIS/MÍMIR e as decisões de 02/12; fora da janela do campo | Médio: é quem guarda a linha de decisão. D-026 a D-041 já estão em `docs/decisoes.md`, então a perda real é só o contexto das conversas |
| HEFESTO | **Compactar uma vez**, à mão, num ponto calmo; **não encerrar** até o expurgo (S-027) e o relatório do campo | Depois de refazer a linha de base e confirmar `-NoDump`; antes do LIBERADO. Se estiver no meio de operação nos `oracle-*`, esperar | Médio-alto: detalhes operacionais (scripts, confirmações). O resumo 3.2 cobre. Com 77%, o risco de não compactar é a auto-compactação sem controle durante o campo |
| HEIMDALL | **Manter**; não compactar antes do LIBERADO; **encerrar** depois do relatório final do campo | Fim de 02/12 | Alto se compactar agora: guarda o estado dos portões G1 a G10 e as regras de T0. Contexto não legível, sem medição |
| TÊMIS | **Manter** até revisar o termo e o texto da E9; depois **compactar** | Depois do parecer sobre roteiro/termo/E9 | Médio. 33% de contexto, sem urgência |
| MÍMIR | **Encerrar depois de entregar** (RIPD v0.2, termo, plano E1 a E11 já entregues) e reabrir limpa quando o RIPD/termo precisar de revisão | Depois que a ATENA integrar o plano | Baixo: tudo está em `docs/lgpd/` e `docs/design/` (arquivos ainda sem commit, ver pendências) |
| ÍRIS | **Encerrar** depois de a ATENA aceitar o pacote; reiniciar quando uma etapa E1 a E11 pedir ajuste de spec | Depois do aceite | Baixo: pacote em arquivo. Etapas E5/E9 ainda aguardam decisão |
| HUGIN | **Encerrar**: parecer entregue, papel de 1 registro | Já (sem tarefa aberta no que li) | Baixo: `docs/testes/2026-12-01-parecer-hugin-teste-abortado.md` |
| ARGOS | Descartável: esta sessão termina com este arquivo | — | — |

Sessões antigas fora do projeto (cwd `G:\...\Cofre`, de 17 a 26/11) estão ociosas e **não consomem tokens**; arquivar é só organização, não economia.

## 3. Resumos de estado (colar na sessão compactada ou reiniciada)

### 3.0 Fatos comuns a todos os papéis
- Repo `C:\dev\malha-viva`. Branches: `feat/mapa-3d-motion` (documentação, decisões, roteiro; HEAD `cc35b59` no início desta auditoria), `feat/s-017-observabilidade` (HEAD `d1b0242`: S-017 em `da1558d`, infra S-025, registros S-026/S-027, Gist repontado), `feat/s-025-backup` (HEAD `8058227`: backup diário sem telemetria bruta e sem `train_events`, D-040). Nada vai para `main`; sem merge, squash, rebase ou force-push em branch que contenha a tag `v0.1.8` (`0bec954`).
- APK de campo **0.1.8 congelado** (D-037). Teste de campo de 02/12 com o celular do Vinicius, trajeto Realengo → Santa Cruz, K = 1, revogando a D-033 só para esse teste (D-036).
- Retenção do beta: telemetria bruta 7 dias (D-028, D-038); `session_audit` 30 dias, sem IP e sem token (D-030, D-031); backup exclui telemetria e `train_events` (D-034, D-040). Restrição: não mexer nos containers `oracle-*` sem aprovação; nada de segredo em arquivo.
- Fonte de verdade: `docs/decisoes.md` (D-001 a D-041), `docs/sprint.md`, `docs/testes/2026-12-02-roteiro-campo-vini.md`, `docs/testes/CRITERIOS-ACEITE-v2.md`.

### 3.1 ATENA
- Decidido por delegação: D-029 a D-031, D-034, D-035, D-037, D-040. Confirmado pelo Luciano: D-032, D-036, D-038, D-039 (Bloco 3 liberado para E1 e E5, sem aprovar implementação), D-041.
- Aberto: (a) S-018 (`TrackingTest`, 4 falhas) é o Portão 0 de S-028 a S-033, todas PROPOSTO; (b) E5 (S-033) e o aceite "mapa ≥ 45%" aguardam o Luciano; (c) S-019, S-020, S-023, S-024 pendentes; (d) integrar o pacote ÍRIS/MÍMIR; (e) decidir se MÍMIR deixa de planejar UI.
- Inconsistência para resolver: o termo (arquivo `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md`, sem commit) está em **beta-interno-0.2**, com controlador e contato já preenchidos e a linha da `policy_version`; o roteiro de campo cita `beta-interno-0.1` em 6 pontos e a D-041 diz que os dados eram fictícios. Confirmar com a TÊMIS e o Luciano se os dados são reais e alinhar a versão.

### 3.2 HEFESTO
- Pronto: S-025 (G4 `da1558d` + V14 nos `oracle-*`, G5 log de telemetria); S-026/S-027 (deploy, expurgo provisório, `campo-consultas.ps1`, `oracle-tunnel-gist.ps1`); backup S-021 em `feat/s-025-backup`.
- Pendente antes do LIBERADO: refazer a linha de base G7 (`scripts/pilot/campo-consultas.ps1 -Modo baseline`) imediatamente antes; confirmar que o expurgo roda com `-NoDump` (dump prévio proibido).
- Durante/depois do campo: reiniciar **uma vez** só o `oracle-tunnel-1` (script com confirmação), só depois do teste iniciado e do aviso do HEIMDALL; executar consultas e log (sem coordenadas, sem IP); expurgo logo após o teste (S-027). Ordem: o Vinicius apaga a conta pelo app, depois `purge-window`.
- Proposto, sem aprovação: S-018 e S-028 a S-033. Não tocar no APK 0.1.8.

### 3.3 HEIMDALL
- Papel: testa e relata; não corrige nem gera APK. Só diz LIBERADO com G1 a G10 atendidos.
- Estado dos portões (22:50 BRT): G1 termo **não atendido** (precisa de dados reais do controlador, linha da `policy_version`, assinatura do Vinicius); G2 atendido com risco aceito (2FA declarado; token com escopo amplo aceito por escrito); G3 conta própria do Vinicius, não verificado; G4, G5 OK; G6 OK no PC, falta print do health em 4G da URL atual do Gist; G7 refazer na hora; G8 relógios não verificado; G9 parcial; G10 divergência `2026-11-25` × versão do termo, aceita pela TÊMIS como anomalia aberta.
- T0 do C1 = Gist estável em 3 leituras seguidas. Relatório final deve **separar** os dados do teste dos do piloto de 25/26-11 (1 conta ativa, 72 `train_events`). Evidências em `docs/testes/evidencias-2026-12-02/`.

### 3.4 TÊMIS
- Pareceres anteriores: `0bec954` release **reprovado** (P0 `ServerDialog.kt:47`), teste interno aprovado com ressalvas; P1 host `*.trycloudflare.com`; P2 refresh sem auditoria (tratado na S-017/S-019).
- Pendente: revisar roteiro e termo (controlador, contato, prazo); veto ou aceite das 4 decisões do HEIMDALL (conta nova, o Vinicius apaga pelo app, `train_events` apagados, divergência de versão); diagnóstico da E8 sem `FLAG_SECURE` (5 condições); texto final da E9 (retirar "Anônimo" e "300 m" enquanto não forem verdadeiros).

### 3.5 MÍMIR
- Entregue: RIPD v0.2 beta interno e termo (ambos sem commit e sem aprovação do Encarregado); plano E1 a E11 (3 fases e Portão 0).
- Aberto: prazo do consentimento do beta resolvido em 7 dias (D-038); reavaliar 72 h antes do público; `segment_stats` só com k ≥ 5; E9 fora do lote do HEFESTO até a revisão final da TÊMIS e a parte cliente da S-020.

### 3.6 ÍRIS (se continuar)
- Entregue: análise de UI e pacote aprovável (tokens em `contracts/brand-tokens.json` primeiro, depois Compose e SwiftUI; regra "selecionado nunca só por cor"). Hyperframes em stand-by. Nada de UI vai ao campo de 02/12; build separado depois do Portão 0.

### 3.7 HUGIN
- Encerrado. Conclusão: o celular chegou ao servidor em 01/12 (24 `train_events`); o backend `0bec954` nunca gravou `telemetry_points`. Parecer em `docs/testes/2026-12-01-parecer-hugin-teste-abortado.md`.

## 4. Chat do projeto
Não dá para limpar nem compactar o chat por aqui. Sugestão: ao fim do campo, a ATENA posta uma mensagem única de estado (seções 3.0 e 3.1) e o Luciano tira o foco das mensagens longas antigas; as decisões já estão em `docs/decisoes.md`.

## 5. Riscos do que não é token
- **Arquivos sem commit** (só no disco): `docs/design/` (3 arquivos), `docs/lgpd/RIPD-v0.2-beta-interno.md`, `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md`, `docs/testes/2026-12-01-parecer-hugin-teste-abortado.md`, `docs/testes/CRITERIOS-ACEITE-v2.md` (a D-028 já os cita como fonte). Não limpar a árvore nem trocar de branch com `clean`/`stash` antes de a ATENA decidir o commit.
- Não recomendei apagar nenhum documento de decisão ou LGPD.

## DECISÕES PENDENTES
1. **Luciano:** autorizar desligar conectores não usados nas sessões que reiniciarem (achado 2).
2. **Luciano/ATENA:** compactar a sessão do HEFESTO agora (antes do LIBERADO) ou deixar rodar até o fim do campo (achado 1).
3. **ATENA:** criar `docs/INDEX.md`, a página de estado E1 a E11 e o `ESTADO-CAMPO-02-12.md` (achados 3 a 5); esta auditoria não faz isso.
4. **ATENA/TÊMIS/Luciano:** versão do termo (0.2 × 0.1) e se os dados do controlador são reais.
5. **ATENA:** decidir o commit dos arquivos listados na seção 5.

## PRÓXIMO PASSO
ATENA integra este plano e o Luciano responde às decisões 1 e 2; compactação só depois de o HEFESTO entregar as pendências, nunca durante o campo.
