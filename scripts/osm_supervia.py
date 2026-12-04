#!/usr/bin/env python3
"""Baixa e confere no OpenStreetMap os ramais da SuperVia que ainda nao estao no banco.

Fonte: (c) OpenStreetMap contributors, ODbL 1.0 (https://www.openstreetmap.org/copyright).
Referencia cruzada: mapa oficial da malha SuperVia (lista de estacoes por ramal), em EXPECTED abaixo.

Uso (de qualquer pasta, sem dependencias externas):
    python -I scripts/osm_supervia.py fetch   # baixa data/osm/supervia/*.json (Overpass; so para atualizar)
    python -I scripts/osm_supervia.py check   # confere geometria e nomes; sai com erro se algo falhar

O check nao grava no banco. Ele prova, para cada ramal, que:
  - os ways da relacao encadeiam sem lacuna (tracado continuo);
  - cada estacao (no stop_position) fica a no maximo MAX_STOP_OFFSET_M do tracado;
  - as estacoes avancam ao longo do tracado (km estritamente crescente);
  - nomes, ordem e quantidade batem com o mapa oficial (EXPECTED, com ALIAS para abreviacoes do mapa).
E mede a distancia entre os nos OSM de estacoes que aparecem em mais de um ramal (estacoes compartilhadas).
"""
import json
import math
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OSM_DIR = ROOT / "data" / "osm"
OUT_DIR = OSM_DIR / "supervia"
OVERPASS = "https://overpass-api.de/api/interpreter"
MAX_STOP_OFFSET_M = 25  # mesmo limite de scripts/seed_ramal_santa_cruz.py

# Ramal -> relacoes OSM no sentido Central -> ponta (Saracuruna sao duas relacoes encadeadas em Gramacho).
# Paracambi e Vila Inhomirim/Guapimirim sao servicos de ponta (Japeri e Saracuruna). Santa Cruz (1609112)
# ja esta na V11 e entra aqui so para a comparacao de estacoes compartilhadas.
LINES = {
    "DEODORO": [1609111],
    "SANTA_CRUZ": [1609112],
    "JAPERI": [1589649],
    "PARACAMBI": [1578818],
    "BELFORD_ROXO": [1578053],
    "SARACURUNA": [1306884, 6018221],
    "VILA_INHOMIRIM": [1604426],
    "GUAPIMIRIM": [1604427],
}

# Mapa oficial da malha SuperVia (imagem enviada pelo Luciano em 2026-12-03), grafia do mapa.
EXPECTED = {
    "DEODORO": [
        "Central do Brasil", "Praça da Bandeira", "São Cristóvão", "Maracanã", "Mangueira/Jamelão",
        "São Francisco Xavier", "Riachuelo", "Sampaio", "Engenho Novo", "Méier",
        "Estação Olímpica de Engenho de Dentro", "Piedade", "Quintino", "Cascadura", "Madureira",
        "Oswaldo Cruz", "Prefeito Bento Ribeiro", "Marechal Hermes", "Deodoro",
    ],
    "SANTA_CRUZ": [
        "Central do Brasil", "São Cristóvão", "Maracanã", "Silva Freire", "Estação Olímpica de Engenho de Dentro",
        "Madureira", "Deodoro", "Vila Militar", "Magalhães Bastos", "Realengo", "Mocidade/Padre Miguel",
        "Guilherme da Silveira", "Bangu", "Senador Camará", "Santíssimo", "Augusto Vasconcelos", "Campo Grande",
        "Benjamin do Monte", "Inhoaíba", "Cosmos", "Paciência", "Tancredo Neves", "Santa Cruz",
    ],
    "JAPERI": [
        "Central do Brasil", "São Cristóvão", "Maracanã", "Silva Freire", "Estação Olímpica de Engenho de Dentro",
        "Madureira", "Deodoro", "Ricardo de Albuquerque", "Anchieta", "Olinda", "Nilópolis", "Edson Passos",
        "Mesquita", "Pres. Juscelino", "Nova Iguaçu", "Comendador Soares", "Austin", "Queimados",
        "Engenheiro Pedreira", "Japeri",
    ],
    "PARACAMBI": ["Paracambi", "Lages", "Japeri"],
    "BELFORD_ROXO": [
        "Central do Brasil", "São Cristóvão", "Maracanã", "Triagem", "Jacarezinho", "Del Castilho", "Pilares",
        "Tomás Coelho", "Cavalcanti", "Mercadão de Madureira", "Rocha Miranda", "Honório Gurgel", "Barros Filho",
        "Costa Barros", "Pavuna/São João de Meriti", "Vila Rosali", "Agostinho Porto", "Coelho da Rocha",
        "Belford Roxo",
    ],
    "SARACURUNA": [
        "Central do Brasil", "São Cristóvão", "Maracanã", "Triagem", "Manguinhos", "Bonsucesso", "Ramos", "Olaria",
        "Penha", "Penha Circular", "Brás de Pina", "Cordovil", "P. de Lucas", "Vigário Geral", "Dq. de Caxias",
        "Corte Oito", "Gramacho", "Campos Elíseos", "Jd. Primavera", "Saracuruna",
    ],
    "VILA_INHOMIRIM": [
        "Saracuruna", "Morabi", "Imbariê", "Manoel Belo", "Parada Angélica", "Piabetá", "Fragoso", "Vila Inhomirim",
    ],
    "GUAPIMIRIM": [
        "Saracuruna", "Parque Estrela", "Santa Dalila", "Suruí", "Santa Guilhermina", "Iriri", "Magé",
        "Jd. Nova Marília", "Jororó", "Citrolândia", "Parada Ideal", "Jd. Guapimirim", "Parada Modelo",
        "Parada Bananal", "Guapimirim",
    ],
}

