"""Tests for QAZ learner evidence and the documented eligibility matrix."""
from __future__ import annotations

import json
import stat
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace

from qaz_academy.catalog import load_catalog
from stitchreaperos.session.qaz_learner import (
    MASTERY_POLICY,
    QazLearnerStore,
    evaluate_lesson,
    qaz_pathway,
)


def _lesson(
    lesson_id: str,
    *,
    prereqs: list[str] | None = None,
    status: str = "authored",
    evidence: str = "A reviewable artifact.",
    task: str = "Do the task.",
    focus: str = "The focused capability.",
) -> SimpleNamespace:
    return SimpleNamespace(
        id=lesson_id,
        title=lesson_id,
        minutes=30,
        focus=focus,
        task=task,
        evidence=evidence,
        prereqs=prereqs or [],
        status=status,
    )


class FakeAcademy:
    """Small graph fixture; the real catalog supplies the integration proof."""

    version = "fixture-1"

    def __init__(self, lessons: list[SimpleNamespace]) -> None:
        self._lessons = list(lessons)
        self._by_id = {lesson.id: lesson for lesson in lessons}

    def lessons(self):
        return list(self._lessons)

    def prerequisites(self, lesson_id: str) -> list[str]:
        seen: set[str] = set()
        ordered: list[str] = []

        def visit(current: str) -> None:
            if current in seen:
                return
            if current not in self._by_id:
                raise KeyError(current)
            for parent in self._by_id[current].prereqs:
                visit(parent)
            seen.add(current)
            ordered.append(current)

        visit(lesson_id)
        return ordered

    def track_for(self, lesson_id: str):
        return SimpleNamespace(id="fixture-track", title="Fixture")

    def module_for(self, lesson_id: str):
        return SimpleNamespace(id="FIX-L0-01", title="Fixture module", level="L0")


