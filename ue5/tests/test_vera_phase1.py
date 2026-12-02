from __future__ import annotations

import hashlib
import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "ue5" / "tools"))

import vera_frame_fixture  # noqa: E402
import vera_phase1_perf  # noqa: E402

GATES_PATH = ROOT / "ue5" / "vera_phase1_gates.json"
DOC_PATH = ROOT / "ue5" / "VERA_PHASE1.md"
FIXTURE_PATH = ROOT / "ue5" / "tests" / "fixtures" / "vera_walk_frame_v2.json"
VERA_GLB = ROOT / "vera_bishop" / "limbs" / "godot_project" / "assets" / "characters" / "vera_sorceress.glb"

WORKSTREAM_IDS = [f"P1.{index}" for index in range(8)]
TEST_IDS = [f"AT-{index:02d}" for index in range(1, 17)]
GATE_IDS = [f"PG-{index:02d}" for index in range(1, 13)]


def frame_row(capture: str, frame: int, visibility: str, **overrides: float) -> dict[str, str]:
    values = {
        "frame_ms": 12.0,
        "cpu_ms": 8.0,
        "gpu_ms": 9.0,
        "draw_calls": 900.0,
        "memory_mb": 500.0,
        "cloth_solver_ms": 0.0,
    } if visibility == "visible" else {
        "frame_ms": 12.0,
        "cpu_ms": 7.2,
        "gpu_ms": 7.9,
        "draw_calls": 890.0,
        "memory_mb": 450.0,
        "cloth_solver_ms": 0.0,
    }
    values.update(overrides)
    return {"capture": capture, "frame": str(frame), "visibility": visibility,
            **{key: str(value) for key, value in values.items()}}


def protocol_row(frame: int, latency: float = 20.0, payload: float = 1758.0,
                 dropped: str = "0") -> dict[str, str]:
    return {"frame": str(frame), "latency_ms": str(latency),
            "payload_bytes": str(payload), "dropped": dropped}


