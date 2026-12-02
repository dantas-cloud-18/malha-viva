PAPEL: ATENA. Fechamento do campo de 02/12 (Vinicius, Realengo → Santa Cruz, 07:52 a 08:34 BRT).
Fontes, todas já gravadas neste repositório: `docs/testes/2026-12-02-registro-campo.md` e `docs/testes/2026-12-02-resultado-campo.md` (Heimdall, com dados do Hefesto), `docs/decisoes.md` (D-044 a D-051) e `docs/sprint.md`. Horários em BRT (UTC − 3 h). Sem coordenadas, IP, token ou senha.
Limites: a análise da Mímir (plano de UI) e as evidências brutas do Hefesto (`evidencias-2026-12-02/`) **não estão versionadas nesta branch** [DADO AUSENTE]; os números abaixo vêm do que o Heimdall já gravou.

## 1. Resultado por critério
| Critério | Resultado | Observação |
|---|---|---|
| C0, dado chega em até 60 s do "INICIEI" | **NÃO CALCULÁVEL** | Não há "INICIEI hh:mm". Indicativo positivo: 248 lotes 202 e nenhuma rejeição por erro até a conferência |
| C1, reconexão do túnel | **PASSOU, amostra única** | T1 − T0 = 0,9 s (Hefesto); T1 − reinício = 71,1 s. A regra v2 pede 2 de 3; o Luciano aceitou a amostra única (D-047): indicativo, não aprovação definitiva |
| C2, health pela URL pública | **PASSOU na visão do PC** | 294 de 300 leituras em 200; os 6 erros são o reinício (51 s). **Faltam os 2 pontos de 4G do celular** [DADO AUSENTE] |
| C3-T, lacunas, limiar 60 s (D-048) | **PASSOU** | 0 lacunas acima de 60 s sem causa. **O critério mudou depois do teste**: com o limiar antigo (30 s) o resultado era FALHOU por duas lacunas de 40,1 s (08:15:32 e 08:19:47). Não ler como melhora do app. As duas continuam **sem causa conhecida** |
| C3-E, lacunas espaciais | **NÃO AVALIÁVEL** | Sem geometria da via validada e sem `telemetry_points` |
| C4 a C6, C9, C9b | **PASSARAM** (C5 com anomalia) | `session_audit` sem IP nem token; log sem coordenadas nem token; 0 contas novas; 2 tokens distintos. `policy_version` do app (`2026-11-25`) difere do termo (`beta-interno-0.2`), aceita (D-045) |
| C7, `train_events` | **PARCIAL, com anomalias** | Sentido certo; `PAUSE_START` sem `PAUSE_END`; ARRIVAL e DEPARTURE no mesmo instante; `consensus_devices` = 0 (1 aparelho) |
| C8, expurgo | **PENDENTE** | Ordem da D-046: revogar só o dispositivo novo e apagar a janela; conta do piloto preservada |
| Parada em Santa Cruz | **NÃO CONFIRMADA** | O Vini terminou às 08:33 (informado pelo Luciano), último lote 08:34:21. **Causa da parada (manual ou automática) não confirmada**; a parada automática **não foi testada** |

`telemetry_points` ficou em 0 por desenho: a posição só existe em memória (informação do Hefesto, repassada pela Mímir). Não invalida nenhum critério.

## 2. Falhas de processo (do teste, não do app)
1. Início sem o LIBERADO do Heimdall e sem os portões G3, G6, G8, G11, G7 e G12 verificados.
2. Sem "INICIEI hh:mm"; os envios começaram às 07:52:43, 20 min antes do início declarado.
3. G3 não atendido: o Vini usou a conta do piloto de 25/11 (corrigido na D-046, que preserva a conta).
4. Sem prints do celular (health em 4G, horário automático, menu Servidor, consentimento) e sem relato de queda de sinal.
5. Parada em Santa Cruz sem PARAR manual, por decisão do Luciano durante o teste.

## 3. Correções aprovadas (D-051)
Ordem: S-018 (Portão 0, `TrackingTest`) primeiro; depois S-041, S-039, S-040, S-034, S-035, S-036, S-038; a S-037 executa junto com o E8. As etapas de UI (S-028 a S-033) seguem PROPOSTO.
- **S-041:** não emitir `STATION_DEPARTURE` no terminal em `passEvents`, com teste.
- **S-039:** app respeita o `Retry-After` do 429 e o uploader devolve resultado tipado (houve 10 envios em ~1 s e 3 respostas 429 depois do reinício).
- **S-040:** contagens por lote no log de telemetria, sem dados pessoais.
- **S-034 e S-035:** retenção de `train_events` (30 dias, D-044) e `LgpdRoutesTest` (UTC × BRT).
- **S-036 e S-038:** classificar lacunas contra `train_events` e travar o processo do campo.
- **S-037:** diagnóstico do app, fundido no E8 (D-049).

## 4. Riscos de privacidade
1. **Um único aparelho:** com 1 testador, a posição é atribuível a ele; `consensus_devices` = 0 em todos os eventos.
2. **Termo dispensado** só para este teste e para o Vini como único testador (D-042); volta a valer antes de um segundo testador.
3. **Conta do piloto preservada** (D-046): dados de 25 e 26/11 na mesma base.
4. **Token do Gist com escopo amplo**, risco aceito por escrito (D-041).
5. **`policy_version` divergente:** o consentimento ficou gravado com `2026-11-25`, não com a versão do termo.
6. **Posição perto de estação** [INFERÊNCIA, leitura do código]: pontos a até 250 m de uma estação ficam fora do corte de 300 m e são enviados; sem parar manualmente, a parada automática só vale se o Vini se afastar da linha.
7. **Retenção:** `train_events` ficam 30 dias no banco (D-044) e fora do backup (D-040); a posição bruta não é gravada.

## 5. Pendências do Luciano
1. Merge na `main` (nenhum branch de trabalho foi mergeado; D-035).
2. Parada automática não confirmada: se o Vini tocou em Parar e o que o app mostrou.
3. S-028 a S-033 (UI), aprovadas só por ele, depois da etapa da Íris e da S-018.
4. Compra do domínio (S-023): "Não" por ora (D-050).
5. Gravar a posição bruta ou não: decisão futura dele, Bloco 3 (S-020).
6. Ordem dele, necessária antes de qualquer rotação do log do `oracle` ou mudança em `oracle-*` (D-051).
