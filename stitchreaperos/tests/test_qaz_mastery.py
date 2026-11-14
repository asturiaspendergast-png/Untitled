"""Tests for the QAZ mastery gate and append-only mastery ledger."""
from __future__ import annotations

import json
import stat
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.qaz_app import QazApp
from stitchreaperos.session.qaz_learner import (
    QazLearnerError,
    QazMasteryError,
    QazMasteryStore,
)
from stitchreaperos.session.state import WindowState


def _evidence(**overrides):
    evidence = {
        "level": "M4",
        "task": "Build and test a two-player score keeper.",
        "product": "archive/programming/PROG-L0-01-01/scorekeeper.py",
        "verification_test": "python test_scorekeeper.py; all eight cases pass",
        "verification_passed": True,
        "failure_path": "The zero-input case reports a diagnostic instead of crashing.",
        "defence": (
            "The score is kept by a pure reducer. "
            "A tie is represented explicitly, not as a missing score. "
            "The limitation is that undo history is not persisted."
        ),
        "limitation": "Undo history is not persisted between runs.",
        "archive": "archive/programming/PROG-L0-01-01/manifest.txt",
        "mentor": "Vera Bishop",
        "mentor_decision": "advance",
        "mentor_reason": "The failure path, revision and transfer sample were inspected.",
        "rubric": {
            "correctness": 3,
            "reasoning": 3,
            "evidence": 3,
            "transfer": 2,
        },
        "assessed_on": "2026-11-02",
        "reassess_after": "2026-11-09",
    }
    evidence.update(overrides)
    return evidence


class TestQazMasteryStore(unittest.TestCase):
    def test_mastery_record_is_owner_only_and_separate_from_completion(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazMasteryStore(Path(folder))
            event = store.record("PROG-L0-01-01", _evidence())
            self.assertEqual(event["claim"], "mastery")
            self.assertEqual(event["level"], "M4")
            self.assertEqual(event["capability"], "Application")
            self.assertEqual(event["mentor_decision"], "advance")
            self.assertEqual(event["rubric"]["transfer"], 2)
            self.assertEqual(event["reassess_after"], "2026-11-09")
            self.assertEqual(stat.S_IMODE(store.ledger_path.stat().st_mode), 0o600)
            self.assertEqual(store.summary()["record_count"], 1)
            self.assertEqual(store.summary()["latest"]["lesson"], "PROG-L0-01-01")

    def test_mastery_requires_every_assessment_field(self):
        cases = [
            ({"product": ""}, "missing_field"),
            ({"level": "M12"}, "invalid_mastery_level"),
            ({"verification_passed": False}, "verification_not_passed"),
            ({"mentor_decision": "revise"}, "mentor_decision_not_advance"),
            ({"mentor_decision": "later"}, "unknown_mentor_decision"),
            ({"defence": "It works. It is done."}, "defence_length"),
            ({"rubric": {"correctness": 1, "reasoning": 3, "evidence": 3, "transfer": 3}}, "rubric_below_provisional"),
            ({"rubric": {"correctness": 2, "reasoning": 3, "evidence": 3, "transfer": 3}}, "transfer_sample_required"),
            ({"assessed_on": "11/02/2026"}, "invalid_date"),
            ({"assessed_on": "2026-11-09", "reassess_after": "2026-11-02"}, "reassess_before_assessment"),
        ]
        with tempfile.TemporaryDirectory() as folder:
            store = QazMasteryStore(Path(folder))
            for overrides, code in cases:
                with self.subTest(code=code):
                    with self.assertRaises(QazMasteryError) as rejected:
                        store.record("PROG-L0-01-01", _evidence(**overrides))
                    self.assertEqual(rejected.exception.code, code)
            self.assertFalse(store.ledger_path.exists())

    def test_malformed_mastery_ledger_is_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazMasteryStore(Path(folder))
            store.ensure()
            store.ledger_path.write_text("{}\n", encoding="utf-8")
            with self.assertRaises(QazLearnerError):
                store.records()

    def test_mastery_record_is_json_lines(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazMasteryStore(Path(folder))
            first = store.record("PROG-L0-01-01", _evidence())
            store.record("PROG-L0-01-02", _evidence())
            lines = store.ledger_path.read_text(encoding="utf-8").splitlines()
            self.assertEqual(len(lines), 2)
            self.assertEqual(json.loads(lines[0])["lesson"], first["lesson"])


class TestQazAppMastery(unittest.TestCase):
    def test_mastery_requires_completion_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            with self.assertRaises(QazMasteryError) as rejected:
                app.record_mastery("LANG-L0-01-01", _evidence())
            self.assertEqual(rejected.exception.code, "lesson_not_completed")
            self.assertEqual(app.mastery.summary()["record_count"], 0)

    def test_mastery_is_attached_to_completed_lesson_without_advancing_completion(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            first = app.pathway()["next"]
            app.complete_next(first["id"])
            result = app.record_mastery(first["id"], _evidence())
            receipt = result["mastery_receipt"]
            self.assertEqual(receipt["claim"], "mastery")
            self.assertEqual(receipt["lesson"], first["id"])
            self.assertEqual(receipt["level"], "M4")
            self.assertNotIn("mastery_event", result)
            self.assertEqual(result["mastery"]["record_count"], 1)
            self.assertEqual(result["mastery"]["latest_level"], "M4")
            self.assertEqual(result["mastery"]["latest_lesson"], first["id"])
            self.assertNotIn("latest", result["mastery"])
            self.assertEqual(result["next"]["id"], "LANG-L0-01-02")
            self.assertEqual(result["learner"]["completed_count"], 1)
            self.assertEqual(result["learner"]["last_completed_lesson"], first["id"])
            self.assertNotIn("completed", result["learner"])

    def test_closed_app_refuses_mastery(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            app.close()
            with self.assertRaises(ValueError):
                app.record_mastery("LANG-L0-01-01", _evidence())


if __name__ == "__main__":
    unittest.main()
