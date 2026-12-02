"""Falha se as cores e os alfas do Kotlin divergirem de brand/tokens.json.

Uso: python scripts/check_tokens.py <tokens.json> <MalhaVivaColors.kt>

Cores: cada `nome = Color(0xFFRRGGBB)` dos blocos claro e escuro precisa bater com `color.<tema>.<nome>`.
Alfas: o bloco `alpha` do JSON precisa bater com as constantes de `MalhaVivaAlpha` (GLASS_LIGHT etc.).
"""
import json
import re
import sys

doc = json.load(open(sys.argv[1], encoding="utf8"))
tokens = doc["color"]
kt = open(sys.argv[2], encoding="utf8").read()
blocks = {"light": kt.split("DarkMalhaVivaColors")[0], "dark": kt.split("DarkMalhaVivaColors")[1]}
bad = []
for theme, block in blocks.items():
    for key, val in tokens[theme].items():
        pairs = val.items() if isinstance(val, dict) else [(key, val)]
        for k, hexv in pairs:
            m = re.search(rf"\b{k}\s*=\s*Color\(0xFF([0-9A-Fa-f]{{6}})\)", block)
            if not m or m.group(1).upper() != hexv[1:].upper():
                bad.append(f"{theme}.{k}: json {hexv} kotlin {m.group(1) if m else 'ausente'}")

alpha = doc.get("alpha", {})
expected = {
    "GLASS_LIGHT": alpha["glass"]["light"],
    "GLASS_DARK": alpha["glass"]["dark"],
    "GLASS_BORDER": alpha["glassBorder"],
    "SCRIM_LIGHT": alpha["scrim"]["light"],
    "SCRIM_DARK": alpha["scrim"]["dark"],
} if alpha else {}
for name, want in expected.items():
    m = re.search(rf"\bconst val {name}\s*=\s*([0-9.]+)f\b", kt)
    if not m or abs(float(m.group(1)) - float(want)) > 1e-9:
        bad.append(f"alpha.{name}: json {want} kotlin {m.group(1) if m else 'ausente'}")

print("\n".join(bad) or "tokens ok")
sys.exit(1 if bad else 0)
