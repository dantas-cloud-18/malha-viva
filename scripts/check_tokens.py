"""Falha se as cores, os alfas e as constantes do Kotlin divergirem de brand/tokens.json.

Uso: python scripts/check_tokens.py <tokens.json> <MalhaVivaColors.kt>

Cores: cada `nome = Color(0xFFRRGGBB)` dos blocos claro e escuro precisa bater com `color.<tema>.<nome>`.
Alfas: o bloco `alpha` (obrigatorio) precisa bater com `MalhaVivaAlpha` em MalhaVivaColors.kt.
Elevacao, modo de contraste e minutesDisplay (blocos obrigatorios) precisam bater com as constantes de
MalhaVivaTokens.kt, que fica ao lado de MalhaVivaColors.kt.
"""
import json
import os
import re
import sys

doc = json.load(open(sys.argv[1], encoding="utf8"))
kt_path = sys.argv[2]
kt = open(kt_path, encoding="utf8").read()
tokens_path = os.path.join(os.path.dirname(kt_path), "MalhaVivaTokens.kt")
tokens_kt = open(tokens_path, encoding="utf8").read() if os.path.exists(tokens_path) else ""
bad = []

colors = doc.get("color")
if not colors:
    bad.append("color: bloco ausente no json")
    colors = {"light": {}, "dark": {}}
blocks = {"light": kt.split("DarkMalhaVivaColors")[0], "dark": kt.split("DarkMalhaVivaColors")[1]}
for theme, block in blocks.items():
    for key, val in colors[theme].items():
        pairs = val.items() if isinstance(val, dict) else [(key, val)]
        for k, hexv in pairs:
            m = re.search(rf"\b{k}\s*=\s*Color\(0xFF([0-9A-Fa-f]{{6}})\)", block)
            if not m or m.group(1).upper() != hexv[1:].upper():
                bad.append(f"{theme}.{k}: json {hexv} kotlin {m.group(1) if m else 'ausente'}")


def number(src, name, kind):
    pattern = rf"\bconst val {name}\s*=\s*([0-9.]+)f?\b" if kind == "num" else rf"\bconst val {name}\s*=\s*(true|false)\b"
    m = re.search(pattern, src)
    return m.group(1) if m else None


def expect(label, src, name, want, kind="num"):
    got = number(src, name, kind)
    if got is None:
        bad.append(f"{label}: constante {name} ausente no kotlin")
    elif kind == "num" and abs(float(got) - float(want)) > 1e-9:
        bad.append(f"{label}: json {want} kotlin {got}")
    elif kind == "bool" and (got == "true") != bool(want):
        bad.append(f"{label}: json {want} kotlin {got}")


def block(name):
    value = doc.get(name)
    if value is None:
        bad.append(f"{name}: bloco ausente no json")
    return value or {}


alpha = block("alpha")
if alpha:
    expect("alpha.glass.light", kt, "GLASS_LIGHT", alpha["glass"]["light"])
    expect("alpha.glass.dark", kt, "GLASS_DARK", alpha["glass"]["dark"])
    expect("alpha.glassBorder", kt, "GLASS_BORDER", alpha["glassBorder"])
    expect("alpha.scrim.light", kt, "SCRIM_LIGHT", alpha["scrim"]["light"])
    expect("alpha.scrim.dark", kt, "SCRIM_DARK", alpha["scrim"]["dark"])

elevation = block("elevation")
if elevation:
    expect("elevation.card", tokens_kt, "CARD_DP", elevation["card"])
    expect("elevation.panel", tokens_kt, "PANEL_DP", elevation["panel"])

contrast = block("contrastMode")
if contrast:
    expect("contrastMode.glassAlpha", tokens_kt, "GLASS_ALPHA", contrast["glassAlpha"])
    expect("contrastMode.borderDp", tokens_kt, "BORDER_DP", contrast["borderDp"])
    expect("contrastMode.mutedAsText", tokens_kt, "MUTED_AS_TEXT", contrast["mutedAsText"], kind="bool")

minutes = (doc.get("type", {}).get("scale", {}) or {}).get("minutesDisplay")
if minutes is None:
    bad.append("type.scale.minutesDisplay: ausente no json")
else:
    expect("type.scale.minutesDisplay[0]", tokens_kt, "SIZE_SP", minutes[0])
    expect("type.scale.minutesDisplay[1]", tokens_kt, "LINE_SP", minutes[1])

print("\n".join(bad) or "tokens ok")
sys.exit(1 if bad else 0)
