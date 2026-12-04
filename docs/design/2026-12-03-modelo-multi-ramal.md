# Modelo multi-ramal da malha SuperVia

Data: 2026-12-03. Papel: MÍMIR (proposta) e HEFESTO (implementação). Modelo multi-ramal aprovado pelo Luciano.

## Problema

O schema V1 foi feito para um ramal só:

- `stations.station_id` é PK global e a linha tem UM `corridor_id`, um `seq_order` e um `km`.
- `track_segments` tem `corridor_id`; o `segment_id` da V11 é `<de>__<para>` (ex.: `central-do-brasil__sao-cristovao`).
- `segment_baselines.direction` aceita só `SANTA_CRUZ_TO_CENTRAL` e `CENTRAL_TO_SANTA_CRUZ` (CHECK).

Os 7 ramais novos (Deodoro 19, Japeri 20, Paracambi 3, Belford Roxo 19, Saracuruna 20, Vila Inhomirim 8,
Guapimirim 15 estações; OSM, `data/osm/supervia/`) compartilham 10 estações (Central, São Cristóvão, Maracanã,
Silva Freire, Olímpica Engenho de Dentro, Madureira, Deodoro, Triagem, Japeri, Saracuruna). Os nós OSM da mesma
estação chegam a ficar a 140 m (Japeri) e 87 m (Saracuruna) uns dos outros; a plataforma é um círculo de 40 m.

Restrição dura: os IDs das 23 estações e dos 22 trechos do Santa Cruz não mudam (`train_events`, baselines e o
app referenciam esses IDs), e o rastreamento continua só no `RAMAL_SANTA_CRUZ`.

## Alternativas

### A. Estação duplicada por ramal (sem N:N)

Cada ramal ganha suas linhas em `stations` com ID prefixado (`japeri:central-do-brasil`).

- Pró: zero mudança de schema; consultas atuais funcionam.
- Contra: a mesma estação física vira 5 IDs (Central). Check-in, lotação e ETA por estação ficam fragmentados;
  o app desenharia 5 marcadores sobrepostos. Contraria o pedido (estação × ramal N:N).

### B. Tabela de associação `corridor_stations` (RECOMENDADA)

`stations` continua sendo a estação física (ID global, estável). Nova tabela
`corridor_stations(corridor_id, station_id, seq_order, km, platform)`, PK `(corridor_id, station_id)`,
UNIQUE `(corridor_id, seq_order)`. As colunas legadas `stations.corridor_id/seq_order/km` ficam como estão para as
23 estações do Santa Cruz e passam a aceitar NULL nas estações novas (só relaxa NOT NULL; nada é apagado).

- Pró: aditiva; os 23 IDs e os valores do Santa Cruz são copiados por SQL dentro da própria migração
  (`INSERT ... SELECT FROM stations`), sem regenerar coordenadas; código antigo que lê `stations WHERE corridor_id`
  continua vendo exatamente as 23 do Santa Cruz (rollback do app seguro).
- Contra: duas fontes para `seq_order/km` do Santa Cruz (a legada e a nova). Mitigação: comentário de coluna
  marcando a legada como obsoleta; o backend lê só `corridor_stations`; teste de igualdade entre as duas.

### C. Recriar o schema (`stations` sem corridor, `lines`, `line_stops`, migração destrutiva)

- Pró: modelo mais limpo.
- Contra: DROP/RENAME de colunas e reescrita de FKs em produção (oracle) com `train_events` já gravados;
  quebra o app atual e qualquer rollback. Não é aditiva: descartada.

## Recomendação: B, com estes detalhes

### Estação × ramal (N:N)

`corridor_stations` guarda `seq_order` (1 = ponta de conexão: Central, ou Japeri/Saracuruna nos serviços de ponta)
e `km` por ramal, medido ao longo do traçado daquele ramal (km 0 na primeira estação, crescente rumo à ponta,
mesma convenção da V11 e do `BatchIngestor`). O ID da estação é o slug do nome OSM (mesma função da V11), então as
estações compartilhadas caem no mesmo `station_id` e as do Santa Cruz reaproveitam os IDs existentes. O gerador
falha se um ID novo colidir com outra estação de nome diferente.

### Plataforma de estação compartilhada

| Opção | Avaliação |
|---|---|
| Um polígono só | Perde a plataforma real de um dos ramais: Japeri (Paracambi) fica a 140 m, fora de um círculo de 40 m. |
| União (ST_Union) | Em Japeri e Saracuruna os círculos não se tocam: vira MultiPolygon, incompatível com `GEOMETRY(Polygon)`; esconde de qual ramal é cada parte. |
| **Um polígono por (ramal, estação)** | **Recomendada.** `corridor_stations.platform` = círculo de 40 m no nó `stop_position` daquele ramal. A projeção de cada estação no traçado do próprio ramal fica correta. |

`stations.platform` continua NOT NULL como plataforma de referência: inalterada no Santa Cruz; nas novas, a do
primeiro ramal em que a estação aparece. O endpoint de rede serve a plataforma por ramal.

### Sentidos por ramal em `segment_baselines`

Nova tabela `corridor_directions(direction PK, corridor_id, along_sign ±1)`, com UNIQUE `(corridor_id, along_sign)`.
Nomes no padrão atual: `CENTRAL_TO_JAPERI` (+1, km crescente) e `JAPERI_TO_CENTRAL` (-1); nos serviços de ponta,
`JAPERI_TO_PARACAMBI`, `SARACURUNA_TO_GUAPIMIRIM` etc. O CHECK fixo da V1 é trocado por FK para
`corridor_directions(direction)` e um gatilho garante que o sentido pertence ao ramal do trecho. Os dois valores do
Santa Cruz continuam válidos com o mesmo significado, então baselines existentes continuam íntegros.