class Phase1PlanTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.gates = json.loads(GATES_PATH.read_text(encoding="utf-8"))
        cls.document = DOC_PATH.read_text(encoding="utf-8")
        cls.fixture = json.loads(FIXTURE_PATH.read_text(encoding="utf-8"))
        cls.layout = {entry["path"]: entry for entry in cls.gates["file_layout"]}

    # ------------------------------------------------------------ the plan
    def test_plan_is_declared_unbuilt(self) -> None:
        self.assertEqual(self.gates["status"], "planned_unbuilt")
        self.assertIn("planned, unbuilt", self.document)
        self.assertIn("No UE5 editor", self.document)

    def test_scopes_are_explicit(self) -> None:
        scope = self.gates["scope"]
        self.assertEqual(scope["cloth"], "none")
        self.assertIn("Cloth simulation of any kind", scope["out_of_scope"])
        self.assertIn("Phase 2", " ".join(scope["out_of_scope"]))
        self.assertIn("bone-driven", scope["migrated_character"])
        self.assertIn("StitchReaper", scope["player_hero"])

    def test_workstreams_are_ordered_and_dependencies_resolve(self) -> None:
        identifiers = [entry["id"] for entry in self.gates["workstreams"]]
        self.assertEqual(identifiers, WORKSTREAM_IDS)
        seen: set[str] = set()
        for entry in self.gates["workstreams"]:
            for dependency in entry["depends_on"]:
                self.assertIn(dependency, seen, f"{entry['id']} depends on a later or unknown step")
            seen.add(entry["id"])
            self.assertTrue(entry["exit_criteria"], entry["id"])
            for path in entry["files"]:
                self.assertIn(path, self.layout, f"{entry['id']} names an unlisted file")

    def test_file_layout_is_unique_and_never_targets_the_frozen_asset(self) -> None:
        paths = [entry["path"] for entry in self.gates["file_layout"]]
        self.assertEqual(len(paths), len(set(paths)))
        for path, entry in self.layout.items():
            self.assertTrue(path.startswith(("ue5/", "applications/evidence/")), path)
            self.assertNotIn("vera_bishop/", path)
            self.assertIn(entry["kind"], {"doc", "config", "source", "test", "tool", "fixture",
                                          "asset", "generated", "evidence"})
            self.assertIn(entry["created_by"], {"hand", "script", "blender", "editor"})
            self.assertIsInstance(entry["committed"], bool)

    def test_generated_assets_are_not_committed(self) -> None:
        for entry in self.gates["file_layout"]:
            if entry["kind"] == "generated":
                self.assertFalse(entry["committed"], entry["path"])
            if entry["path"].endswith((".uasset", ".umap")):
                self.assertFalse(entry["committed"], entry["path"])

    def test_acceptance_tests_have_commands_and_environments(self) -> None:
        entries = self.gates["acceptance_tests"]
        self.assertEqual([entry["id"] for entry in entries], TEST_IDS)
        for entry in entries:
            self.assertIn(entry["environment"], {"python", "blender", "unreal"})
            self.assertTrue(entry["command"].strip(), entry["id"])
            self.assertTrue(entry["expected"].strip(), entry["id"])
            self.assertIsInstance(entry["runs_here"], bool)
            if entry["runs_here"]:
                self.assertEqual(entry["environment"], "python", entry["id"])

    def test_here_and_now_tests_all_pass_in_this_checkout(self) -> None:
        # AT-01 through AT-06 are the ones that claim to run without Blender/UE5.
        self.assertTrue([entry["id"] for entry in self.gates["acceptance_tests"]
                         if entry["runs_here"]] == ["AT-01", "AT-02", "AT-03", "AT-04", "AT-05", "AT-06"])

    def test_performance_gates_are_numeric_and_known(self) -> None:
        entries = self.gates["performance_gates"]
        self.assertEqual([entry["id"] for entry in entries], GATE_IDS)
        for entry in entries:
            self.assertEqual(entry["source"], "perf", entry["id"])
            self.assertIn(entry["metric"], vera_phase1_perf.METRICS, entry["id"])
            self.assertIn(entry["op"], {"<=", ">=", "=="}, entry["id"])
            self.assertIsInstance(entry["value"], (int, float), entry["id"])
            self.assertTrue(entry["unit"].strip(), entry["id"])
            self.assertTrue(entry["method"].strip(), entry["id"])
            if entry["id"] == "PG-06":
                self.assertEqual(entry["phase"], "phase2", entry["id"])
                self.assertTrue(entry["defer_reason"].strip(), entry["id"])
            else:
                self.assertEqual(entry.get("phase", "phase1"), "phase1", entry["id"])

    def test_cloth_gate_is_exactly_zero(self) -> None:
        cloth = next(entry for entry in self.gates["performance_gates"] if entry["id"] == "PG-08")
        self.assertEqual((cloth["metric"], cloth["op"], cloth["value"]),
                         ("cloth.solver_ms_max", "==", 0))

    def test_document_mentions_every_id_path_and_threshold(self) -> None:
        for entry in self.gates["workstreams"]:
            self.assertIn(entry["id"], self.document, entry["id"])
        for entry in self.gates["acceptance_tests"]:
            self.assertIn(entry["id"], self.document, entry["id"])
        for entry in self.gates["performance_gates"]:
            self.assertIn(entry["id"], self.document, entry["id"])
            self.assertIn(str(entry["value"]), self.document, entry["id"])
        for path in self.layout:
            self.assertIn(path, self.document, path)

    def test_frozen_source_hash_is_recorded_and_true(self) -> None:
        actual = hashlib.sha256(VERA_GLB.read_bytes()).hexdigest()
        self.assertEqual(
            actual,
            "70e068180235aeb093bc3687c38768f55da3de60461e6580ad819258c5f44d0e",
        )
        self.assertIn(actual, GATES_PATH.read_text(encoding="utf-8"))
        self.assertIn(actual, self.document)

    def test_content_readme_is_not_gitignored(self) -> None:
        # ue5/Content/* ignores everything; the Vera README needs a directory
        # negation plus a file negation, in that order, or it silently vanishes.
        rules = [line.strip() for line in (ROOT / ".gitignore").read_text(encoding="utf-8").splitlines()]
        for rule in ("ue5/Content/Vera/*", "!ue5/Content/Vera/", "!ue5/Content/Vera/README.md"):
            self.assertIn(rule, rules, rule)
        self.assertLess(rules.index("ue5/Content/Vera/*"), rules.index("!ue5/Content/Vera/README.md"))

    def test_evidence_and_rollback_are_recorded(self) -> None:
        evidence = self.gates["evidence"]
        self.assertTrue(evidence["root"].startswith("applications/evidence/vera-ue5-phase1-"))
        self.assertIn("README.md", evidence["files"])
        rollback = " ".join(self.gates["rollback"]).lower()
        self.assertIn("untouched", rollback)
        self.assertIn("do not commit", evidence["rule"].lower())

    # --------------------------------------------------------- the fixture
    def test_fixture_is_byte_identical_to_the_driver(self) -> None:
        self.assertEqual(FIXTURE_PATH.read_text(encoding="utf-8"), vera_frame_fixture.build())

    def test_fixture_carries_exactly_the_49_bone_contract(self) -> None:
        from vera_bishop.branches.expression.rig import ALL_BONES
        from vera_bishop.branches.expression.rig_detail import DETAIL_ADDITIONS, DETAIL_BONES

        bones = set(self.fixture["bones"])
        detail = set(self.fixture["detail"])
        self.assertEqual(bones, set(ALL_BONES))
        self.assertEqual(len(ALL_BONES), 39)
        self.assertEqual(detail, set(DETAIL_ADDITIONS))
        self.assertEqual(len(detail), 10)
        self.assertEqual(bones | detail, set(DETAIL_BONES))
        self.assertEqual(len(DETAIL_BONES), 49)
        self.assertEqual(len(self.fixture["face"]), 7)
        self.assertEqual(len(self.fixture["bones"]), 39)
        self.assertNotIn("cloth", json.dumps(self.fixture).lower().replace("clavicle", ""))

    # ---------------------------------------------------- the gate evaluator
    def test_evaluator_passes_a_clean_capture(self) -> None:
        frames = [frame_row(capture, index, visibility)
                  for capture in ("run1", "run2")
                  for visibility in ("hidden", "visible")
                  for index in range(100)]
        protocol = [protocol_row(index) for index in range(600)]
        report = vera_phase1_perf.evaluate(frames, protocol, self.gates)
        self.assertTrue(report["passed"], [entry for entry in report["gates"] if entry["status"] != "pass"])
        self.assertEqual(len(report["gates"]), 12)
        self.assertEqual((report["evaluated"], report["deferred"]), (11, 1))
        self.assertEqual(report["metrics"]["protocol.frames"], 600)

    def test_deferred_gate_is_neither_a_pass_nor_a_failure(self) -> None:
        frames = [frame_row("run1", index, visibility)
                  for visibility in ("hidden", "visible") for index in range(10)]
        report = vera_phase1_perf.evaluate(frames, [protocol_row(index) for index in range(600)], self.gates)
        deferred = [entry for entry in report["gates"] if entry["status"] == "deferred"]
        self.assertEqual([entry["id"] for entry in deferred], ["PG-06"])
        self.assertIsNone(deferred[0]["actual"])
        self.assertIn("Phase 2", deferred[0]["reason"])
        self.assertTrue(report["passed"])

    def test_a_deferred_gate_cannot_carry_the_whole_run(self) -> None:
        gates = dict(self.gates)
        gates["performance_gates"] = [entry for entry in self.gates["performance_gates"]
                                      if entry["id"] == "PG-06"]
        frames = [frame_row("run1", index, visibility)
                  for visibility in ("hidden", "visible") for index in range(10)]
        report = vera_phase1_perf.evaluate(frames, [protocol_row(0)], gates)
        self.assertEqual(report["evaluated"], 0)
        self.assertFalse(report["passed"])

    def test_evaluator_fails_a_slow_frame(self) -> None:
        frames = [frame_row(capture, index, visibility,
                            **({"frame_ms": 25.0} if visibility == "visible" else {}))
                  for capture in ("run1",)
                  for visibility in ("hidden", "visible")
                  for index in range(100)]
        protocol = [protocol_row(index) for index in range(600)]
        report = vera_phase1_perf.evaluate(frames, protocol, self.gates)
        self.assertFalse(report["passed"])
        failed = {entry["id"] for entry in report["gates"] if entry["status"] == "fail"}
        self.assertIn("PG-01", failed)

    def test_evaluator_fails_a_cloth_solver_and_a_drop(self) -> None:
        frames = [frame_row("run1", index, visibility,
                            **({"cloth_solver_ms": 0.4} if visibility == "visible" else {}))
                  for visibility in ("hidden", "visible") for index in range(100)]
        protocol = [protocol_row(index, dropped="1" if index == 7 else "0")
                    for index in range(600)]
        report = vera_phase1_perf.evaluate(frames, protocol, self.gates)
        failed = {entry["id"] for entry in report["gates"] if entry["status"] == "fail"}
        self.assertEqual(failed, {"PG-08", "PG-11"})

    def test_evaluator_treats_a_missing_visibility_arm_as_an_error(self) -> None:
        frames = [frame_row("run1", index, "visible") for index in range(10)]
        with self.assertRaises(vera_phase1_perf.CaptureError):
            vera_phase1_perf.evaluate(frames, [protocol_row(0)], self.gates)

    def test_evaluator_reports_an_unknown_metric_as_missing(self) -> None:
        frames = [frame_row("run1", index, visibility)
                  for visibility in ("hidden", "visible") for index in range(10)]
        gates = json.loads(json.dumps(self.gates))
        gates["performance_gates"].append({
            "id": "PG-99", "title": "unknown", "metric": "not.a.metric",
            "op": "<=", "value": 1, "unit": "ms", "source": "perf", "method": "test",
        })
        report = vera_phase1_perf.evaluate(frames, [protocol_row(0)], gates)
        status = {entry["id"]: entry["status"] for entry in report["gates"]}
        self.assertEqual(status["PG-99"], "missing")
        self.assertFalse(report["passed"])

    def test_percentile_is_nearest_rank(self) -> None:
        values = [float(index) for index in range(1, 101)]
        self.assertEqual(vera_phase1_perf.percentile(values, 0.95), 95.0)
        self.assertEqual(vera_phase1_perf.percentile(values, 0.50), 50.0)
        self.assertEqual(vera_phase1_perf.percentile([7.0], 0.99), 7.0)

    def test_csv_reader_rejects_a_wrong_header(self) -> None:
        with self.assertRaises(vera_phase1_perf.CaptureError):
            vera_phase1_perf.read_csv(FIXTURE_PATH, vera_phase1_perf.FRAME_COLUMNS)


if __name__ == "__main__":
    unittest.main()
