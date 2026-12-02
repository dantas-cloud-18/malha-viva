"""Testa scripts/check_tokens.py: o contrato atual passa; cor ou alfa divergente falha.

Uso: python3 scripts/test_check_tokens.py
"""
import json
import pathlib
import subprocess
import sys
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
SCRIPT = ROOT / "scripts" / "check_tokens.py"
TOKENS = ROOT / "contracts" / "brand-tokens.json"
KOTLIN = ROOT / "android/core/designsystem/src/main/kotlin/br/malhaviva/core/designsystem/MalhaVivaColors.kt"


def run(tokens_path, kotlin_path=KOTLIN):
    return subprocess.run(
        [sys.executable, str(SCRIPT), str(tokens_path), str(kotlin_path)], capture_output=True, text=True
    )


class CheckTokensTest(unittest.TestCase):
    def mutated(self, edit):
        doc = json.loads(TOKENS.read_text(encoding="utf8"))
        edit(doc)
        tmp = tempfile.NamedTemporaryFile("w", suffix=".json", delete=False, encoding="utf8")
        json.dump(doc, tmp)
        tmp.close()
        return pathlib.Path(tmp.name)

    def test_current_contract_matches_kotlin(self):
        result = run(TOKENS)
        self.assertEqual(result.returncode, 0, result.stdout)

    def test_new_color_roles_exist_in_both_themes(self):
        doc = json.loads(TOKENS.read_text(encoding="utf8"))["color"]
        for theme in ("light", "dark"):
            for key in ("surfaceRaised", "outline", "outlineSoft", "selected", "onSelected", "accentText", "scrim"):
                self.assertRegex(doc[theme][key], r"^#[0-9A-Fa-f]{6}$", f"{theme}.{key}")

    def test_divergent_color_fails(self):
        path = self.mutated(lambda d: d["color"]["dark"].__setitem__("outline", "#7E9A8E"))
        result = run(path)
        self.assertEqual(result.returncode, 1)
        self.assertIn("dark.outline", result.stdout)

    def test_divergent_alpha_fails(self):
        path = self.mutated(lambda d: d["alpha"].__setitem__("glassBorder", 0.5))
        result = run(path)
        self.assertEqual(result.returncode, 1)
        self.assertIn("alpha.GLASS_BORDER", result.stdout)

    def test_alpha_block_is_not_read_as_color(self):
        doc = json.loads(TOKENS.read_text(encoding="utf8"))
        self.assertNotIn("alpha", doc["color"])


if __name__ == "__main__":
    unittest.main()
