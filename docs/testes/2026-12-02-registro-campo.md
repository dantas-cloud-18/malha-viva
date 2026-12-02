# Registro do campo de 02/12 (Heimdall), em andamento

Horários em UTC (BRT = UTC − 3 h). Sem coordenadas, IP, token ou senha. Medição só por `train_events`, `consents`, `refresh_tokens`, `session_audit` e log `br.malhaviva.telemetry.access`; nunca por `telemetry_points`.

## Estado às 11:14Z (08:14 BRT)
| Item | Estado | Fonte |
|---|---|---|
| Início do teste | **11:12Z** (08:12 BRT), informado pelo Luciano | relato |
| Saída do Vinicius | **NÃO INFORMADA** ao Heimdall | |
| Início do compartilhamento ("INICIEI hh:mm") | **NÃO INFORMADO** ao Heimdall | |
| **LIBERADO do Heimdall** | **NÃO DADO.** O teste começou sem ele | |
| G3 conta própria do Vinicius | **NÃO VERIFICADO** (sem confirmação do Hefesto nem do Vinicius) | |
| G6 print do health em 4G, URL atual | **NÃO RECEBIDO** | |
| G8 relógios (horário automático; PC) | **NÃO VERIFICADO** (PC não conferido por mim com `w32tm`; sem print do celular) | |
| G11 print do menu Servidor | **NÃO RECEBIDO** | |
| G7 baseline na hora; G12 ensaio do expurgo; preflight do Hefesto | **NÃO VISTOS** no repositório | |
| Gist | `https://pharmaceutical-scale-stylish-class.trycloudflare.com`, `updatedAt` 2026-12-02T01:41:08Z; 5 revisões, todas do dono, nenhuma nova | API pública do Gist |
| Health pela URL pública (do PC) | 200 desde 11:13:45Z, 78 a 105 ms | monitor `health-monitor.ps1` |
| T0 e T1 do reinício do túnel (C1) | **AINDA NÃO HOUVE reinício** | |
| Relato de falha de 4G ("sem sinal das hh:mm às hh:mm") | **NENHUM relato** até agora | |

## Pendências para fechar
1. Vinicius: "INICIEI hh:mm, estação", prints (versão/URL, 4G sem Wi-Fi, horário automático, consentimento), health em 4G.
2. Hefesto: baseline na hora e `-Modo log` da janela desde 11:12Z.
3. Luciano: confirmar o reinício único do túnel (C1) e o resultado como amostra única.

## Ressalva
Sem LIBERADO e sem os portões G3, G6, G8, G11, G7 e G12 verificados por mim, **C9 (isolamento) e o expurgo ficam com ressalva** e o resultado final deve dizer isso.

## Parcial das 08:15 BRT (11:15:43Z), fonte: `evidencias-2026-12-02/` do Hefesto (commit `50bdb01`), análise do Heimdall às 08:18 BRT
Horários BRT. Só tempos e contagens.

**Fatos (COMPROVADO).**
- **73 envios aceitos** (`POST /v1/telemetry/batches` 202), **0 rejeições**, 2 `POST /v1/telemetry/tokens` 201. Privacidade do log: 0 padrões de coordenada, 0 token/cabeçalho/senha (C6 parcial: PASSOU).
- **Dois tokens efêmeros:** `54fb6b64` (3 envios, 07:52:43 a 07:52:57) e `01a1aacb` (70 envios, 08:06:49 a 08:15:42). Intervalo entre os dois: 831,3 s, **troca de token/parada, não conta como lacuna**. **C9b: 2 tokens distintos, 2 `tokens` 201 = esperado (1 ou 2): PASSOU.**
- **Intervalos dentro do mesmo token:** n = 71, mínimo 3,6 s, máximo 80,2 s, média 7,7 s. **Lacunas leves (10 a 30 s): 5. Relevantes (> 30 s): 2.**
- **Baseline (11:15:43Z):** `accounts` 2 (1 ativa, 1 excluída), `devices` 6 (1 revogado), `consents` 1, `consent_events` 5, `refresh_tokens` 29, `session_audit` 9, `train_events` 77, `telemetry_points` 0.
- **Janela desde 10:00Z (07:00 BRT):** `accounts` criadas **0**; `devices` criados 1; consentimentos concedidos 1 (2 `consent_events`); `train_events` 5; `session_audit` REFRESH OK 5 e **REFRESH UNKNOWN 1**.