# Grafia do mapa oficial -> grafia do OSM, so onde divergem.
ALIAS = {
    "Mangueira/Jamelão": "Mangueira / Jamelão",
    "Estação Olímpica de Engenho de Dentro": "Olímpica Engenho de Dentro",
    "Benjamin do Monte": "Benjamim do Monte",
    "Pres. Juscelino": "Presidente Juscelino",
    "P. de Lucas": "Parada de Lucas",
    "Dq. de Caxias": "Duque de Caxias",
    "Jd. Primavera": "Jardim Primavera",
    "Santa Dalila": "Parada Santa Dalila",
    "Santa Guilhermina": "Parada Santa Guilhermina",
    "Jd. Nova Marília": "Jardim Nova Marília",
    "Jd. Guapimirim": "Jardim Guapimirim",
}


def overpass(query, out_path):
    body = urllib.parse.urlencode({"data": query}).encode()
    for attempt in range(6):
        req = urllib.request.Request(OVERPASS, body, {"User-Agent": "malha-viva-seed/1.0"})
        try:
            with urllib.request.urlopen(req, timeout=300) as r:
                data = r.read()
            json.loads(data)
            out_path.write_bytes(data)
            return
        except Exception as e:  # servidor publico lotado (502): espera e tenta de novo
            print(f"tentativa {attempt + 1} falhou: {e}", file=sys.stderr)
            time.sleep(15 * (attempt + 1))
    sys.exit("Overpass indisponivel")


def fetch():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    rel_ids = sorted({r for rels in LINES.values() for r in rels if r != 1609112})
    overpass(f"[out:json][timeout:250];rel(id:{','.join(map(str, rel_ids))});out geom;", OUT_DIR / "rels_raw.json")
    rels = json.loads((OUT_DIR / "rels_raw.json").read_text(encoding="utf-8"))["elements"]
    ids = sorted({m["ref"] for r in rels for m in r["members"] if m["type"] == "node" and m["role"] == "stop"})
    overpass(f"[out:json][timeout:90];node(id:{','.join(map(str, ids))});out;", OUT_DIR / "stops_raw.json")


def metres_xy(lat0, lat, lon, lon0):
    return (lon - lon0) * 111320.0 * math.cos(math.radians(lat0)), (lat - lat0) * 111320.0


def dist(a, b):
    x, y = metres_xy((a[0] + b[0]) / 2, b[0], b[1], a[1])
    return math.hypot(x, y)


def chain(ways):
    """Encadeia os ways na ordem dada; devolve (pontos, lacunas em metros entre ways que nao se tocam)."""
    pts = [(p["lat"], p["lon"]) for p in ways[0]["geometry"]]
    if len(ways) > 1:
        nxt = [(p["lat"], p["lon"]) for p in ways[1]["geometry"]]
        if pts[0] in (nxt[0], nxt[-1]):
            pts.reverse()
    gaps = []
    for w in ways[1:]:
        g = [(p["lat"], p["lon"]) for p in w["geometry"]]
        if g[-1] == pts[-1]:
            g.reverse()
        if g[0] != pts[-1]:
            gaps.append((w["ref"], dist(pts[-1], g[0])))
        pts.extend(g if g[0] != pts[-1] else g[1:])
    return pts, gaps


def project(line, cum, lat, lon):
    """(along_m, lateral_m) do ponto sobre a polilinha."""
    best = None
    for i in range(len(line) - 1):
        ax, ay = metres_xy(lat, line[i][0], line[i][1], lon)
        bx, by = metres_xy(lat, line[i + 1][0], line[i + 1][1], lon)
        dx, dy = bx - ax, by - ay
        len2 = dx * dx + dy * dy
        t = 0.0 if len2 == 0 else max(0.0, min(1.0, (-ax * dx - ay * dy) / len2))
        lateral = math.hypot(ax + t * dx, ay + t * dy)
        if best is None or lateral < best[1]:
            best = (cum[i] + t * (cum[i + 1] - cum[i]), lateral)
    return best


