from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "ue5" / "tools"))

from audit_assets import build_manifest  # noqa: E402


class ScaffoldTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.manifest = build_manifest()
        cls.sources = {source["id"]: source for source in cls.manifest["sources"]}

    def test_checked_in_manifest_matches_sources(self) -> None:
        path = ROOT / "ue5" / "asset_manifest.json"
        self.assertTrue(path.is_file(), "asset_manifest.json is missing")
        expected = json.dumps(self.manifest, indent=2) + "\n"
        self.assertEqual(path.read_text(encoding="utf-8"), expected)

    def test_provisional_hero_is_stitchreaper_pcvr(self) -> None:
        hero = self.sources["stitchreaper_pcvr_v0_8"]
        self.assertEqual(hero["role"], "provisional_player_hero")
        self.assertEqual(hero["glb"]["joints"], 60)
        self.assertEqual(hero["glb"]["meshes"], 152)
        self.assertEqual(hero["glb"]["materials"], 19)
        self.assertEqual(hero["glb"]["images"], 57)
        self.assertEqual(hero["glb"]["textures"], 57)
        self.assertEqual(len(hero["glb"]["animations"]), 4)
        self.assertEqual(
            hero["sha256"],
            "20e8f0d38303f91ec030a62534b8afbb109035df89e6f321f3346d57f2ecd970",
        )

    def test_vera_is_legacy_reference_not_hero(self) -> None:
        vera = self.sources["vera_sorceress_legacy"]
        self.assertEqual(vera["role"], "legacy_reference")
        self.assertEqual(vera["glb"]["joints"], 39)
        self.assertEqual(vera["glb"]["meshes"], 514)
        self.assertEqual(vera["glb"]["materials"], 33)
        self.assertEqual(vera["glb"]["images"], 0)
        self.assertIn("No cloth", " ".join(vera["notes"]))

    def test_project_descriptor_is_source_only(self) -> None:
        data = json.loads((ROOT / "ue5" / "StitchReaperOS.uproject").read_text(encoding="utf-8"))
        self.assertEqual(data["Modules"], [])
        self.assertEqual(data["EngineAssociation"], "")
        self.assertIn(
            "PythonScriptPlugin",
            [plugin["Name"] for plugin in data["Plugins"]],
        )

    def test_no_compiled_unreal_artifacts_are_committed(self) -> None:
        patterns = ("*.uasset", "*.umap", "*.dll", "*.so", "*.exe")
        found = []
        for pattern in patterns:
            found.extend(str(path.relative_to(ROOT)) for path in (ROOT / "ue5").rglob(pattern))
        self.assertEqual(found, [], f"compiled/editor artifacts must not be scaffold inputs: {found}")
        self.assertFalse((ROOT / "ue5" / "Binaries").exists())
        self.assertFalse((ROOT / "ue5" / "Intermediate").exists())

    def test_python_tools_compile(self) -> None:
        for name in (
            "audit_assets.py",
            "audit_vera.py",
            "blender_cleanup_stitchreaper.py",
            "ue_import_stitchreaper.py",
        ):
            path = ROOT / "ue5" / "tools" / name
            compile(path.read_text(encoding="utf-8"), str(path), "exec")

    def test_backend_and_godot_reference_are_present(self) -> None:
        for path in (
            "stitchreaperos",
            "qaz_academy",
            "vera_bishop",
            "applications/approved/godot-session/APP.md",
            "vera_bishop/limbs/godot_project",
        ):
            self.assertTrue((ROOT / path).exists(), f"preserved path is missing: {path}")

    def test_decision_records_unverified_conditions_and_fallback(self) -> None:
        text = (ROOT / "ue5" / "DECISION.md").read_text(encoding="utf-8")
        for phrase in (
            "Unverified conditions",
            "Fallback",
            "Godot",
            "StitchReaper PCVR",
            "No Unreal Engine 5",
        ):
            self.assertIn(phrase, text)

    def test_vertical_slice_is_pc_first_and_measured(self) -> None:
        text = (ROOT / "ue5" / "VERTICAL_SLICE.md").read_text(encoding="utf-8")
        for phrase in (
            "PC-first",
            "Gate 4",
            "Frame time recorded",
            "No cloth",
            "Out of scope",
        ):
            self.assertIn(phrase, text)


if __name__ == "__main__":
    unittest.main()
