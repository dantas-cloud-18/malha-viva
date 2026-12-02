# Resultado do campo de 02/12 (Heimdall), consolidado para a ATENA

PAPEL: HEIMDALL. Só testa. Horários em BRT (UTC − 3 h), salvo indicação. Sem coordenadas, IP, token ou senha. Medição só por `train_events`, `consents`, `refresh_tokens`, `session_audit` e log `br.malhaviva.telemetry.access`; nunca por `telemetry_points`.
Data deste consolidado: 02/12 09:05 BRT (12:05Z). Fontes: registro do campo (`2026-12-02-registro-campo.md`), parcial do Hefesto das 08:15 (`50bdb01`, ramo `feat/s-017-observabilidade`), marcas do reinício do Hefesto, monitor de health do Heimdall (PC), API pública do Gist.

> **Atualização 09:07 BRT (12:07Z): dados do Hefesto das 08:52 BRT incorporados** (log completo da janela, só leitura; arquivos em `evidencias-2026-12-02/`). A primeira versão deste consolidado (`72fbd69`) só tinha a parcial até 08:15:42; esta seção substitui o que ficou parcial. **Ainda faltam o "INICIEI hh:mm" e os relatos do Vinicius** (hora de descida, quedas de sinal).

## Resultado por critério
| Critério | Resultado | Evidência e ressalva |
|---|---|---|
| **C0** Dado chega (1º envio aceito em até 60 s do "INICIEI") | **NÃO AVALIÁVEL como definido; indicativo positivo** | Não há "INICIEI hh:mm" do Vinicius, então os 60 s não podem ser contados. Fatos: 73 envios aceitos e **0 rejeições** até 08:15:42; envios desde **07:52:43** (token `54fb6b64`, 3 envios) e de **08:06:49** (token `01a1aacb`); `train_events` na manhã: 87 no total às 08:52, o último às 08:29:55 em `santa-cruz`; 161 envios 202 no token `01a1aacb` até 08:27, sem nenhuma rejeição |
| **C1** Reconexão do túnel (amostra única, D-047) | **PASSOU** | Reinício solicitado 11:27:57,2Z; T0 (raw estável) 11:29:07,3Z (Hefesto) e 11:30:06Z (Heimdall, o mais tardio vale); **T1 11:29:08,3Z**; T1 − T0 = **0,9 s**; T1 − reinício = **71,1 s**; sem queda de 4G relatada (T4G sem desconto). **Amostra única** (v2 pede 2 de 3), aceita pelo Luciano (D-047): indicativo, não aprovação definitiva |
| **C2** Health 200 na janela | **PASSOU na visão do PC, com ressalva de 4G** | Monitor: **300 leituras** (11:13:45Z a 12:04:45Z), **294 em 200 (100% fora do reinício)**; os **6 erros** são o reinício, de 11:28:03Z a 11:28:54Z (51 s, esperado). Latência pela URL pública: mínimo 69 ms, mediana 89 ms, p95 320 ms, máximo 691 ms. **Faltam os 2 pontos de 4G do celular (início e fim, com print): não coletados.** O health de 4G só existe do dia 01/12 |
| **C3-T** Lacunas, temporal | **Critério ANTIGO (limiar 30 s): FALHOU na meta. Critério NOVO (D-048, limiar 60 s): PASSOU.** Os dois lado a lado na seção "C3-T: critério antigo × novo" abaixo. **O critério mudou depois do teste (D-048, 02/12 12:09Z)** | Dados: antes do reinício, token `01a1aacb`: 161 envios, todos 202, média 6,5 s, 15 leves e 2 de 40,1 s (08:15:32 e 08:19:47). Reinício: 75,6 s às 08:29:08 (túnel, comprovado). Início da viagem: 80,2 s às 08:08:09 (primeiros 2 min, excluída). Detalhe e cuidados na seção abaixo |
| **C3-E** Lacunas, espacial | **NÃO AVALIÁVEL** | Sem geometria da via validada em campo e sem `telemetry_points` (não é gravado nesta versão) |
| C4 Sessão (`session_audit`) | **PARCIAL, sem problema visto** | Até 08:15: 5 `REFRESH OK`, 1 `REFRESH UNKNOWN` (esperado: sessão de 01/12 do servidor local); nenhum `REUSE`/`REVOKED`/`EXPIRED`; tabela sem IP nem token |
| C5 Consentimento | **PARCIAL** | 1 consentimento concedido na janela (2 `consent_events`), na conta do piloto de 25/11; `policy_version` do app `2026-11-25` ≠ termo `beta-interno-0.2` (anomalia aberta, aceita pela TÊMIS, G10 dispensado por D-045) |
| C6 Privacidade do log | **PASSOU (parcial)** | Parcial das 08:15: 0 padrões de coordenada, 0 token/cabeçalho/senha |
| C7 `train_events` | **PARCIAL** | 77 às 08:15 e 85 às 08:33; último 08:24:44 em `tancredo-neves`. Anomalias conhecidas de 26/11 (ARRIVAL e DEPARTURE no mesmo instante, `train_id` trocando etc.) **não foram reanalisadas hoje** (sem o `-Modo janela` completo) |
| **C9** Isolamento | **PARCIAL, sem outro cadastro visto** | `accounts` criadas na janela: 0; `devices` criados: 1 (o do Vinicius). Sem ressalva até o fim do teste |
| **C9b** Tokens efêmeros | **PASSOU** | 2 `POST /v1/telemetry/tokens` 201 e 2 `token_ref` distintos (esperado 1 ou 2) |
| **C8** Expurgo | **PENDENTE** | Ordem (D-046): exportar, **revogar só o dispositivo novo**, `purge-window` sem flag; **conta do piloto preservada** |
| Parada automática em Santa Cruz | **PARADA PROVAVELMENTE MANUAL (a confirmar com o Vinicius); a parada automática NÃO foi testada** | Luciano (09:11 BRT): **o Vinicius desceu e parou no mesmo horário, 08:33**. Chegada em `santa-cruz` 08:29:55 → 08:33 = 3 min 05 s. **Último lote 2xx 08:34:21**, sem envio por 17,9 min até as 08:52:15. **Os ~81 s até o último lote (INFERIDO):** (a) o horário 08:33 é dado **em minuto**, então o instante real fica entre 08:33:00 e 08:33:59 e o intervalo real até 08:34:21 é de **22 a 81 s**; (b) o corte de **300 m** retém os últimos 300 m e causa **atraso natural de 25 a 40 s** perto da estação (CRITERIOS-ACEITE-v2, Mímir); (c) o relógio do celular não foi conferido (G8), então pode haver deriva entre o horário dito e o do servidor. (a) e (b) juntos cobrem 22 a 81 s. **Se o Vinicius confirmar que tocou em PARAR, a parada fica MANUAL e a parada automática continua não testada;** a pergunta "tocou em PARAR?" ainda é a que decide |