class TestQazLearnerStore(unittest.TestCase):
    def test_ledger_is_append_only_owner_only_and_idempotent(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazLearnerStore(Path(folder))
            store.record_completion("LANG-L0-01-01")
            store.record_completion("LANG-L0-01-01")
            self.assertEqual(store.completed(), ["LANG-L0-01-01"])
            snapshot = store.snapshot()
            self.assertEqual(snapshot["events"], 2)
            self.assertEqual(snapshot["completed_count"], 1)
            self.assertEqual(stat.S_IMODE(store.ledger_path.stat().st_mode), 0o600)
            lines = store.ledger_path.read_text(encoding="utf-8").splitlines()
            self.assertEqual(len(lines), 2)
            self.assertEqual(json.loads(lines[0])["lesson"], "LANG-L0-01-01")
            self.assertEqual(json.loads(lines[0])["claim"], "completion")

    def test_malformed_ledger_is_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazLearnerStore(Path(folder))
            store.ensure()
            store.ledger_path.write_text("{broken\n", encoding="utf-8")
            with self.assertRaises(ValueError):
                store.completed()

    def test_completion_event_is_not_a_mastery_claim(self):
        with tempfile.TemporaryDirectory() as folder:
            store = QazLearnerStore(Path(folder))
            event = store.record_completion(
                "LANG-L0-01-01",
                evidence_required="A sorted set of ten cards.",
                review_status="authored",
            )
            self.assertEqual(event["claim"], "completion")
            self.assertNotIn("mastery", event)
            self.assertEqual(event["evidence_required"], "A sorted set of ten cards.")
            self.assertEqual(MASTERY_POLICY["claimed"], False)


class TestQazPathway(unittest.TestCase):
    def test_matrix_selects_the_first_eligible_catalog_lesson(self):
        result = qaz_pathway([])
        self.assertEqual(result["schema"], 2)
        self.assertEqual(result["next"]["id"], "LANG-L0-01-01")
        self.assertEqual(result["next"]["prerequisites"], [])
        self.assertEqual(result["evidence"]["rule"], "eligibility_matrix_v1")
        self.assertEqual(result["evidence"]["tie_break"], "catalog_order")
        self.assertEqual(result["next"]["eligibility"]["matrix_version"], 1)
        self.assertFalse(result["next"]["mastery"]["claimed"])

    def test_matrix_marks_authored_as_completion_eligible_but_not_canonical(self):
        result = qaz_pathway([])
        self.assertEqual(result["next"]["review_status"], "authored")
        self.assertFalse(result["next"]["canonical"])
        self.assertIn("not specialist-reviewed", result["next"]["review_caveat"])
        self.assertEqual(result["evidence"]["reviewed_lessons"], 0)

    def test_matrix_marks_reviewed_as_canonical(self):
        academy = FakeAcademy([_lesson("FIX-L0-01-01", status="reviewed")])
        result = qaz_pathway([], academy=academy)
        self.assertTrue(result["next"]["canonical"])
        self.assertEqual(result["next"]["review_caveat"], "")

    def test_matrix_requires_the_whole_prerequisite_closure(self):
        academy = FakeAcademy([
            _lesson("FIX-L0-01-01"),
            _lesson("FIX-L0-01-02", prereqs=["FIX-L0-01-01"]),
            _lesson("FIX-L0-01-03", prereqs=["FIX-L0-01-02"]),
        ])
        decision = evaluate_lesson(
            academy._by_id["FIX-L0-01-03"], {"FIX-L0-01-02"}, academy,
        )
        self.assertFalse(decision["eligible"])
        self.assertEqual(decision["missing_prerequisites"], ["FIX-L0-01-01"])
        self.assertEqual(decision["reasons"][0]["code"], "prerequisites_incomplete")

    def test_matrix_rejects_an_incomplete_lesson_specification(self):
        academy = FakeAcademy([_lesson("FIX-L0-01-01", evidence="")])
        result = qaz_pathway([], academy=academy)
        self.assertIsNone(result["next"])
        self.assertEqual(result["blocked"][0]["reasons"][0]["code"], "lesson_spec_incomplete")
        self.assertEqual(result["blocked"][0]["missing_fields"], ["evidence"])

    def test_matrix_rejects_an_unknown_review_status(self):
        academy = FakeAcademy([_lesson("FIX-L0-01-01", status="draft")])
        result = qaz_pathway([], academy=academy)
        self.assertIsNone(result["next"])
        codes = [reason["code"] for reason in result["blocked"][0]["reasons"]]
        self.assertIn("unknown_review_status", codes)

    def test_matrix_tie_breaks_in_catalog_order(self):
        academy = FakeAcademy([
            _lesson("FIX-L0-01-01"),
            _lesson("FIX-L0-02-01"),
        ])
        first = qaz_pathway([], academy=academy)
        second = qaz_pathway(["FIX-L0-01-01"], academy=academy)
        self.assertEqual(first["next"]["id"], "FIX-L0-01-01")
        self.assertEqual(second["next"]["id"], "FIX-L0-02-01")

    def test_matrix_returns_every_blocked_reason_when_no_lesson_passes(self):
        academy = FakeAcademy([
            _lesson("FIX-L0-01-01", evidence=""),
            _lesson("FIX-L0-01-02", prereqs=["FIX-L0-01-01"]),
        ])
        result = qaz_pathway([], academy=academy)
        self.assertIsNone(result["next"])
        self.assertEqual(len(result["blocked"]), 2)
        self.assertEqual(result["evidence"]["blocked_count"], 2)
        self.assertIn("FIX-L0-01-01", [item["id"] for item in result["blocked"]])

    def test_matrix_is_deterministic_for_success_and_blocked_states(self):
        academy = FakeAcademy([
            _lesson("FIX-L0-01-01"),
            _lesson("FIX-L0-01-02", prereqs=["FIX-L0-01-01"]),
        ])
        self.assertEqual(qaz_pathway([], academy=academy), qaz_pathway([], academy=academy))
        blocked = FakeAcademy([_lesson("FIX-L0-01-01", evidence="")])
        self.assertEqual(
            qaz_pathway([], academy=blocked),
            qaz_pathway([], academy=blocked),
        )

    def test_matrix_skips_completed_lessons_and_advances_the_chain(self):
        academy = load_catalog()
        first = qaz_pathway([], academy=academy)
        next_id = first["next"]["id"]
        after = qaz_pathway([next_id], academy=academy)
        self.assertNotEqual(after["next"]["id"], next_id)
        self.assertEqual(after["next"]["prerequisites"], [next_id])
        self.assertIn(next_id, after["next"]["prerequisite_closure"])

    def test_matrix_reports_all_complete_with_no_blocked_entries(self):
        academy = FakeAcademy([_lesson("FIX-L0-01-01")])
        result = qaz_pathway(["FIX-L0-01-01"], academy=academy)
        self.assertIsNone(result["next"])
        self.assertEqual(result["reason"], "All catalog lessons are complete.")
        self.assertEqual(result["blocked"], [])


if __name__ == "__main__":
    unittest.main()
