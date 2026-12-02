#!/usr/bin/env python3
"""Calibra tempos de viagem por trecho e tempo parado por estacao a partir de train_events.

Uso: python calibrar.py eventos.csv [--estacoes estacoes.csv] [--saida DIR] [--min-amostras 3]
"""
import argparse
import csv
import json
import statistics
import sys
from collections import defaultdict
from datetime import date, datetime, timedelta, timezone
from pathlib import Path

try:
    from zoneinfo import ZoneInfo
    TZ = ZoneInfo("America/Sao_Paulo")
except Exception:  # shortcut: sem tzdata usa UTC-3 fixo (sem horario de verao desde 2019); dados anteriores podem errar 1h
    TZ = timezone(timedelta(hours=-3))

VERSAO = 1
VIAGEM_MIN_S, VIAGEM_MAX_S = 20, 40 * 60   # fora disso e amostra absurda
PARADO_MIN_S, PARADO_MAX_S = 3, 15 * 60
PICOS = ((6, 9), (17, 20))


def parse_ts(txt):
    t = txt.strip().replace("Z", "+00:00")
    # psql exporta o fuso como "+00" (sem minutos)
    if len(t) > 3 and t[-3] in "+-" and t[-2:].isdigit() and ":" not in t[-3:]:
        t += ":00"
    d = datetime.fromisoformat(t)
    if d.tzinfo is None:
        d = d.replace(tzinfo=timezone.utc)
    return d.astimezone(TZ)


def faixa(d, feriados=frozenset()):
    if d.weekday() == 6 or d.date() in feriados:
        return "domingo_feriado", "fora_pico"
    if d.weekday() == 5:
        return "sabado", "fora_pico"
    pico = any(a <= d.hour < b for a, b in PICOS)
    return "dia_util", "pico" if pico else "fora_pico"


def percentil(valores, p):
    v = sorted(valores)
    k = (len(v) - 1) * p
    lo = int(k)
    hi = min(lo + 1, len(v) - 1)
    return v[lo] + (v[hi] - v[lo]) * (k - lo)