**Lacunas relevantes e causa (INFERIDO, sem log de requisições do app):**
| Lacuna | Quando | Regra C3-T | Causa provável |
|---|---|---|---|
| **80,2 s** | 08:06:49 → 08:08:09 | cai nos **primeiros 2 min da viagem** (início do token `01a1aacb`): **excluída do cálculo** | partida/GPS/ativação do envio no início |
| **40,1 s** | 08:14:52 → 08:15:32 | **conta** (fora das pontas) | **não foi o túnel nem o servidor:** o health pela URL pública deu 200 em todas as leituras do monitor entre 11:14:47Z e 11:15:48Z (72 a 284 ms). Resta 4G do celular, segundo plano, GPS ou app. **Falta o relato do Vinicius** ("sem sinal das hh:mm às hh:mm"); sem evidência de 4G, **o tempo corre contra o app** (regra v2) |

**Observações.**
- Os envios começaram às **07:52:43**, antes do início declarado (08:12 BRT): 3 envios e pausa de ~14 min (provável teste/arranque do Vinicius). O C0 (primeiro envio em até 60 s do "INICIEI") **ainda não é calculável**: falta o "INICIEI hh:mm".
- **G3 (conta própria nova): NÃO ATENDIDO.** Não há conta criada na janela; a conta ativa é a do **piloto de 25/11**. O Vinicius entrou na conta antiga num dispositivo novo e deu consentimento de novo (1 `consents`, 2 `consent_events`). **Risco no expurgo:** a decisão era "o Vinicius apaga a conta no app", mas **apagar essa conta apaga a conta do piloto de 25/11 e tudo ligado a ela**. Precisa de decisão do Luciano antes do E5 (ver pendências).
- **C4 (sessão), parcial:** 1 `REFRESH UNKNOWN` é o esperado (a sessão guardada era do servidor local de 01/12); 5 `REFRESH OK`; sem `REUSE`, `REVOKED` nem `EXPIRED`.
- **C9 (isolamento):** `accounts` criadas 0 e `devices` criados 1: nenhum outro cadastro/dispositivo na janela (parcial, sem ressalva até o fim).
- **C7:** 5 `train_events` na janela até agora.
- Monitor de health: 23 leituras até 11:17:31Z, todas 200.

## Plano do reinício único do túnel (C1)
- Condição: trecho estável (trem em movimento, **sem lacuna nem queda de sinal nos últimos 5 min**). A última lacuna (40,1 s) foi às 08:15:32, então **não antes de 08:21 BRT**, se não surgir outra.
- Antes: aviso ao Vinicius ("vou reiniciar o servidor de teste; não faça nada, só anote se o app mostrar erro e a hora") e ao Hefesto/Luciano. Comando: `oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL -AceitarTokenAmplo`.
- T0 = a mais tardia entre `gist_novo_estavel_3` (meu monitor) e `gist_raw_estavel_3_leituras_seguidas` (Hefesto). T1 = primeiro `batches` 2xx depois; T4G só com evidência. Resultado: **amostra única**.

## Pendências
1. Vinicius: "INICIEI hh:mm"; relato de queda de sinal (principalmente 08:14:52 a 08:15:32); se criou conta nova ou entrou na conta antiga.
2. Luciano: decidir o expurgo da conta (E5) dado que a conta é a do piloto de 25/11; confirmar o reinício único.
3. Hefesto: últimos `train_events` (posição do trem) para escolher o momento do reinício.

## Decisão do Luciano (08:20 BRT, 11:20Z): conta do piloto preservada
- **G3 registrado como NÃO ATENDIDO** (não há conta nova; o Vinicius usou a conta do piloto de 25/11).
- **Expurgo:** o Vinicius **não apaga a conta**. Só se **revoga o dispositivo novo** e se **apaga a janela do teste**. Roteiro (Parte 5, E5) e checklist (§5) atualizados. E4b (OTP) não se aplica.
