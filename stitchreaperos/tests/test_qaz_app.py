"""Tests for the QAZ app's server-owned scope and eligibility decisions."""
from __future__ import annotations

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from qaz_academy.catalog import load_catalog
from stitchreaperos.session.qaz_app import QazApp, qaz_scope_snapshot
from stitchreaperos.session.qaz_learner import QazEligibilityError
from stitchreaperos.session.qaz_state import RELATIONSHIP_DIMENSIONS, QazStateError
from stitchreaperos.session.state import WindowState


class TestQazScope(unittest.TestCase):
    def test_scope_matches_the_real_academy_catalog(self):
        academy = load_catalog()
        stats = academy.stats()
        scope = qaz_scope_snapshot()
        self.assertEqual(scope["banner"], "QAZ / ACADEMY")
        self.assertEqual(scope["title"], academy.title)
        self.assertEqual(scope["version"], academy.version)
        self.assertEqual(scope["tracks"], stats["tracks"])
        self.assertEqual(scope["modules"], stats["modules"])
        self.assertEqual(scope["lessons"], stats["lessons"])
        self.assertEqual(scope["sources"], stats["sources"])
        self.assertEqual(scope["memory"], "qaz-persona")
        self.assertEqual(scope["corpus"], "qaz-academy")
        self.assertEqual(scope["excluded"], ["vera-bishop"])
        self.assertEqual(scope["lab"], "disabled")
        self.assertEqual(
            scope["reviewed_lessons"],
            sum(1 for lesson in academy.lessons() if lesson.status == "reviewed"),
        )
        catalogs = scope["catalogs"]
        self.assertEqual(catalogs["knowledge"], 374)
        self.assertEqual(catalogs["skills"], 374)
        self.assertEqual(catalogs["methods"], 121)
        self.assertEqual(catalogs["roadmaps"], 4)
        self.assertEqual(catalogs["edges"], 1118)
        self.assertEqual(catalogs["edge_types"]["requires"], 370)
        self.assertEqual(catalogs["edge_types"]["applies"], 748)
        self.assertEqual(catalogs["integrity"], {"errors": 0, "issues": []})
        records = scope["design_records"]
        self.assertEqual(records["learner_results"], 0)
        self.assertEqual(records["scope"], "designs only; learner results are not stored")
        self.assertEqual(records["assessments"]["records"], 8)
        self.assertEqual(records["assessments"]["mapped"], 2)
        self.assertEqual(records["assessments"]["unmapped"], 6)
        self.assertEqual(records["assessments"]["lesson_links"], 2)
        self.assertEqual(records["assessments"]["domain_links"], 1)
        self.assertEqual(records["methods"]["records"], 8)
        self.assertEqual(records["methods"]["mapped"], 1)
        self.assertEqual(records["methods"]["unmapped"], 7)
        self.assertEqual(records["methods"]["lesson_links"], 1)
        self.assertEqual(records["domains"]["domains"], 21)
        self.assertEqual(records["domains"]["subtopics"], 224)
        self.assertEqual(records["domains"]["mapped"], 121)
        self.assertEqual(records["domains"]["mapping_status"], "in-progress")

    def test_app_returns_a_copy_and_refuses_after_close(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            first = app.scope()
            first["lessons"] = -1
            self.assertGreater(app.scope()["lessons"], 0)
            app.close()
            with self.assertRaises(ValueError):
                app.scope()


class TestQazCompletion(unittest.TestCase):
    def test_completion_records_evidence_and_advances(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            first = app.pathway()
            self.assertNotIn("completed", first["learner"])
            self.assertEqual(first["learner"]["completed_count"], 0)
            lesson = first["next"]
            result = app.complete_next(lesson["id"])
            receipt = result["completion_receipt"]
            self.assertEqual(receipt["claim"], "completion")
            self.assertEqual(receipt["lesson"], "LANG-L0-01-01")
            self.assertNotIn("event", result)
            self.assertEqual(result["next"]["id"], "LANG-L0-01-02")
            self.assertEqual(result["learner"]["completed_count"], 1)
            self.assertEqual(result["learner"]["last_completed_lesson"], "LANG-L0-01-01")
            self.assertNotIn("completed", result["learner"])
            self.assertFalse(result["mastery"]["claimed"])

    def test_completion_rejects_old_and_non_next_lessons(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            first = app.pathway()["next"]
            app.complete_next(first["id"])
            with self.assertRaises(QazEligibilityError) as old:
                app.complete_next(first["id"])
            self.assertEqual(old.exception.code, "already_completed")
            with self.assertRaises(QazEligibilityError) as wrong:
                app.complete_next("PROG-L0-01-01")
            self.assertEqual(wrong.exception.code, "lesson_not_next")
            self.assertEqual(app.learner.completed(), [first["id"]])

    def test_completion_rejects_when_no_lesson_is_eligible(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            with patch.object(app, "pathway", return_value={
                "next": None,
                "blocked": [{"id": "LANG-L0-01-01", "reasons": []}],
                "learner": {"completed_count": 0, "catalog_lessons": 374},
            }):
                with self.assertRaises(QazEligibilityError) as exhausted:
                    app.complete_next("")
            self.assertEqual(exhausted.exception.code, "no_eligible_lesson")


class TestQazLearnerState(unittest.TestCase):
    def test_app_returns_the_learner_projection_and_closes(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            initial = app.learner_state()
            self.assertEqual(initial["scope"], "qaz-persona")
            self.assertEqual(initial["excluded"], ["vera-bishop"])
            self.assertEqual(initial["events"], 0)
            self.assertEqual(
                initial["relationship"]["dimensions"],
                {name: 50 for name in RELATIONSHIP_DIMENSIONS},
            )

            app.state.observe_relationship("hint_requested", request_id="app-hint")
            app.state.remember(
                "preference_explicit",
                "pace",
                "short sessions",
                consent=True,
                request_id="app-memory",
            )
            updated = app.learner_state()
            self.assertEqual(
                updated["relationship"]["dimensions"]["autonomy_support"], 51
            )
            self.assertEqual(updated["memory"]["counts"]["preference_explicit"], 1)
            self.assertEqual(updated["memory"]["events"], 1)

            app.close()
            with self.assertRaises(ValueError):
                app.learner_state()


class TestQazHintObservation(unittest.TestCase):
    def test_hint_request_changes_only_relationship_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            before = app.learner_state()
            first = app.record_hint_request(request_id="app-hint")
            self.assertEqual(first["event"]["kind"], "hint_requested")
            self.assertEqual(first["event"]["deltas"], {"autonomy_support": 1})
            after = first["state"]
            self.assertEqual(after["relationship"]["events"], 1)
            self.assertEqual(
                after["relationship"]["dimensions"]["autonomy_support"], 51
            )
            for domain in ("mastery", "quests", "memory"):
                self.assertEqual(after[domain], before[domain])
            self.assertEqual(app.learner_state(), after)

    def test_hint_request_is_idempotent_and_rejects_a_conflicting_id(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            first = app.record_hint_request(request_id="app-repeat")
            second = app.record_hint_request(request_id="app-repeat")
            self.assertEqual(second, first)
            self.assertEqual(second["state"]["events"], 1)

            app.state.remember(
                "preference_explicit",
                "pace",
                "short sessions",
                consent=True,
                request_id="app-shared",
            )
            with self.assertRaises(QazStateError) as conflict:
                app.record_hint_request(request_id="app-shared")
            self.assertEqual(conflict.exception.code, "request_id_conflict")
            self.assertEqual(app.learner_state()["relationship"]["events"], 1)

            app.close()
            with self.assertRaises(ValueError):
                app.record_hint_request()


if __name__ == "__main__":
    unittest.main()
