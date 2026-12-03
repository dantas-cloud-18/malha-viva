#!/usr/bin/env python3
"""Gera a migracao Flyway dos demais ramais SuperVia (modelo multi-ramal) a partir do OpenStreetMap.

Fonte: (c) OpenStreetMap contributors, ODbL 1.0 (https://www.openstreetmap.org/copyright).
Dados: data/osm/supervia/*.json (baixados por scripts/osm_supervia.py fetch); Santa Cruz ja esta na V11.
Desenho: docs/design/2026-12-03-modelo-multi-ramal.md.

Uso (de qualquer pasta, sem dependencias externas):
    python -I scripts/seed_supervia_ramais.py build   # le data/osm/ e a V11, escreve a migracao V16

Reaproveita scripts/osm_supervia.py (relacoes, encadeamento dos ways, conferencia com o mapa oficial) e
scripts/seed_ramal_santa_cruz.py (projecao no tracado, slug dos IDs, aspas SQL), para que estacao, km e trecho
sigam exatamente a regra da V11. Nenhuma coordenada e inventada: estacoes sao os nos stop_position do OSM e o
tracado sao os vertices dos ways.

Convencoes (iguais a V11):
  - km = distancia ao longo do tracado do proprio ramal, 0 na primeira estacao (ponta de conexao: Central do Brasil,
    ou Japeri/Saracuruna nos servicos de ponta), crescente rumo a ponta final; seq_order 1 = primeira estacao.
  - station_id = slug do nome OSM: estacoes compartilhadas caem no mesmo ID e as 23 do Santa Cruz mantem os seus.
  - trecho = projecao da estacao a projecao da seguinte (contiguos); ID `<ramal>:<de>__<para>` (Santa Cruz fica
    sem prefixo, na V11).
  - plataforma por (ramal, estacao) = circulo de 40 m em torno do stop_position daquele ramal.
"""
import importlib.util
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MIGRATION_DIR = ROOT / "backend" / "src" / "main" / "resources" / "db" / "migration"
V11 = MIGRATION_DIR / "V11__ramal_santa_cruz_network.sql"
# V15 esta reservada pela S-020 (telemetria "C reduzida", docs/sprint.md); por isso V16.
MIGRATION = MIGRATION_DIR / "V16__ramais_supervia_network.sql"
SANTA_CRUZ = "RAMAL_SANTA_CRUZ"