def ler_eventos(caminho):
    with open(caminho, newline="", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            yield {
                "train": r["train_id"], "dir": r["direction"], "tipo": r["event_type"],
                "est": (r.get("station_id") or "").strip(), "t": parse_ts(r["occurred_at"]),
            }


def ler_estacoes(caminho):
    with open(caminho, newline="", encoding="utf-8") as f:
        return {r["station_id"]: {"seq": int(r["seq_order"]), "km": r.get("km"), "nome": r.get("name")}
                for r in csv.DictReader(f)}


def extrair_amostras(eventos, estacoes=None, feriados=frozenset()):
    """Retorna (viagens, paradas, descartes). Chaves: (direcao, dia, periodo, ...)."""
    viagens, paradas = defaultdict(list), defaultdict(list)
    descartes = defaultdict(int)
    por_trem = defaultdict(list)
    for e in eventos:
        por_trem[(e["train"], e["dir"])].append(e)
    for (_, direcao), evs in por_trem.items():
        evs.sort(key=lambda e: e["t"])
        for a, b in zip(evs, evs[1:]):
            if a["tipo"] == "STATION_DEPARTURE" and b["tipo"] == "STATION_ARRIVAL":
                dt = (b["t"] - a["t"]).total_seconds()
                if estacoes and not (a["est"] in estacoes and b["est"] in estacoes
                                     and abs(estacoes[a["est"]]["seq"] - estacoes[b["est"]]["seq"]) == 1):
                    descartes["trecho_nao_adjacente"] += 1
                elif not VIAGEM_MIN_S <= dt <= VIAGEM_MAX_S:
                    descartes["viagem_absurda"] += 1
                else:
                    viagens[(direcao, *faixa(a["t"], feriados), a["est"], b["est"])].append(dt)
            elif a["tipo"] == "STATION_DEPARTURE" and b["tipo"] == "PAUSE_START":
                descartes["incidente_no_trecho"] += 1
            elif a["tipo"] == "STATION_ARRIVAL" and b["tipo"] == "STATION_DEPARTURE" and a["est"] == b["est"]:
                dt = (b["t"] - a["t"]).total_seconds()
                if not PARADO_MIN_S <= dt <= PARADO_MAX_S:
                    descartes["parada_absurda"] += 1
                else:
                    paradas[(direcao, *faixa(a["t"], feriados), a["est"])].append(dt)
            elif a["tipo"] == "STATION_ARRIVAL" and b["tipo"] == "PAUSE_START":
                descartes["incidente_na_estacao"] += 1
    return viagens, paradas, descartes


def resumo(chave, nomes, valores, min_n):
    d = dict(zip(nomes, chave))
    d.update(n=len(valores), mediana_s=round(statistics.median(valores), 1),
             p90_s=round(percentil(valores, 0.9), 1), poucos_dados=len(valores) < min_n)
    return d


def calibrar(eventos, estacoes=None, min_n=3, feriados=frozenset(), direcao=None):
    eventos = [e for e in eventos if direcao in (None, e["dir"])]
    viagens, paradas, descartes = extrair_amostras(eventos, estacoes, feriados)
    trechos = [resumo(k, ("direcao", "dia", "periodo", "de", "para"), v, min_n) for k, v in sorted(viagens.items())]
    est = [resumo(k, ("direcao", "dia", "periodo", "estacao"), v, min_n) for k, v in sorted(paradas.items())]
    for e in est:
        e["parado_s"] = e["mediana_s"]  # nome que o backend le (SegmentTimes.kt)
    return {
        "versao": VERSAO,
        "gerado_em": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "fuso": "America/Sao_Paulo",
        "direcao": direcao or "todas",
        "min_amostras": min_n,
        "trechos": trechos,
        "estacoes": est,
        "descartes": dict(descartes),
    }


def relatorio(res):
    def linha(itens, rotulo):
        ok = [i for i in itens if not i["poucos_dados"]]
        return f"- {rotulo}: {len(itens)} combinacoes, {len(ok)} com dados suficientes, {len(itens) - len(ok)} poucos_dados"
    out = ["# Relatorio de calibracao", "", f"Gerado em {res['gerado_em']} (minimo {res['min_amostras']} amostras).", "",
           linha(res["trechos"], "Trechos"), linha(res["estacoes"], "Estacoes")]
    if res["descartes"]:
        out += ["", "Descartes:"] + [f"- {k}: {v}" for k, v in sorted(res["descartes"].items())]
    ok = sorted((t for t in res["trechos"] if not t["poucos_dados"]), key=lambda t: -t["p90_s"] / max(t["mediana_s"], 1))[:5]
    if ok:
        out += ["", "Trechos mais irregulares (p90/mediana):"]
        out += [f"- {t['direcao']} {t['dia']}/{t['periodo']} {t['de']}->{t['para']}: mediana {t['mediana_s']}s, p90 {t['p90_s']}s (n={t['n']})" for t in ok]
    return "\n".join(out) + "\n"


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("eventos")
    p.add_argument("--estacoes")
    p.add_argument("--feriados", help="arquivo com uma data YYYY-MM-DD por linha")
    p.add_argument("--direcao")
    p.add_argument("--saida", default=".")
    p.add_argument("--min-amostras", type=int, default=3)
    a = p.parse_args(argv)
    estacoes = ler_estacoes(a.estacoes) if a.estacoes else None
    feriados = frozenset(date.fromisoformat(l.strip()) for l in Path(a.feriados).read_text().splitlines() if l.strip()) if a.feriados else frozenset()
    res = calibrar(ler_eventos(a.eventos), estacoes, a.min_amostras, feriados, a.direcao)
    out = Path(a.saida)
    out.mkdir(parents=True, exist_ok=True)
    (out / "segment_times.json").write_text(json.dumps(res, ensure_ascii=False, indent=2), encoding="utf-8")
    (out / "relatorio.md").write_text(relatorio(res), encoding="utf-8")
    print(f"{len(res['trechos'])} trechos, {len(res['estacoes'])} estacoes -> {out}")


if __name__ == "__main__":
    sys.exit(main())