def load():
    rels = {}
    nodes = {}
    for d in (OSM_DIR, OUT_DIR):
        for e in json.loads((d / "rels_raw.json" if d == OUT_DIR else d / "rel_raw.json").read_text("utf-8"))[
            "elements"
        ]:
            rels[e["id"]] = e
        for e in json.loads((d / "stops_raw.json").read_text("utf-8"))["elements"]:
            nodes[e["id"]] = e
    return rels, nodes


def line_and_stops(code, rels, nodes):
    """(tracado encadeado, lacunas, nos stop_position em ordem) do ramal, no sentido das relacoes OSM."""
    ways, stops = [], []
    for rid in LINES[code]:
        r = rels[rid]
        ways += [m for m in r["members"] if m["type"] == "way" and m["role"] == ""]
        for m in r["members"]:
            if m["type"] == "node" and m["role"] == "stop" and (not stops or stops[-1]["id"] != m["ref"]):
                stops.append(nodes[m["ref"]])
    line, gaps = chain(ways)
    return line, gaps, stops


def analyse_line(code, rels, nodes):
    """Resultado de um ramal: estacoes com km e desvio lateral, lacunas e erros."""
    line, gaps, stops = line_and_stops(code, rels, nodes)
    cum = [0.0]
    for i in range(1, len(line)):
        cum.append(cum[-1] + dist(line[i - 1], line[i]))
    names = [s["tags"]["name"] for s in stops]
    expected = [ALIAS.get(n, n) for n in EXPECTED[code]]
    errors = []
    # A relacao pode estar no sentido oposto ao do mapa (ex.: Paracambi -> Japeri): a ordem invertida tambem vale.
    if names != expected and names[::-1] != expected:
        errors.append(f"nomes divergem do mapa oficial: OSM={names} mapa={expected}")
    for ref, gap in gaps:
        errors.append(f"lacuna de {gap:.0f} m antes do way {ref}")
    stations = []
    for s in stops:
        along, lateral = project(line, cum, s["lat"], s["lon"])
        stations.append({"name": s["tags"]["name"], "osm": s["id"], "lat": s["lat"], "lon": s["lon"],
                         "km": along / 1000, "lateral": lateral})
        if lateral > MAX_STOP_OFFSET_M:
            errors.append(f"{s['tags']['name']} a {lateral:.1f} m do tracado (limite {MAX_STOP_OFFSET_M} m)")
    for a, b in zip(stations, stations[1:]):
        if b["km"] <= a["km"]:
            errors.append(f"estacoes fora de ordem no tracado: {a['name']} km {a['km']:.3f} / {b['name']} km {b['km']:.3f}")
    return {"code": code, "stations": stations, "length_km": cum[-1] / 1000, "errors": errors}


def shared_stations(results):
    """Estacoes em mais de um ramal: distancia maxima entre os nos OSM usados por cada ramal."""
    by_name = {}
    for r in results:
        for s in r["stations"]:
            by_name.setdefault(s["name"], []).append((r["code"], s))
    out = []
    for name, uses in sorted(by_name.items()):
        if len({c for c, _ in uses}) < 2:
            continue
        spread = max(dist((a["lat"], a["lon"]), (b["lat"], b["lon"])) for _, a in uses for _, b in uses)
        out.append((name, sorted({c for c, _ in uses}), len({s["osm"] for _, s in uses}), spread))
    return out


def check():
    rels, nodes = load()
    results = [analyse_line(code, rels, nodes) for code in LINES]
    failed = False
    for r in results:
        print(f"\n{r['code']}: {len(r['stations'])} estacoes, {r['length_km']:.2f} km de tracado")
        for i, s in enumerate(r["stations"], 1):
            print(f"  {i:2d} {s['name']:30s} km {s['km']:7.3f}  osm {s['osm']:<11d} fora {s['lateral']:5.1f} m")
        for e in r["errors"]:
            failed = True
            print(f"  ERRO: {e}")
    print("\nEstacoes compartilhadas (ramais, nos OSM distintos, maior distancia entre nos):")
    for name, codes, n_nodes, spread in shared_stations(results):
        print(f"  {name:30s} {','.join(codes):45s} {n_nodes} no(s)  {spread:6.1f} m")
    if failed:
        sys.exit("check falhou")
    print("\ncheck OK")
    return results


if __name__ == "__main__":
    {"fetch": fetch, "check": check}.get(sys.argv[1] if len(sys.argv) == 2 else "", lambda: sys.exit(__doc__))()
