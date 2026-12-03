# Dados do OpenStreetMap (demais ramais SuperVia)

(c) OpenStreetMap contributors, licenca ODbL 1.0: https://www.openstreetmap.org/copyright

Baixados via Overpass API em 2026-12-03 por `python -I scripts/osm_supervia.py fetch`.

- `rels_raw.json`: relacoes de rota (`route=train`) com geometria dos ways e membros:
  1609111 Deodoro, 1589649 Japeri, 1578818 Paracambi, 1578053 Belford Roxo,
  1306884 + 6018221 Saracuruna (Central -> Gramacho -> Saracuruna), 1604426 Vila Inhomirim, 1604427 Guapimirim.
- `stops_raw.json`: os nos `stop_position` dessas relacoes (nome e coordenadas).
- Santa Cruz (1609112) continua em `data/osm/rel_raw.json` e ja esta no banco (V11).

Conferencia: `python -I scripts/osm_supervia.py check` e `python3 scripts/test_osm_supervia.py`
(tracado sem lacuna, estacao a ate 25 m do tracado, km crescente, nomes e ordem iguais ao mapa oficial da SuperVia).

Ainda NAO ha migracao para estes ramais: o schema atual (V1) tem `stations.station_id` global com um unico
`corridor_id`, e estacoes como Central do Brasil, Maracana, Deodoro e Saracuruna pertencem a varios ramais.
Base derivada de dados ODbL: manter a atribuicao acima e a mesma licenca.
