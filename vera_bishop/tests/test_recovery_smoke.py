"""The recovered core: it imports, it computes, and the gaps stay named.

These tests defend the property that matters more than a green runner: the
recovery is not allowed to become a stub. `core.cognition.*` must stay absent
(eleven modules were never recovered), module 102 must stay excluded, and every
blocked import must be declared in the gap table rather than silently skipped.
"""
from __future__ import annotations

import importlib
import unittest

from vera_bishop.tools import recovery_smoke as smoke


class TestRecoveredFilesAreUntouched(unittest.TestCase):
    def test_every_recovered_file_matches_its_recorded_sha256(self):
        report = smoke.build()
        self.assertTrue(report["files"]["unedited"], report["files"])
        self.assertEqual(report["files"]["checked"], 11)
        self.assertEqual(report["files"]["mismatched"], [])

    def test_module_102_is_still_marked_truncated(self):
        provenance = smoke.json.loads(smoke.PROVENANCE.read_text(encoding="utf-8"))
        truncated = {m["module"] for m in provenance["modules"] if m["truncated"]}
        self.assertEqual(truncated, {102})
        self.assertEqual(smoke.TRUNCATED, 102)


class TestWhatImports(unittest.TestCase):
    def setUp(self):
        self.report = smoke.build()

    def test_nine_modules_import_with_their_public_names(self):
        self.assertEqual(self.report["imported"], 9, self.report["imported_modules"])
        self.assertEqual(self.report["blocked"], ["core.learning.consolidation"])
        self.assertEqual(self.report["excluded"], ["core.learning.experience"])

    def test_consolidation_is_blocked_by_the_truncated_module_not_skipped(self):
        detail = self.report["imports"]["core.learning.consolidation"]["detail"]
        self.assertIn("SyntaxError", detail)
        self.assertIn("core.learning.experience", self.report["gaps"])
        self.assertIn(
            "core.learning.consolidation",
            self.report["gaps"]["core.learning.experience"]["blocks"],
        )

    def test_every_blocked_import_is_declared(self):
        declared = set(self.report["gaps"]) | {
            m for gap in self.report["gaps"].values() for m in gap.get("blocks", [])
        }
        for name in self.report["blocked"]:
            self.assertIn(name, declared, f"{name} blocked without a declared gap")

    def test_the_absent_cognition_modules_were_not_stubbed(self):
        """A stub here would turn module 099 green while hiding the loss."""
        with smoke._importable():
            for name in ("core.cognition.attention", "core.cognition.causal",
                         "core.cognition.concepts"):
                with self.assertRaises(ModuleNotFoundError):
                    importlib.import_module(name)

    def test_twelve_gaps_are_declared(self):
        self.assertEqual(len(self.report["gaps"]), 12)
        self.assertIn("core.cognition.causal", self.report["gaps"])
        self.assertEqual(self.report["gaps"]["core.cognition.causal"]["module"], 70)


class TestWhatComputes(unittest.TestCase):
    def setUp(self):
        self.behaviour = smoke.build()["behaviour"]

    def test_the_coordinator_accepts_and_moves_the_target(self):
        coord = self.behaviour["coordinator"]
        self.assertEqual(coord["status"], "ACCEPTED")
        self.assertEqual(coord["applied_weight"], 0.04)  # 0.8 * 0.5 * 0.1
        self.assertEqual(coord["target_value"], 0.04)
        self.assertEqual(coord["records"], 1)

    def test_the_coordinators_weight_drives_reinforcement(self):
        reinf = self.behaviour["reinforcement"]
        self.assertEqual(reinf["net_value"], 0.004)  # 0.04 * 1.0 * 0.1
        self.assertEqual(reinf["signal_count"], 1)
        self.assertEqual(reinf["polarity"], "NEUTRAL")  # below the 0.10 threshold

    def test_polarity_is_reachable_in_both_directions(self):
        thresholds = self.behaviour["reinforcement"]["thresholds"]
        self.assertEqual(thresholds["fire"], {"net": 0.19, "polarity": "POSITIVE"})
        self.assertEqual(thresholds["ice"], {"net": -0.19, "polarity": "NEGATIVE"})

    def test_the_other_modules_compute_their_documented_values(self):
        self.assertEqual(self.behaviour["adaptation"]["value"], 0.025)
        self.assertEqual(self.behaviour["association"]["evidence"], 1)
        self.assertEqual(self.behaviour["contradictions"]["status"], "OPEN")
        self.assertEqual(self.behaviour["entity_identity"]["entity_id"], "person:tom")
        self.assertTrue(self.behaviour["checkpoints"]["roundtrip"])

    def test_no_assertion_failures(self):
        report = smoke.build()
        self.assertEqual(report["assertion_failures"], [])
        self.assertTrue(report["ok"])


class TestModule099IsReportedNotFixed(unittest.TestCase):
    def test_counts_are_the_real_ones(self):
        summary = smoke.build()["behaviour"]["module_099"]
        self.assertEqual(summary["total"], 17)
        self.assertEqual(summary["passed"], 0)
        self.assertEqual(summary["failed"], 17)
        self.assertFalse(summary["success"])
        self.assertIn("ModuleNotFoundError", summary["failures"])

    def test_the_recovered_test_file_is_not_edited_to_pass(self):
        source = (smoke.RECOVERED / "tests/cognition/test_cognitive_integration.py").read_text(
            encoding="utf-8")
        self.assertIn('COGNITIVE_MODULES = (', source)
        self.assertIn('"core.cognition.attention"', source)
        # An edited-to-pass test would have lost or weakened its assertions.
        self.assertGreaterEqual(source.count("raise AssertionError"), 8)
        self.assertIn("self.record(\n                    f\"import:{module_name}\",\n                    False,", source)


class TestDeterminism(unittest.TestCase):
    def test_two_builds_render_identically(self):
        first = smoke.render(smoke.build())
        second = smoke.render(smoke.build())
        self.assertEqual(first, second)

    def test_check_mode_agrees_with_the_written_report(self):
        self.assertEqual(smoke.main(["--check"]), 0)


if __name__ == "__main__":
    unittest.main()