## Falhas de processo (do lado do teste, não do app)
1. **LIBERADO ausente:** o teste começou às 08:12 sem o meu LIBERADO e sem portões verificados por mim (G3, G6, G8, G11, G7, G12).
2. **"INICIEI hh:mm" ausente:** sem ele o C0 não é calculável; os envios começaram às **07:52:43**, **20 min antes** do início declarado, com 3 envios e uma pausa de ~14 min.
3. **G3 não atendido:** nenhuma conta própria nova; o Vinicius entrou na **conta do piloto de 25/11** num dispositivo novo e consentiu de novo. Isso quase levou o expurgo a apagar a conta do piloto; corrigido por decisão do Luciano (D-046).
4. **Prints e evidências do celular ausentes:** G6 (health em 4G), G8 (horário automático), G11 (menu Servidor), consentimento. **Nenhum ponto de 4G** no C2.
5. **Baseline G7 feita depois do início** (11:15:43Z, ~3 min depois), não "imediatamente antes do LIBERADO"; a de 01:38Z estava velha.
6. **Relato de queda de sinal ausente:** nenhum "sem sinal das hh:mm às hh:mm". Há um indício de interrupção percebida pelo Vinicius (relato de que o "app voltou a funcionar", ~08:26) que **não tem horário nem causa registrados**; pode ser a lacuna de 40,1 s ou outra depois das 08:15.
7. **Ensaio do expurgo (G12) e preflight do Hefesto:** não vistos por mim antes do início.
8. **Parada em Santa Cruz sem PARAR manual:** mudança de plano durante o teste (decisão do Luciano, 08:35); o roteiro mandava parar dentro da estação.
9. **Log de acesso só cobre `/v1/telemetry/*`:** login e refresh só aparecem em `session_audit`; sem log de requisições de leitura (mapa), o que não impediu o teste.