def _load(name):
    spec = importlib.util.spec_from_file_location(name, ROOT / "scripts" / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


osm = _load("osm_supervia")
seed = _load("seed_ramal_santa_cruz")

PLATFORM_RADIUS_M = seed.PLATFORM_RADIUS_M
MAX_STOP_OFFSET_M = seed.MAX_STOP_OFFSET_M

# Codigo em osm_supervia.LINES -> (corridor_id, nome, prefixo dos trechos, ponta de origem no nome do sentido).
CORRIDORS = {
    "DEODORO": ("RAMAL_DEODORO", "Ramal Deodoro", "deodoro", "CENTRAL"),
    "JAPERI": ("RAMAL_JAPERI", "Ramal Japeri", "japeri", "CENTRAL"),
    "PARACAMBI": ("RAMAL_PARACAMBI", "Ramal Paracambi", "paracambi", "JAPERI"),
    "BELFORD_ROXO": ("RAMAL_BELFORD_ROXO", "Ramal Belford Roxo", "belford-roxo", "CENTRAL"),
    "SARACURUNA": ("RAMAL_SARACURUNA", "Ramal Saracuruna", "saracuruna", "CENTRAL"),
    "VILA_INHOMIRIM": ("RAMAL_VILA_INHOMIRIM", "Ramal Vila Inhomirim", "vila-inhomirim", "SARACURUNA"),
    "GUAPIMIRIM": ("RAMAL_GUAPIMIRIM", "Ramal Guapimirim", "guapimirim", "SARACURUNA"),
}
# A relacao OSM de Paracambi vai Paracambi -> Japeri; invertida, o km 0 fica na conexao (Japeri), como os demais.
REVERSED = {"PARACAMBI"}


def santa_cruz_stations():
    """station_id -> nome das 23 estacoes da V11 (fonte da verdade dos IDs estaveis)."""
    rows = re.findall(
        r"INSERT INTO stations \(station_id, corridor_id, name, seq_order, km, platform\) VALUES "
        r"\('([^']+)', 'RAMAL_SANTA_CRUZ', '((?:[^']|'')+)', (\d+),",
        V11.read_text(encoding="utf-8"),
    )
    if len(rows) != 23:
        sys.exit(f"V11 com {len(rows)} estacoes, esperado 23")
    return {sid: name.replace("''", "'") for sid, name, _ in rows}


def corridor_stations(code, rels, nodes):
    """Estacoes do ramal com km (relativo a primeira), projecao e tracado; falha em qualquer dado suspeito."""
    line, gaps, stops = osm.line_and_stops(code, rels, nodes)
    if gaps:
        sys.exit(f"{code}: tracado com lacuna {gaps}")
    if code in REVERSED:
        line, stops = line[::-1], stops[::-1]
    cum = [0.0]
    for i in range(1, len(line)):
        cum.append(cum[-1] + osm.dist(line[i - 1], line[i]))
    st = []
    for s in stops:
        along, lateral, point, idx = seed.project(line, cum, s["lat"], s["lon"])
        if lateral > MAX_STOP_OFFSET_M:
            sys.exit(f"{code}: {s['tags']['name']} a {lateral:.0f} m do tracado")
        st.append({"name": s["tags"]["name"], "id": seed.slug(s["tags"]["name"]), "osm": s["id"],
                   "lat": s["lat"], "lon": s["lon"], "along": along, "point": point, "idx": idx})
    origin = st[0]["along"]
    for s in st:
        s["km"] = round((s["along"] - origin) / 1000, 3)
    for a, b in zip(st, st[1:]):
        if b["km"] <= a["km"]:
            sys.exit(f"{code}: estacoes fora de ordem: {a['name']} / {b['name']}")
    if len({s["id"] for s in st}) != len(st):
        sys.exit(f"{code}: estacao repetida no ramal")
    return st, line


def platform(s):
    return (f"ST_Buffer(ST_SetSRID(ST_MakePoint({s['lon']}, {s['lat']}), 4326)::geography, "
            f"{PLATFORM_RADIUS_M})::geometry")


def segment_wkt(line, a, b):
    coords = [a["point"]] + line[a["idx"] + 1: b["idx"] + 1] + [b["point"]]
    coords = [c for j, c in enumerate(coords) if j == 0 or c != coords[j - 1]]
    return "LINESTRING(" + ", ".join(f"{lon:.7f} {lat:.7f}" for lat, lon in coords) + ")"


SCHEMA = """\
-- 1. Estacao x ramal (N:N). stations continua sendo a estacao fisica (ID global e estavel).
CREATE TABLE corridor_stations (
    corridor_id TEXT NOT NULL REFERENCES corridors,
    station_id  TEXT NOT NULL REFERENCES stations,
    seq_order   INT  NOT NULL CHECK (seq_order >= 1),
    km          NUMERIC(8, 3) NOT NULL CHECK (km >= 0),
    platform    GEOMETRY(Polygon, 4326) NOT NULL,
    PRIMARY KEY (corridor_id, station_id),
    UNIQUE (corridor_id, seq_order)
);
CREATE INDEX corridor_stations_station_idx ON corridor_stations (station_id);
CREATE INDEX corridor_stations_platform_gix ON corridor_stations USING gist (platform);

-- Colunas legadas (V1): ficam como estao nas 23 estacoes do Santa Cruz; nas novas, NULL. Leia corridor_stations.
ALTER TABLE stations ALTER COLUMN corridor_id DROP NOT NULL;
ALTER TABLE stations ALTER COLUMN seq_order DROP NOT NULL;
ALTER TABLE stations ALTER COLUMN km DROP NOT NULL;
COMMENT ON COLUMN stations.corridor_id IS 'Legado V1: so Ramal Santa Cruz. Ramais da estacao: corridor_stations.';
COMMENT ON COLUMN stations.seq_order IS 'Legado V1: so Ramal Santa Cruz. Use corridor_stations.seq_order.';
COMMENT ON COLUMN stations.km IS 'Legado V1: so Ramal Santa Cruz. Use corridor_stations.km.';
COMMENT ON COLUMN stations.platform IS 'Plataforma de referencia; a de cada ramal fica em corridor_stations.platform.';

-- Santa Cruz copiado da V11 sem recalcular nada: mesmos IDs, ordem, km e plataformas.
INSERT INTO corridor_stations (corridor_id, station_id, seq_order, km, platform)
SELECT corridor_id, station_id, seq_order, km, platform FROM stations WHERE corridor_id = 'RAMAL_SANTA_CRUZ';

-- 2. Sentidos por ramal. along_sign +1 = km crescente (rumo a ponta final), -1 = rumo a ponta de conexao.
CREATE TABLE corridor_directions (
    direction   TEXT PRIMARY KEY,
    corridor_id TEXT NOT NULL REFERENCES corridors,
    along_sign  SMALLINT NOT NULL CHECK (along_sign IN (-1, 1)),
    UNIQUE (corridor_id, along_sign)
);
INSERT INTO corridor_directions (direction, corridor_id, along_sign) VALUES
    ('CENTRAL_TO_SANTA_CRUZ', 'RAMAL_SANTA_CRUZ', 1),
    ('SANTA_CRUZ_TO_CENTRAL', 'RAMAL_SANTA_CRUZ', -1);

-- O CHECK fixo da V1 (so Santa Cruz) vira FK; os dois valores antigos continuam validos com o mesmo sentido.
ALTER TABLE segment_baselines DROP CONSTRAINT segment_baselines_direction_check;
ALTER TABLE segment_baselines
    ADD CONSTRAINT segment_baselines_direction_fkey FOREIGN KEY (direction) REFERENCES corridor_directions (direction);

CREATE FUNCTION segment_baselines_direction_in_corridor() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM track_segments s JOIN corridor_directions d ON d.corridor_id = s.corridor_id
        WHERE s.segment_id = NEW.segment_id AND d.direction = NEW.direction
    ) THEN
        RAISE EXCEPTION 'sentido % nao pertence ao ramal do trecho %', NEW.direction, NEW.segment_id;
    END IF;
    RETURN NEW;
END
$$;
CREATE TRIGGER segment_baselines_direction_in_corridor
    BEFORE INSERT OR UPDATE ON segment_baselines
    FOR EACH ROW EXECUTE FUNCTION segment_baselines_direction_in_corridor();
"""


def render():
    """(texto da migracao, [(corridor_id, estacoes)], total de estacoes fisicas) a partir de data/osm/ e da V11, sem gravar nada."""
    rels, nodes = osm.load()
    for code in CORRIDORS:
        errors = osm.analyse_line(code, rels, nodes)["errors"]
        if errors:
            sys.exit(f"{code}: {errors}")
    known = santa_cruz_stations()  # station_id -> nome
    q = seed.q
    out = [
        "-- Demais ramais SuperVia (modelo multi-ramal): estacao x ramal N:N, sentidos por ramal e 7 ramais novos.",
        "-- GERADO por scripts/seed_supervia_ramais.py a partir de data/osm/supervia/ (baixado em 2026-12-03);",
        "-- nao edite a mao, regenere. Desenho: docs/design/2026-12-03-modelo-multi-ramal.md.",
        "-- Fonte: (c) OpenStreetMap contributors, ODbL 1.0, https://www.openstreetmap.org/copyright",
        "-- Base derivada de dados ODbL: manter esta atribuicao e a mesma licenca na base derivada.",
        "-- Aditiva: nenhuma linha da V11 (Ramal Santa Cruz) e alterada; os IDs das 23 estacoes e 22 trechos ficam.",
        "-- km = distancia ao longo do tracado do proprio ramal, 0 na primeira estacao (seq_order 1).",
        f"-- Plataforma por ramal = circulo de {PLATFORM_RADIUS_M} m em torno do stop_position OSM daquele ramal.",
        "",
        SCHEMA,
        "-- 3. Ramais novos.",
    ]
    report = []
    for code, (corridor, name, prefix, origin) in CORRIDORS.items():
        st, line = corridor_stations(code, rels, nodes)
        out += ["", f"-- {name}: {len(st)} estacoes, {len(st) - 1} trechos, {st[-1]['km']:.3f} km "
                    f"(relacoes OSM {', '.join(map(str, osm.LINES[code]))}).",
                f"INSERT INTO corridors (corridor_id, name) VALUES ({q(corridor)}, {q(name)});",
                "INSERT INTO corridor_directions (direction, corridor_id, along_sign) VALUES "
                f"({q(f'{origin}_TO_{code}')}, {q(corridor)}, 1), ({q(f'{code}_TO_{origin}')}, {q(corridor)}, -1);"]
        for s in st:
            if s["id"] in known:
                if known[s["id"]] != s["name"]:
                    sys.exit(f"ID {s['id']} ja usado por {known[s['id']]!r}, colide com {s['name']!r}")
                continue
            known[s["id"]] = s["name"]
            out.append(f"INSERT INTO stations (station_id, name, platform) VALUES ({q(s['id'])}, {q(s['name'])}, "
                       f"{platform(s)});")
        for i, s in enumerate(st, 1):
            out.append("INSERT INTO corridor_stations (corridor_id, station_id, seq_order, km, platform) VALUES "
                       f"({q(corridor)}, {q(s['id'])}, {i}, {s['km']:.3f}, {platform(s)});")
        for a, b in zip(st, st[1:]):
            out.append(
                "INSERT INTO track_segments (segment_id, corridor_id, from_station_id, to_station_id, km_start, "
                f"km_end, line) VALUES ({q(prefix + ':' + a['id'] + '__' + b['id'])}, {q(corridor)}, {q(a['id'])}, "
                f"{q(b['id'])}, {a['km']:.3f}, {b['km']:.3f}, ST_GeomFromText('{segment_wkt(line, a, b)}', 4326));"
            )
        report.append((corridor, st))
    return "\n".join(out) + "\n", report, len(known)


def build():
    sql, report, physical = render()
    MIGRATION.write_text(sql, encoding="utf-8", newline="\n")
    print(f"{MIGRATION.relative_to(ROOT)}: {physical} estacoes fisicas no total")
    for corridor, st in report:
        print(f"{corridor:22s} {len(st):2d} estacoes  {st[-1]['km']:7.3f} km  {st[0]['name']} -> {st[-1]['name']}")


if __name__ == "__main__":
    {"build": build}.get(sys.argv[1] if len(sys.argv) == 2 else "", lambda: sys.exit(__doc__))()
