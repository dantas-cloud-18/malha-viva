"""Teste do gerador da migracao multi-ramal (scripts/seed_supervia_ramais.py), sem rede e sem banco.

Uso: python3 scripts/test_seed_supervia_ramais.py
"""
import importlib.util
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
_spec = importlib.util.spec_from_file_location("seed_supervia_ramais", ROOT / "scripts" / "seed_supervia_ramais.py")
gen = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(gen)

SHARED = {
    "central-do-brasil", "sao-cristovao", "maracana", "silva-freire", "olimpica-engenho-de-dentro", "madureira",
    "deodoro", "triagem", "japeri", "saracuruna",
}


class SeedSuperviaRamaisTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.sql, cls.report, cls.physical = gen.render()
        cls.santa_cruz = gen.santa_cruz_stations()

    def test_committed_migration_is_exactly_the_generated_one(self):
        self.assertEqual(self.sql, gen.MIGRATION.read_text(encoding="utf-8"), "V16 editada a mao? regenere")

    def test_migration_never_touches_santa_cruz_rows(self):
        lines = [line.strip() for line in self.sql.splitlines()]
        for stmt in ("UPDATE ", "DELETE ", "DROP TABLE", "DROP COLUMN", "TRUNCATE"):
            self.assertFalse([line for line in lines if line.startswith(stmt)], stmt)
        for sid in self.santa_cruz:
            self.assertFalse(f"INSERT INTO stations (station_id, name, platform) VALUES ('{sid}'" in self.sql, sid)

    def test_km_starts_at_zero_and_increases(self):
        for corridor, st in self.report:
            with self.subTest(corridor=corridor):
                km = [s["km"] for s in st]
                self.assertEqual(0.0, km[0])
                self.assertTrue(all(b > a for a, b in zip(km, km[1:])), km)

    def test_shared_stations_reuse_one_id_and_santa_cruz_ids(self):
        uses = {}
        for corridor, st in self.report:
            for s in st:
                uses.setdefault(s["id"], set()).add(corridor)
        for sid in self.santa_cruz:
            uses.setdefault(sid, set()).add("RAMAL_SANTA_CRUZ")
        self.assertEqual(SHARED, {sid for sid, c in uses.items() if len(c) > 1})
        self.assertEqual(104, self.physical)
        self.assertEqual(len(uses), self.physical)

    def test_branch_services_start_at_the_connection(self):
        first = {corridor: st[0]["id"] for corridor, st in self.report}
        self.assertEqual("japeri", first["RAMAL_PARACAMBI"])
        self.assertEqual("saracuruna", first["RAMAL_VILA_INHOMIRIM"])
        self.assertEqual("saracuruna", first["RAMAL_GUAPIMIRIM"])
        for c in ("RAMAL_DEODORO", "RAMAL_JAPERI", "RAMAL_BELFORD_ROXO", "RAMAL_SARACURUNA"):
            self.assertEqual("central-do-brasil", first[c])

    def test_new_segment_ids_are_prefixed_and_unique(self):
        ids = [line.split("VALUES ('", 1)[1].split("'", 1)[0]
               for line in self.sql.splitlines() if line.startswith("INSERT INTO track_segments")]
        self.assertEqual(sum(len(st) - 1 for _, st in self.report), len(ids))
        self.assertEqual(len(ids), len(set(ids)))
        self.assertTrue(all(":" in i for i in ids), ids)


if __name__ == "__main__":
    unittest.main()
