# Calibracao de tempos por trecho e por estacao

Ferramenta offline (Python 3, so biblioteca padrao) que le eventos de trem exportados da tabela `train_events` e calcula:

- por trecho (par de estacoes consecutivas): mediana e p90 do tempo de viagem, da `STATION_DEPARTURE` de A ate a `STATION_ARRIVAL` de B;
- por estacao: mediana e p90 do tempo parado (`STATION_ARRIVAL` ate `STATION_DEPARTURE`).

Tudo e agrupado por sentido (`direction`) e faixa: `dia_util | sabado | domingo_feriado` x `pico | fora_pico`. Pico: 06h-09h e 17h-20h em dia util (fuso America/Sao_Paulo). Sabado e domingo/feriado sao sempre `fora_pico`.

## Exportar os CSV

```sql
\copy (SELECT train_id, corridor_id, direction, event_type, station_id, occurred_at FROM train_events ORDER BY occurred_at) TO 'eventos.csv' CSV HEADER

\copy (SELECT station_id, name, seq_order, km FROM stations WHERE corridor_id = 'RAMAL_SANTA_CRUZ' ORDER BY seq_order) TO 'estacoes.csv' CSV HEADER
```

O CSV de eventos nao contem identidade de pessoa. `train_id` identifica o trem inferido, nao um usuario.

## Rodar

```
python calibrar.py eventos.csv --estacoes estacoes.csv --saida out/
```

Opcoes: `--min-amostras N` (padrao 3), `--direcao SANTA_CRUZ_TO_CENTRAL|CENTRAL_TO_SANTA_CRUZ`, `--feriados datas.txt` (uma data `YYYY-MM-DD` por linha; sem o arquivo, so domingo entra em `domingo_feriado`).

Gera em `--saida`: `segment_times.json` e `relatorio.md`. Testes: `python -m unittest`.

## Regras de calculo

- Os eventos de cada (trem, sentido) sao ordenados por horario e lidos em pares consecutivos.
- Par com `PAUSE_START` no meio (incidente) e descartado.
- Amostras absurdas sao descartadas: viagem fora de 20 s a 40 min; parada fora de 3 s a 15 min.
- Com `--estacoes`, so entram trechos entre estacoes adjacentes (`seq_order` diferindo em 1). Sem o arquivo, vale a sequencia observada.
- A faixa usa o horario da saida (viagem) ou da chegada (parada).
- Combinacao com menos de N amostras sai com `"poucos_dados": true`; nao use esses valores como tempo calibrado.

## Esquema do `segment_times.json`

```json
{
  "versao": 1,
  "gerado_em": "2026-03-10T12:00:00+00:00",
  "fuso": "America/Sao_Paulo",
  "direcao": "todas",
  "min_amostras": 3,
  "trechos": [
    {"direcao": "CENTRAL_TO_SANTA_CRUZ", "dia": "dia_util", "periodo": "pico",
     "de": "central-do-brasil", "para": "sao-cristovao",
     "n": 5, "mediana_s": 300.0, "p90_s": 300.0, "poucos_dados": false}
  ],
  "estacoes": [
    {"direcao": "CENTRAL_TO_SANTA_CRUZ", "dia": "dia_util", "periodo": "pico",
     "estacao": "sao-cristovao", "n": 5, "mediana_s": 30.0, "p90_s": 30.0, "poucos_dados": false}
  ],
  "descartes": {"incidente_no_trecho": 1, "viagem_absurda": 1}
}
```

- `direcao` (topo): filtro usado, ou `"todas"`. Cada item traz o seu proprio `direcao`.
- `dia`: `dia_util | sabado | domingo_feriado`. `periodo`: `pico | fora_pico`.
- Tempos em segundos. `n`: amostras validas. `descartes`: contagem por motivo.
- Aumente `versao` se o esquema mudar de forma incompativel.

## Limitacoes

- Com poucos usuarios (K=1) quase toda combinacao sai `poucos_dados`; a calibracao so vira confiavel com semanas de coleta.
- Evento de estacao perdido (sem chegada ou saida) apaga o par inteiro; sem `--estacoes`, uma chegada que pulou estacao gera trecho "longo" entre nao adjacentes.
- Feriados dependem do arquivo informado.
- Sem tzdata (comum no Windows), o fuso cai para UTC-3 fixo; instale `tzdata` (`pip install tzdata`) para datas com horario de verao.
- Sem tratamento de trens que dividem o mesmo `train_id` na mesma direcao em viagens distintas alem da ordenacao por horario.
