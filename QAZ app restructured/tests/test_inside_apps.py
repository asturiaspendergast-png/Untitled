"""QAZ Academy and Math Generator inside-app adapter tests (real packages)."""
from __future__ import annotations

import shutil
import unittest

from support import RuntimeCase

from qaz_app.academy_app import AcademyAppError
from qaz_app.math_app import MathAppError


class AcademyAppTests(RuntimeCase):
    def test_summary_uses_the_real_catalog(self) -> None:
        summary = self.runtime.academy.summary()
        stats = summary["stats"]
        self.assertEqual(stats["tracks"], 4)
        self.assertTrue(summary["version"])
        self.assertEqual(len(summary["tracks"]), 4)
        self.assertEqual(sum(track["lessons"] for track in summary["tracks"]), stats["lessons"])
        self.assertEqual(sum(track["modules"] for track in summary["tracks"]), stats["modules"])
        self.assertGreaterEqual(stats["modules"], 100)
        self.assertGreaterEqual(stats["lessons"], 300)
        self.assertTrue(all(track["modules"] > 0 for track in summary["tracks"]))
        self.assertEqual(self.runtime.academy.tracks(), summary["tracks"])

    def test_search_and_lesson(self) -> None:
        results = self.runtime.academy.search("place value", top=3)
        self.assertTrue(results)
        self.assertLessEqual(len(results), 3)
        first = results[0]
        for key in ("id", "title", "track_title", "level", "focus", "minutes"):
            self.assertIn(key, first)
        self.assertEqual(self.runtime.academy.search("place value", top=0)[0]["id"], first["id"])  # clamped to 1
        lesson = self.runtime.academy.lesson("math-l0-01-01")
        self.assertEqual(lesson["id"], "MATH-L0-01-01")
        self.assertEqual(lesson["title"], "Place Value")
        self.assertTrue(lesson["focus"])
        self.assertTrue(lesson["deep_markdown"])
        self.assertIn("track_title", lesson)
        self.assertIn("prerequisites", lesson)

    def test_filters_and_errors(self) -> None:
        self.assertTrue(self.runtime.academy.search("fraction", track="mathematics", top=5))
        with self.assertRaises(AcademyAppError):
            self.runtime.academy.search("   ")
        with self.assertRaises(AcademyAppError):
            self.runtime.academy.lesson("")
        with self.assertRaises(AcademyAppError):
            self.runtime.academy.lesson("MATH-L9-99-99")


class MathAppTests(RuntimeCase):
    def test_catalog_and_summary(self) -> None:
        summary = self.runtime.math.summary()
        self.assertEqual(summary["subject_count"], 33)
        self.assertEqual(summary["generated_subjects"], 33)
        self.assertEqual(summary["template_count"], 218)
        self.assertTrue(summary["generator_present"])
        subjects = self.runtime.math.subjects()
        self.assertEqual(len(subjects), 33)
        self.assertEqual(len(set(subjects)), 33)
        self.assertEqual(summary["version"], self.runtime.math.catalog()["version"])

    def test_generate_is_seeded_and_valid(self) -> None:
        if shutil.which("node") is None:
            self.skipTest("node is not installed")
        app = self.runtime.math
        subject = app.subjects()[0]
        first = app.generate(subject, "easy", 2, seed=7)
        second = app.generate(subject, "easy", 2, seed=7)
        self.assertEqual(first["problems"], second["problems"])
        self.assertEqual(len(first["problems"]), 2)
        for problem in first["problems"]:
            self.assertTrue(problem["expr"])
            self.assertIsInstance(problem["steps"], list)
            self.assertIn("answer", problem)
            self.assertEqual(problem["difficulty"], "easy")
        mixed = app.generate(subject, "mixed", 6, seed=3)
        self.assertEqual(len(mixed["problems"]), 6)
        self.assertTrue(all(p["difficulty"] in ("easy", "medium", "hard") for p in mixed["problems"]))
        case_folded = app.generate(subject.lower(), "easy", 1, seed=7)
        self.assertEqual(case_folded["subject"], subject)
        self.assertEqual(app.generate(subject, "easy", 0, seed=1)["requested"]["count"], 1)
        self.assertEqual(app.generate(subject, "easy", 99, seed=1)["requested"]["count"], 20)

    def test_errors(self) -> None:
        app = self.runtime.math
        with self.assertRaises(MathAppError):
            app.generate("", "easy", 1)
        with self.assertRaises(MathAppError):
            app.generate("Not A Real Subject", "easy", 1)
        with self.assertRaises(MathAppError):
            app.generate(app.subjects()[0], "nightmare", 1)
        with self.assertRaises(MathAppError):
            app.generate(app.subjects()[0], "easy", "lots")


if __name__ == "__main__":
    unittest.main()
