"""Teste de geometria dos ramais SuperVia baixados do OSM (scripts/osm_supervia.py), sem rede e sem banco.

Uso: python3 scripts/test_osm_supervia.py
"""
import copy
import importlib.util
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
_spec = importlib.util.spec_from_file_location("osm_supervia", ROOT / "scripts" / "osm_supervia.py")
osm = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(osm)

EXPECTED_COUNTS = {
    "DEODORO": 19,
    "SANTA_CRUZ": 23,
    "JAPERI": 20,
    "PARACAMBI": 3,
    "BELFORD_ROXO": 19,
    "SARACURUNA": 20,
    "VILA_INHOMIRIM": 8,
    "GUAPIMIRIM": 15,
}


class OsmSuperviaGeometryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.rels, cls.nodes = osm.load()
        cls.results = {code: osm.analyse_line(code, cls.rels, cls.nodes) for code in osm.LINES}

    def test_every_line_passes_geometry_and_official_map(self):
        for code, r in self.results.items():
            with self.subTest(code=code):
                self.assertEqual([], r["errors"])
                self.assertEqual(EXPECTED_COUNTS[code], len(r["stations"]))

    def test_stations_lie_on_track_and_advance(self):
        for code, r in self.results.items():
            kms = [s["km"] for s in r["stations"]]
            with self.subTest(code=code):
                self.assertTrue(all(s["lateral"] <= osm.MAX_STOP_OFFSET_M for s in r["stations"]))
                self.assertTrue(all(b > a for a, b in zip(kms, kms[1:])), kms)

    def test_santa_cruz_matches_v11_names(self):
        """A relacao 1609112 e a mesma fonte da V11: nomes iguais aos 23 gravados no banco."""
        v11 = (ROOT / "backend/src/main/resources/db/migration/V11__ramal_santa_cruz_network.sql").read_text("utf-8")
        for s in self.results["SANTA_CRUZ"]["stations"]:
            self.assertIn("'" + s["name"].replace("'", "''") + "'", v11)

    def test_displaced_stop_is_rejected(self):
        """Uma estacao deslocada ~100 m do tracado tem de falhar (protege a regra de parada e o C3-E)."""
        nodes = copy.deepcopy(self.nodes)
        stop = next(m["ref"] for m in self.rels[1609111]["members"] if m["role"] == "stop" and m["type"] == "node")
        nodes[stop]["lat"] += 0.0009  # ~100 m para o norte
        errors = osm.analyse_line("DEODORO", self.rels, nodes)["errors"]
        self.assertTrue(any("do tracado" in e for e in errors), errors)

    def test_shared_stations_are_reported_with_spread(self):
        shared = {name: spread for name, _, _, spread in osm.shared_stations(list(self.results.values()))}
        self.assertIn("Central do Brasil", shared)
        self.assertIn("Saracuruna", shared)
        # Registro do dado: nos distintos da mesma estacao chegam a >40 m (raio da plataforma da V11).
        self.assertGreater(max(shared.values()), 40)


if __name__ == "__main__":
    unittest.main()
