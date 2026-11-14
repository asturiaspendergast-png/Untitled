import unittest
from pathlib import Path

from qaz_academy import LEVEL_IDS, SCIENCE_STRANDS, load_catalog


class TestCatalogShape(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()

    def test_version_and_release(self):
        self.assertEqual(self.academy.version, "5.2.0")
        self.assertEqual(self.academy.released, "2026-10-25")

    def test_tracks_are_the_expected_four(self):
        self.assertEqual([track.id for track in self.academy.tracks], ["languages", "programming", "mathematics", "science"])

    def test_track_totals(self):
        expected = {"languages": (28, 84), "programming": (31, 101), "mathematics": (29, 87), "science": (33, 102)}
        for track in self.academy.tracks:
            with self.subTest(track=track.id):
                modules, lessons = expected[track.id]
                self.assertEqual(len(track.modules), modules)
                self.assertEqual(sum(len(module.lessons) for module in track.modules), lessons)

    def test_totals(self):
        stats = self.academy.stats()
        self.assertEqual(stats["modules"], 121)
        self.assertEqual(stats["lessons"], 374)
        self.assertEqual(stats["deep_lessons"], 374)
        self.assertEqual(stats["sources"], 47)
        self.assertEqual(stats["records"], 16)
        self.assertEqual(stats["language_art_cards"], 36)

    def test_every_level_appears_in_every_track(self):
        for track in self.academy.tracks:
            with self.subTest(track=track.id):
                levels = {module.level for module in track.modules}
                self.assertEqual(levels, set(LEVEL_IDS))

    def test_module_specification_is_complete(self):
        for track in self.academy.tracks:
            for module in track.modules:
                with self.subTest(module=module.id):
                    self.assertGreaterEqual(len(module.outcomes), 3)
                    self.assertGreaterEqual(len(module.lessons), 2)
                    self.assertTrue(module.big_idea.strip())
                    self.assertTrue(module.lab.strip())
                    self.assertTrue(module.assessment.strip())
                    self.assertTrue(module.sources)

    def test_lesson_specification_is_complete(self):
        for lesson in self.academy.lessons():
            with self.subTest(lesson=lesson.id):
                self.assertTrue(lesson.title.strip())
                self.assertTrue(lesson.focus.strip())
                self.assertTrue(lesson.task.strip())
                self.assertTrue(lesson.evidence.strip())
                self.assertGreater(lesson.minutes, 0)

    def test_ids_are_unique(self):
        ids = [lesson.id for lesson in self.academy.lessons()]
        self.assertEqual(len(ids), len(set(ids)))
        module_ids = [module.id for track in self.academy.tracks for module in track.modules]
        self.assertEqual(len(module_ids), len(set(module_ids)))

    def test_prerequisites_resolve(self):
        lessons = self.academy.lesson_map()
        for lesson in self.academy.lessons():
            for prereq in lesson.prereqs:
                with self.subTest(lesson=lesson.id, prereq=prereq):
                    self.assertIn(prereq, lessons)

    def test_prerequisite_closure_is_finite_and_ordered(self):
        lesson = "MATH-L4-01-03"
        closure = self.academy.prerequisites(lesson)
        self.assertEqual(closure[-1], lesson)
        self.assertIn("MATH-L4-01-02", closure)
        self.assertEqual(len(closure), len(set(closure)))

    def test_validator_has_no_errors(self):
        issues = self.academy.validate()
        errors = [issue for issue in issues if issue.severity == "error"]
        self.assertEqual(errors, [])

    def test_science_has_all_strands_at_all_levels(self):
        science = self.academy.track("science")
        strands = {module.strand for module in science.modules}
        for strand in SCIENCE_STRANDS:
            self.assertIn(strand, strands)
        for level in LEVEL_IDS:
            self.assertTrue(science.modules_at(level), level)

    def test_science_reaches_advanced_physics(self):
        ids = {lesson.id for lesson in self.academy.track("science").lessons()}
        for expected in (
            "SCI-L5-01-01",
            "SCI-L5-01-02",
            "SCI-L5-01-03",
            "SCI-L5-04-01",
            "SCI-L5-04-02",
            "SCI-L5-04-03",
            "SCI-L5-07-01",
            "SCI-L5-08-02",
            "SCI-L5-09-03",
            "SCI-L5-10-02",
            "SCI-L5-11-01",
        ):
            self.assertIn(expected, ids)

    def test_language_art_cards_are_editable_and_sourced(self):
        for card in self.academy.language_art:
            with self.subTest(card=card["id"]):
                self.assertTrue(card["prompt"].strip())
                self.assertTrue(card["art_note"].strip())
                self.assertIn(card["source"], self.academy.sources)
                self.assertTrue(card["review_status"].strip())

    def test_full_packs_have_all_thirteen_sections(self):
        packs = [lesson for lesson in self.academy.lessons() if lesson.deep_markdown]
        self.assertEqual(len(packs), 374)
        for lesson in packs:
            with self.subTest(lesson=lesson.id):
                body = lesson.deep_markdown or ""
                for number in range(1, 14):
                    self.assertIn(f"## {number}.", body, f"missing section {number}")
                self.assertIn("## 12. Bibliography", body)
                self.assertIn("## 13. Archive", body)

    def test_deep_paths_exist_on_disk(self):
        root = Path(__file__).resolve().parents[2]
        for lesson in self.academy.lessons():
            if lesson.deep:
                with self.subTest(lesson=lesson.id):
                    self.assertTrue((root / lesson.deep).exists(), lesson.deep)

    def test_source_records_are_complete(self):
        for source_id, source in self.academy.sources.items():
            with self.subTest(source=source_id):
                self.assertTrue(source["title"])
                self.assertTrue(source["url"].startswith("https://"))
                self.assertTrue(source["licence"])
                self.assertTrue(source["use"])

    def test_provenance_records_are_complete(self):
        ids = {record["id"] for record in self.academy.records}
        self.assertIn("drive-qaz-academy", ids)
        self.assertIn("notion-qaz-hub", ids)
        self.assertIn("notion-ci02-v23", ids)
        self.assertIn("notion-ci03-v24", ids)


if __name__ == "__main__":
    unittest.main()
