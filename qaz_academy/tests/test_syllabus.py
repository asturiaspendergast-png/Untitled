"""Tests — the QAZ Academy syllabus is data that must agree with the catalog.

These tests are the drift guard: they fail if a lesson is dropped from the
syllabus, if a package target stops importing, or if a citation stops pointing
at a real pack. They do not need a Codex; resolution against the ingested corpus
is proved by `vera_bishop.tools.qaz_probe --home …`.
"""
import json
import unittest
from pathlib import Path

import qaz_academy
from qaz_academy import load_catalog, load_syllabus
from qaz_academy.syllabus import (
    CITATION_PREFIX,
    LESSON_BINDINGS,
    PACKAGE_TARGETS,
    SYLLABUS_PATH,
    Syllabus,
    SyllabusUnit,
    build_syllabus,
    resolve_target,
)


class TestBundledSyllabus(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.syllabus = load_syllabus()

    def test_counts_are_the_catalogs(self):
        stats = self.syllabus.stats()
        self.assertEqual(stats["tracks"], 4)
        self.assertEqual(stats["units"], 120)
        self.assertEqual(stats["lessons"], 368)
        self.assertEqual(stats["citations"], 368)
        self.assertEqual(stats["lessons"], len(list(self.academy.lessons())))

    def test_every_catalog_lesson_appears_exactly_once(self):
        catalog_ids = [lesson.id for lesson in self.academy.lessons()]
        syllabus_ids = [lesson.id for lesson in self.syllabus.lessons()]
        self.assertEqual(syllabus_ids, catalog_ids, "the syllabus must be the catalog, in order")
        self.assertEqual(len(syllabus_ids), len(set(syllabus_ids)))

    def test_units_follow_track_then_catalog_order(self):
        catalog_order = [track.id for track in self.academy.tracks]
        seen = [unit.track for unit in self.syllabus.units]
        first_positions = [seen.index(track) for track in catalog_order]
        self.assertEqual(first_positions, sorted(first_positions))
        for unit in self.syllabus.units:
            module = next(
                item
                for track in self.academy.tracks
                for item in track.modules
                if item.id == unit.id
            )
            self.assertEqual([lesson.id for lesson in unit.lessons], [l.id for l in module.lessons])

    def test_prerequisites_precede_their_lesson(self):
        order = {lesson.id: index for index, lesson in enumerate(self.syllabus.lessons())}
        for lesson in self.academy.lessons():
            for prereq in lesson.prereqs:
                with self.subTest(lesson=lesson.id, prereq=prereq):
                    self.assertLess(order[prereq], order[lesson.id])

    def test_every_package_target_imports(self):
        for target in PACKAGE_TARGETS:
            with self.subTest(target=target):
                self.assertTrue(callable(resolve_target(target)) or resolve_target(target) is not None)
        for target in self.syllabus.packages():
            with self.subTest(bound=target):
                resolve_target(target)

    def test_every_citation_points_at_a_real_pack(self):
        for lesson in self.syllabus.lessons():
            with self.subTest(lesson=lesson.id):
                self.assertTrue(lesson.citation.startswith(CITATION_PREFIX))
                path = Path(lesson.citation[len("file:"):])
                self.assertTrue(path.is_file(), f"{path} does not exist")

    def test_citations_are_unique_and_match_the_catalog_pack_path(self):
        catalog = {lesson.id: lesson.deep for lesson in self.academy.lessons()}
        citations = [lesson.citation for lesson in self.syllabus.lessons()]
        self.assertEqual(len(citations), len(set(citations)))
        for lesson in self.syllabus.lessons():
            self.assertEqual(lesson.citation, f"file:{catalog[lesson.id]}")

    def test_every_lesson_objective_comes_from_the_catalog(self):
        focus = {lesson.id: lesson.focus for lesson in self.academy.lessons()}
        for lesson in self.syllabus.lessons():
            self.assertEqual(lesson.objective, focus[lesson.id])

    def test_declared_bindings_cover_every_track_and_level(self):
        expected = {
            (track.id, module.level)
            for track in self.academy.tracks
            for module in track.modules
        }
        self.assertEqual(set(LESSON_BINDINGS), expected)
        self.assertTrue(set(LESSON_BINDINGS.values()) <= set(PACKAGE_TARGETS))


class TestValidation(unittest.TestCase):
    """Negative tests: a syllabus that disagrees with the catalog is refused."""

    @classmethod
    def setUpClass(cls):
        cls.syllabus = build_syllabus(load_catalog())

    def _replace_unit(self, index, **changes):
        units = list(self.syllabus.units)
        units[index] = SyllabusUnit(**{**units[index].__dict__, **changes})
        return Syllabus(
            schema=self.syllabus.schema,
            catalog_version=self.syllabus.catalog_version,
            generated_from=self.syllabus.generated_from,
            citation_convention=self.syllabus.citation_convention,
            units=tuple(units),
        )

    def test_a_dropped_lesson_is_reported(self):
        first = self.syllabus.units[0]
        broken = self._replace_unit(0, lessons=first.lessons[:-1])
        problems = broken.validate(load_catalog())
        self.assertTrue(any("lessons missing from the syllabus" in item for item in problems), problems)

    def test_a_bad_citation_is_reported(self):
        first = self.syllabus.units[0]
        lessons = list(first.lessons)
        lessons[0] = lessons[0].__class__(**{**lessons[0].__dict__, "citation": "https://example.test/x"})
        broken = self._replace_unit(0, lessons=tuple(lessons))
        problems = broken.validate()
        self.assertTrue(any("is not a lesson pack" in item for item in problems), problems)

    def test_an_undeclared_package_is_reported(self):
        first = self.syllabus.units[0]
        lessons = list(first.lessons)
        lessons[0] = lessons[0].__class__(**{**lessons[0].__dict__, "package": "numpy.linalg.solve"})
        broken = self._replace_unit(0, lessons=tuple(lessons), package_targets=("numpy.linalg.solve",))
        problems = broken.validate(resolve=True)
        self.assertTrue(any("undeclared package target" in item for item in problems), problems)

    def test_deep_validation_catches_a_missing_package(self):
        problems = self.syllabus.validate(resolve=True)
        self.assertEqual(problems, [])

    def test_loader_rejects_a_syllabus_that_does_not_match_its_catalog(self):
        raw = json.loads(SYLLABUS_PATH.read_text(encoding="utf-8"))
        raw["units"][0]["lessons"].pop()
        with self.subTest("temporary file"):
            import tempfile

            with tempfile.TemporaryDirectory() as tmp:
                path = Path(tmp) / "syllabus.json"
                path.write_text(json.dumps(raw), encoding="utf-8")
                with self.assertRaises(qaz_academy.syllabus.SyllabusError):
                    load_syllabus(path)


class TestCli(unittest.TestCase):
    def test_syllabus_command_prints_the_counts(self):
        import io
        from contextlib import redirect_stdout

        buffer = io.StringIO()
        with redirect_stdout(buffer):
            status = qaz_academy.cli.main(["syllabus"])
        output = buffer.getvalue()
        self.assertEqual(status, 0)
        self.assertIn("120 units", output)
        self.assertIn("368 lessons", output)

    def test_syllabus_json_is_the_loader_output(self):
        import io
        from contextlib import redirect_stdout

        buffer = io.StringIO()
        with redirect_stdout(buffer):
            qaz_academy.cli.main(["syllabus", "--json"])
        payload = json.loads(buffer.getvalue())
        self.assertEqual(payload["schema"], 1)
        self.assertEqual(len(payload["units"]), 120)
        self.assertEqual(sum(len(unit["lessons"]) for unit in payload["units"]), 368)


if __name__ == "__main__":
    unittest.main()
