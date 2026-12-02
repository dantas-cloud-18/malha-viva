"""Testa scripts/check_tokens.py: o contrato atual passa; divergencia ou bloco ausente falha.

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

    def assert_fails(self, edit, expected):
        result = run(self.mutated(edit))
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn(expected, result.stdout)

    def test_current_contract_matches_kotlin(self):
        result = run(TOKENS)
        self.assertEqual(result.returncode, 0, result.stdout)

    def test_new_color_roles_exist_in_both_themes(self):
        doc = json.loads(TOKENS.read_text(encoding="utf8"))["color"]
        for theme in ("light", "dark"):
            for key in ("surfaceRaised", "outline", "outlineSoft", "selected", "onSelected", "accentText", "scrim"):
                self.assertRegex(doc[theme][key], r"^#[0-9A-Fa-f]{6}$", f"{theme}.{key}")

    def test_divergent_color_fails(self):
        self.assert_fails(lambda d: d["color"]["dark"].__setitem__("outline", "#7E9A8E"), "dark.outline")

    def test_divergent_alpha_fails(self):
        self.assert_fails(lambda d: d["alpha"].__setitem__("glassBorder", 0.5), "alpha.glassBorder")

    def test_missing_alpha_block_fails(self):
        self.assert_fails(lambda d: d.pop("alpha"), "alpha: bloco ausente")

    def test_divergent_elevation_fails(self):
        self.assert_fails(lambda d: d["elevation"].__setitem__("card", 3), "elevation.card")

    def test_missing_elevation_block_fails(self):
        self.assert_fails(lambda d: d.pop("elevation"), "elevation: bloco ausente")

    def test_divergent_contrast_mode_fails(self):
        self.assert_fails(lambda d: d["contrastMode"].__setitem__("borderDp", 3), "contrastMode.borderDp")
        self.assert_fails(lambda d: d["contrastMode"].__setitem__("mutedAsText", False), "contrastMode.mutedAsText")

    def test_missing_contrast_mode_block_fails(self):
        self.assert_fails(lambda d: d.pop("contrastMode"), "contrastMode: bloco ausente")

    def test_divergent_minutes_display_fails(self):
        self.assert_fails(lambda d: d["type"]["scale"].__setitem__("minutesDisplay", [36, 38]), "minutesDisplay[0]")

    def test_missing_minutes_display_fails(self):
        self.assert_fails(lambda d: d["type"]["scale"].pop("minutesDisplay"), "minutesDisplay: ausente")

    def test_alpha_block_is_not_read_as_color(self):
        doc = json.loads(TOKENS.read_text(encoding="utf8"))
        self.assertNotIn("alpha", doc["color"])


if __name__ == "__main__":
    unittest.main()