## Achados técnicos e candidatos a correção ou melhoria (para o HEFESTO; hipóteses, não verificadas no código por mim)
1. **Muitos intervalos de ~10 s com envio nominal de 5 s** (os de 9,5 a 10,5 s aparecem várias vezes, sem falha de rede). **INFERIDO:** o laço de envio de 5 s encontra o lote sem pontos novos em alguns ciclos (amostragem de GPS de 5 s desalinhada com o envio) e pula o ciclo. Se for isso, é cadência, não falha; vale conferir `SamplingPolicy.kt` e `TrackingService.kt` e, se for o caso, ajustar a regra de lacuna ou a cadência.
2. **Rajada com 429 depois da reconexão:** 10 envios em ~1 s e 3 respostas 429 (11:29:09,3Z; 11:29:13,0Z; 11:29:17,9Z) quando o app reenviou o acúmulo do intervalo do reinício. Candidatos: espaçar o reenvio do acúmulo (backoff/pacing) e tratar 429 com `Retry-After`; revisar o limite de taxa do servidor para esse caso. Risco já conhecido de lote duplicado no retry.
3. **Dois tokens efêmeros com 14 min de pausa** (3 envios e depois 70): investigar se foi parada manual do Vinicius ou rotação/expiração do token; se o token expira no meio da viagem, o app precisa renovar sem pausa.
4. **Lacuna de 80,2 s no início da viagem** (partida/GPS/ativação): medir o tempo de "fix" e do primeiro envio; considerar enviar o primeiro lote assim que houver o primeiro ponto.
5. **Lacuna de 40,1 s sem causa de rede:** sem log do app no celular não dá para separar 4G, segundo plano e GPS. Candidato: log local de envio (sucesso/erro/latência) exportável, e tela de diagnóstico da 0.1.9 com último envio e último erro.
6. **Gist, propagação:** o raw leva ~40 a 60 s para mostrar a URL nova (meu monitor viu 11:29:05Z; o Hefesto, 11:28:27Z) e o app recuperou em 71 s. Melhoria: ler o Gist pela API (menos cache) ou tolerar a URL antiga por mais tempo.
7. **Observabilidade:** log de acesso também para login/refresh (hoje só `session_audit` de refresh), e correlação envio × `train_events` no relatório do `campo-consultas.ps1`.
8. **Parada automática:** confirmar no código a regra real e registrar em teste automatizado a distância e o tempo até parar (esperado ~150 m e ~2 min).
9. **`TrackingTest` (4 falhas)** segue aberto (S-018) e pode alterar quais pontos são enviados.

## Anomalias abertas
Divergência de `policy_version` (app `2026-11-25` × termo `beta-interno-0.2`); token do Gist de escopo amplo (risco aceito, D-041); dados do piloto (25 e 26/11) na mesma base; Gist com 6 revisões, todas do dono (1 nova esperada, 11:28:12Z).

## Pendente para fechar
1. ~~Log completo da janela~~ **recebido (Hefesto, 08:52 BRT).** Falta só o `-Modo janela` completo (`session_audit`, `consents`) e a conferência do C7 com os `train_events` finais.
2. **Vinicius:** hora em que desceu em Santa Cruz e direção em que andou; hora e local de qualquer queda de sinal (principalmente 08:14:52 a 08:15:32 e ~08:26); se entrou na conta antiga.
3. **Expurgo:** exportar, revogar só o dispositivo novo, `purge-window` sem flag; conferir contagens contra a baseline de 11:15:43Z.
4. **Hefesto:** regra de parada no código.

## DECISÕES PENDENTES
1. **Hefesto:** entregar o log completo e o último lote depois da chegada.
2. **Vinicius:** relatos acima (descida, direção, quedas de sinal).
3. **Luciano/ATENA:** o C3-T fica PARCIAL com meta não atingida se não vier evidência de 4G: aceitar a classificação ou pedir reteste?
4. **ATENA:** priorizar os candidatos 2, 3 e 5 para o HEFESTO.

## PRÓXIMO PASSO
O Hefesto entrega o log completo; o Heimdall fecha C0 (se vier o INICIEI), C3-T, parada automática e C8, e atualiza este arquivo.

