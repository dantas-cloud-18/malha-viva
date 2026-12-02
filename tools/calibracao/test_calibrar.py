import unittest
from pathlib import Path

import calibrar

FIX = Path(__file__).parent / "fixtures"


class CalibrarTest(unittest.TestCase):
    def setUp(self):
        self.res = calibrar.calibrar(calibrar.ler_eventos(FIX / "eventos.csv"),
                                     calibrar.ler_estacoes(FIX / "estacoes.csv"))

    def trecho(self, dia, periodo, de, para):
        return next(t for t in self.res["trechos"] if (t["dia"], t["periodo"], t["de"], t["para"]) == (dia, periodo, de, para))

    def test_pico_dia_util(self):
        t = self.trecho("dia_util", "pico", "central-do-brasil", "sao-cristovao")
        self.assertEqual((t["n"], t["mediana_s"], t["poucos_dados"]), (5, 300.0, False))

    def test_pausa_e_absurda_ignoradas(self):
        self.assertEqual(self.res["descartes"], {"incidente_no_trecho": 1, "viagem_absurda": 1})
        # 15:00Z e 16:00Z = 12h e 13h locais, fora do pico: nenhuma amostra valida
        with self.assertRaises(StopIteration):
            self.trecho("dia_util", "fora_pico", "central-do-brasil", "sao-cristovao")

    def test_sabado_poucos_dados(self):
        t = self.trecho("sabado", "fora_pico", "central-do-brasil", "sao-cristovao")
        self.assertTrue(t["poucos_dados"])
        self.assertEqual(t["mediana_s"], 360.0)

    def test_tempo_parado(self):
        e = next(x for x in self.res["estacoes"] if x["estacao"] == "sao-cristovao")
        self.assertEqual((e["n"], e["mediana_s"]), (5, 30.0))

    def test_faixas_e_percentil(self):
        self.assertEqual(calibrar.faixa(calibrar.parse_ts("2026-03-02 20:00:00+00")), ("dia_util", "pico"))  # 17h local
        self.assertEqual(calibrar.faixa(calibrar.parse_ts("2026-03-08 12:00:00+00")), ("domingo_feriado", "fora_pico"))
        self.assertAlmostEqual(calibrar.percentil([1, 2, 3, 4, 5], 0.9), 4.6)


if __name__ == "__main__":
    unittest.main()
