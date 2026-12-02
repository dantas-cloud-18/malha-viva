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