### IDs estáveis

- Estações e trechos do Santa Cruz: nenhuma linha de `stations`/`track_segments` da V11 é alterada.
- Trechos novos: `<ramal>:<de>__<para>` (ex.: `japeri:central-do-brasil__sao-cristovao`). O prefixo é obrigatório
  porque ramais diferentes ligam o mesmo par de estações por vias diferentes (geometrias distintas no OSM) e os
  tempos de viagem (baselines) são por via e serviço. O Santa Cruz fica sem prefixo (compatibilidade).
- Ramais: `RAMAL_DEODORO`, `RAMAL_JAPERI`, `RAMAL_PARACAMBI`, `RAMAL_BELFORD_ROXO`, `RAMAL_SARACURUNA`,
  `RAMAL_VILA_INHOMIRIM`, `RAMAL_GUAPIMIRIM`.

## Impactos

- **Migração:** uma Flyway aditiva gerada por `scripts/seed_supervia_ramais.py` (reaproveita
  `scripts/osm_supervia.py`), nunca editada à mão. Número: **V16** (a V15 está reservada pela S-020, ver abaixo).
- **Contrato (`contracts/openapi.yaml`):** novo `GET /v1/network/corridors` (lista de ramais, com `tracking`);
  `GET /v1/network/corridors/{corridor}` passa a aceitar os 8 ramais (`NetworkCorridor`), mesma forma de resposta.
  `Corridor` e `Direction` dos endpoints de rastreamento não mudam (só `RAMAL_SANTA_CRUZ`).
- **App atual:** consome `/v1/network/corridors/RAMAL_SANTA_CRUZ`; a resposta tem os mesmos IDs, ordem, km e
  plataformas (agora lidos de `corridor_stations`, copiados da V11; teste de igualdade linha a linha). Nenhuma
  mudança obrigatória no app.
- **Rastreamento:** `BatchIngestor`, `LiveRoutes`, `JdbcCorridorGeometry` (filtra `track_segments` por corredor) e
  `Application.TRAIN_CORRIDOR` continuam presos ao Santa Cruz. Só sai a constante de `NetworkRoutes`.

## Riscos

1. **Ordem de migrações:** se a S-020 entrar depois como V15, o Flyway (sem `outOfOrder`) recusa a V15 num banco
   que já aplicou a V16. Quem mergear depois precisa renumerar para o próximo livre (V17). Registrar no handoff.
   RESOLVIDO em 2026-12-04: a S-020 passa a usar V17 (aprovação do Luciano a pedido da Têmis; ver `docs/sprint.md`).
2. **Duas fontes de km do Santa Cruz** (legada e nova): coberta por teste de igualdade.
3. **Nós OSM distantes** (Japeri 140 m): plataforma por ramal resolve a geometria, mas check-in "na estação Japeri"
   passa a valer para as duas plataformas quando houver rastreamento nesses ramais.
4. **Dados OSM mudam:** a migração é um retrato de 2026-11-25 (Santa Cruz) e 2026-12-03 (demais). Atualizar exige
   nova migração gerada, nunca editar a V16.
5. **ODbL:** atribuição no cabeçalho da migração e nos READMEs de `data/osm/`; o app já exibe a do Santa Cruz.

## Decisões pendentes (produto)

Seguimos o padrão mais conservador em cada uma; mudar depois é só dado/rótulo, não schema.

- **DECISÃO PENDENTE 1:** Paracambi, Vila Inhomirim e Guapimirim aparecem como ramais próprios na lista ou como
  extensões de Japeri/Saracuruna? Padrão adotado: ramais próprios, como as relações OSM.
- **DECISÃO PENDENTE 2:** nomes exibidos: grafia OSM (já usada na V11, ex. "Olímpica Engenho de Dentro",
  "Benjamim do Monte") ou a do mapa oficial? Padrão adotado: OSM, para não mudar nomes que o app já mostra.
- **DECISÃO PENDENTE 3:** o app mostra um marcador por estação física (por `station_id`) ou um por ramal?
  Padrão adotado na API: um `station_id` por estação física; o desenho fica para a tarefa do app.
- **DECISÃO PENDENTE 4:** quando e em quais ramais ligar o rastreamento. Padrão: só Santa Cruz (`tracking: true`).

## Registro da implementação (2026-12-03)

- Migração: **V16** `V16__ramais_supervia_network.sql`. Conferido em todas as branches do origin: a maior versão
  existente é V14; a V15 fica reservada para a S-020 (`docs/sprint.md`). Se a S-020 entrar depois da V16, renumerar
  a dela para V17 (Flyway sem `outOfOrder`).
- Gerador: `scripts/seed_supervia_ramais.py build` (reaproveita `osm_supervia.py` e `seed_ramal_santa_cruz.py`);
  `scripts/test_seed_supervia_ramais.py` falha se a V16 versionada divergir da gerada.
- Resultado: 104 estações físicas (23 do Santa Cruz + 81 novas), 127 pares estação × ramal, 7 ramais novos.
  Serviços de ponta orientados a partir da conexão: Paracambi com km 0 em Japeri (a relação OSM vai no sentido
  contrário e foi invertida), Vila Inhomirim e Guapimirim com km 0 em Saracuruna.
- App Android: os demais ramais aparecem ao fundo do mapa de trens, em cinza neutro, com um marcador por
  `station_id` (padrão conservador das decisões pendentes 1 e 3). Rastreamento, câmera e lista seguem só no
  Santa Cruz. iOS não foi alterado.