## Relato do Luciano (09:06 BRT, repassado pela coordenação)
- **"Ele terminou às 08:33."** Registrado. Não especifica descida, PARAR ou fim do teste (ver linha da parada acima).
- **"Estão todas aprovadas."** **Esclarecido pela coordenação (09:07 BRT): a Atena entendeu como S-036, S-037 e S-038 aprovadas.** **Não muda critério nem resultado do teste.** A pergunta ao Vinicius ("tocou em PARAR? a que horas desceu?") já foi levada ao Luciano.

## C3-T: critério antigo × novo (lado a lado; o critério mudou DEPOIS do teste)
**Aviso de método.** O limiar do C3-T subiu de **10/30 s para 60 s** pela **D-048, de 02/12 12:09Z, depois de o teste ter acontecido** (08:06 a 08:34 BRT). O resultado de hoje **muda de FALHOU para PASSOU só por causa dessa troca de limiar**; por isso os dois ficam explícitos e **o resultado novo não deve ser lido como melhora do app**. Procedência da D-048: valor-exemplo da Mímir, aceito pelo Luciano ao responder "SIM" à Mímir **e confirmado por ele no chat do projeto às 09:11 BRT ("3. 60s", resposta à lista da coordenação)**: **procedência confirmada.** A regra nova vale para os próximos testes; hoje serve de comparação.

| Lacuna (BRT) | Duração | Critério ANTIGO (relevante > 30 s; meta 0 sem causa externa) | Critério NOVO D-048 (relevante > 60 s com trem em movimento; meta 0) |
|---|---|---|---|
| 08:08:09 | 80,2 s | **excluída** (primeiros 2 min da viagem) | **excluída** (primeiros 2 min) |
| 08:15:32 | 40,1 s | **relevante, sem causa comprovada → conta** | **leve** (10 a 60 s): só registrar |
| 08:19:47 | 40,1 s | **relevante, sem causa comprovada → conta** | **leve**: só registrar |
| 08:29:08 | 75,6 s | **túnel, comprovado → não reprova** | **túnel, comprovado → não reprova** (também seria relevante > 60 s) |
| 08:30:02 a 08:32:42 (8 intervalos de 10 a 20 s) | 10 a 20 s | leves, "provável parado" (chegada em `santa-cruz` 08:29:55) | leves; **"parado por estação"** (confirmado por `train_events`: `STATION_ARRIVAL`/`STATION_DEPARTURE` em `santa-cruz` 08:29:55) |
| 08:27:12 (antes do reinício) | 10 a 20 s | leve | leve |
| **Relevantes sem causa externa comprovada** | , | **2 → FALHOU na meta** | **0 → PASSOU** |

**O que continua aberto, nos dois critérios.** As duas lacunas de **40,1 s** (08:15:32 e 08:19:47) **continuam sem causa**: no critério novo são só "leves", mas **a causa segue desconhecida** (health do PC 200 na primeira; resta 4G, segundo plano, GPS ou app; sem relato do Vinicius). Não conseguimos dizer se estavam perto de estação, então a regra "parado por estação" **não** as cobre. Recomendação: **manter as duas na lista de investigação do HEFESTO**, mesmo com o PASSOU, e não reabrir a decisão da D-048.

## Conferência do E1 do Hefesto contra C0 a C9 (09:15 BRT, 12:15Z)
Fonte: `evidencias-2026-12-02/` do Hefesto, gerados às 12:13Z (`log-20261202-121309`, `janela-20261202-121311`, `baseline-20261202-121312`; ainda no worktree dele, não commitados). Só leitura. Sem coordenadas, IP, token ou senha.

