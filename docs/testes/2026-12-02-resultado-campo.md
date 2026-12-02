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
| **C3-T** Lacunas, temporal | **FALHOU na meta (2 lacunas relevantes sem causa externa comprovada); reclassifica se vier evidência de 4G** | Antes do reinício, token `01a1aacb` (08:10 a 08:27): **161 envios, todos 202**, intervalos de 3,6 a 40,1 s, média 6,5 s, **15 leves (10 a 30 s)** e **2 relevantes (> 30 s): 40,1 s às 08:15:32 e 40,1 s às 08:19:47**. As duas **contam** (fora dos 2 min das pontas) e **não têm causa externa comprovada**: o health do PC estava 200 na primeira; resta 4G, segundo plano, GPS ou app, **sem relato do Vinicius**; pela regra v2 o tempo corre contra o app. Não contam: **80,2 s às 08:08:09** (primeiros 2 min da viagem) e **75,6 s às 08:29:08** (reinício do túnel, causa **túnel**, comprovada). Depois do reinício, 8 intervalos de 10 a 20 s (08:30:02 a 08:32:42) logo depois da **chegada em Santa Cruz (08:29:55)**: **provável parado/andando devagar** (INFERIDO, sem velocidade no log); pela regra v2 (≤ 20 s parado = não é lacuna) **não contam** se o Vinicius confirmar que estava parado ou a pé |
| **C3-E** Lacunas, espacial | **NÃO AVALIÁVEL** | Sem geometria da via validada em campo e sem `telemetry_points` (não é gravado nesta versão) |
| C4 Sessão (`session_audit`) | **PARCIAL, sem problema visto** | Até 08:15: 5 `REFRESH OK`, 1 `REFRESH UNKNOWN` (esperado: sessão de 01/12 do servidor local); nenhum `REUSE`/`REVOKED`/`EXPIRED`; tabela sem IP nem token |
| C5 Consentimento | **PARCIAL** | 1 consentimento concedido na janela (2 `consent_events`), na conta do piloto de 25/11; `policy_version` do app `2026-11-25` ≠ termo `beta-interno-0.2` (anomalia aberta, aceita pela TÊMIS, G10 dispensado por D-045) |
| C6 Privacidade do log | **PASSOU (parcial)** | Parcial das 08:15: 0 padrões de coordenada, 0 token/cabeçalho/senha |
| C7 `train_events` | **PARCIAL** | 77 às 08:15 e 85 às 08:33; último 08:24:44 em `tancredo-neves`. Anomalias conhecidas de 26/11 (ARRIVAL e DEPARTURE no mesmo instante, `train_id` trocando etc.) **não foram reanalisadas hoje** (sem o `-Modo janela` completo) |
| **C9** Isolamento | **PARCIAL, sem outro cadastro visto** | `accounts` criadas na janela: 0; `devices` criados: 1 (o do Vinicius). Sem ressalva até o fim do teste |
| **C9b** Tokens efêmeros | **PASSOU** | 2 `POST /v1/telemetry/tokens` 201 e 2 `token_ref` distintos (esperado 1 ou 2) |
| **C8** Expurgo | **PENDENTE** | Ordem (D-046): exportar, **revogar só o dispositivo novo**, `purge-window` sem flag; **conta do piloto preservada** |
| Parada automática em Santa Cruz | **INCONCLUSIVO (falta saber se o Vinicius tocou em PARAR e a hora da descida)** | **Último lote 2xx às 08:34:21 BRT; sem envio há 17,9 min às 08:52:15.** Chegada em `santa-cruz` 08:29:55 (último `train_events`; total 87). **Relato (Luciano, 09:06 BRT): o Vinicius "terminou às 08:33"**, sem dizer se foi a descida, o toque em PARAR ou o fim do teste. Tempos: chegada → 08:33 = **3 min 05 s**; 08:33 → último lote = **~1 min 21 s**; chegada → último lote = **4 min 26 s**. **Se 08:33 foi PARAR:** o último lote 81 s depois seria um resíduo longo (o esperado seria o envio final quase imediato), logo **não** seria parada automática. **Se 08:33 foi a descida:** o app parou ~81 s depois, **mais rápido que os ~2 min esperados** (3 leituras a > ~150 m da linha), mas não impossível (as leituras podem ter começado antes). **Não dá para afirmar parada automática.** Falta uma pergunta: "Você tocou em PARAR? A que horas desceu do trem?" |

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