| Critério | Resultado final | Evidência do E1 |
|---|---|---|
| **C0** | **NÃO AVALIÁVEL como definido (sem "INICIEI hh:mm"); indicativo positivo** | 248 lotes 202, **0 rejeições por erro** (3 respostas 429 por taxa, ver anomalia); primeiro envio 07:52:43; segundo token a partir de 08:06:49 |
| **C1** | **PASSOU (amostra única, aceita pelo Luciano, D-047)** | inalterado: T1 − T0 = 0,9 s (Hefesto) e T1 − reinício = 71,1 s |
| **C2** | **PASSOU na visão do PC; sem pontos de 4G** | monitor do PC: 6 erros só no reinício; faltam os 2 pontos de 4G do celular |
| **C3-T** | **Critério antigo (30 s): FALHOU na meta. Critério novo D-048 (60 s): PASSOU** | Token `01a1aacb`: 245 envios, 08:06:49 a 08:34:21. Intervalos no mesmo token: n = 246, min 0,1 s, max 80,2 s, média 6,8 s; **18 leves (10 a 30 s)** e **4 acima de 30 s: 80,2 s (início, excluída), 40,1 s (08:15:32), 40,1 s (08:19:47), 75,6 s (reinício do túnel, comprovado)**. Antigo: 2 relevantes sem causa → FALHOU; novo: 0 acima de 60 s sem causa → PASSOU. **O critério mudou depois do teste; as duas lacunas de 40,1 s seguem sem causa** |
| **C3-E** | **NÃO AVALIÁVEL** | sem geometria validada |
| **C4** | **PASSOU** | `session_audit` da janela: **8 `REFRESH OK` e 1 `REFRESH UNKNOWN`** (10:51:36Z, esperado: sessão antiga do servidor local); **0 `REUSE`, `REVOKED`, `EXPIRED`**; a tabela tem só `audit_id, event, device_id, result, occurred_at` (sem IP nem token); cadeia de refresh coerente (9 tokens, 10:52:28Z a 11:44:41Z) |
| **C5** | **PASSOU, com a anomalia aberta de `policy_version`** | `consents`: 1 linha `location`, concedida 11:05:44Z (08:05:44 BRT), **não revogada**; `consent_events`: revogou e concedeu com 1 s de diferença às 11:05:43/44Z (padrão do app ao reconsentir; também em 25/11); `policy_version` `2026-11-25` ≠ termo `beta-interno-0.2` (aceita, D-045). Observação: os 3 primeiros envios (07:52:43 a 07:52:57) são **anteriores** ao reconsentimento das 08:05:44 e usaram o consentimento de 25/11 ainda vigente |
| **C6** | **PASSOU** | 0 padrões de coordenada, 0 token/cabeçalho/senha em 253 linhas do log |
| **C7** | **PARCIAL, com anomalias** | 15 `train_events` na janela (de 72 para 87), **todos `CENTRAL_TO_SANTA_CRUZ`** (sentido certo): `guilherme-da-silveira` 07:53:31, `campo-grande` 08:09:29, `benjamim-do-monte` PAUSE_START 08:10:57, `inhoaiba` 08:15:49, `cosmos` 08:19:49, `paciencia` 08:22:12, `tancredo-neves` 08:24:44, `santa-cruz` 08:29:55. Anomalias: **`PAUSE_START` em `benjamim-do-monte` sem `PAUSE_END`**; ARRIVAL e DEPARTURE no mesmo instante (conhecido de 26/11); **`consensus_devices` = 0 e `confidence` 0,330 em todos** (1 aparelho; **K ≥ 1 não foi atingido, a meta do reteste completo**); `train_id` mudou uma vez (`5c2fb7e7` às 07:53, `67582687` do resto); estações do trecho podem ter ficado sem evento (confrontar com `stations`, não feito aqui). O primeiro evento é em `guilherme-da-silveira`, **antes de Realengo**: o compartilhamento começou antes da estação planejada |
| **C9** | **PASSOU** | `accounts` 2 (1 ativa, 1 excluída), **iguais à baseline de 01:38Z (0 contas novas)**; `devices` 6 (era 5): **1 novo, o do Vinicius** (`asus ASUS_A001D`, criado 10:52:28Z) |
| **C9b** | **PASSOU** | 2 `POST /v1/telemetry/tokens` 201 e 2 `token_ref` distintos |
| **C8** | **PENDENTE** | revogar o dispositivo novo e `purge-window` (D-046); ver aviso abaixo |
| Parada em Santa Cruz | **PROVAVELMENTE MANUAL; automática NÃO testada** | último lote 08:34:21; 39 min sem envio até 09:13 |

**Anomalia: `telemetry_points` = 0** apesar de 248 lotes aceitos. **Esperado por desenho (INFERIDO, a confirmar pelo Hefesto, que investiga em leitura):** o backend em execução não persiste `telemetry_points`; o parecer do HUGIN (01/12) comprovou isso no `0bec954` e a persistência depende da S-020. Não é falha de hoje e **não invalida nenhum critério**, porque nada foi medido por essa tabela.

**Estado do app antes de purgar:** o último lote foi às **08:34:21 BRT** e **não há envio há 39 min** (log até 09:13). O celular ainda renovou a sessão às 08:42 e 08:44 (`REFRESH OK`), o que é só o app aberto, sem compartilhamento.
