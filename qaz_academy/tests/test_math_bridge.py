import json
import re
import unittest
from pathlib import Path

from qaz_academy import load_catalog

ROOT = Path(__file__).resolve().parents[2]
BRIDGE = ROOT / "math_engine" / "src" / "qaz_math_bridge.json"
PLACEMENT = ROOT / "math_engine" / "src" / "placement.js"
REFERENCE = ROOT / "math_engine" / "src" / "reference.md"
WORKBOOK = ROOT / "math_engine" / "src" / "workbook_catalog.json"
GENERATOR = ROOT / "math_engine" / "src" / "generator_v3.js"


class TestMathBridge(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.bridge = json.loads(BRIDGE.read_text(encoding="utf-8"))
        cls.placement_ids = set(re.findall(r"def\('([^']+)'", PLACEMENT.read_text(encoding="utf-8")))
        cls.workbook = json.loads(WORKBOOK.read_text(encoding="utf-8"))
        cls.workbook_subjects = {item["name"] for item in cls.workbook["subjects"]}

    def test_bridge_file_exists_and_has_version(self):
        self.assertEqual(self.bridge["version"], "5.2.0")
        self.assertGreater(len(self.bridge["mappings"]), 0)

    def test_every_bridge_target_exists_in_placement(self):
        for mapping in self.bridge["mappings"]:
            for skill in mapping["engine_skills"]:
                with self.subTest(lesson=mapping["lesson"], skill=skill):
                    self.assertIn(skill, self.placement_ids, f"{skill} is not a placement skill")

    def test_bridge_count_and_math_lesson_count(self):
        math = self.academy.track("mathematics")
        self.assertEqual(len(list(math.lessons())), 87)
        self.assertEqual(len(self.bridge["mappings"]), 87)

    def test_bridge_lessons_are_unique_and_in_the_math_track(self):
        math_ids = {lesson.id for lesson in self.academy.track("mathematics").lessons()}
        seen = set()
        for mapping in self.bridge["mappings"]:
            with self.subTest(lesson=mapping["lesson"]):
                self.assertIn(mapping["lesson"], math_ids)
                self.assertNotIn(mapping["lesson"], seen)
                seen.add(mapping["lesson"])

    def test_every_math_lesson_is_bridged(self):
        math_ids = {lesson.id for lesson in self.academy.track("mathematics").lessons()}
        bridged = {mapping["lesson"] for mapping in self.bridge["mappings"]}
        self.assertEqual(math_ids, bridged)

    def test_every_mapping_has_a_placement_or_workbook_target(self):
        for mapping in self.bridge["mappings"]:
            with self.subTest(lesson=mapping["lesson"]):
                self.assertTrue(mapping["engine_skills"] or mapping["workbook_subjects"])

    def test_workbook_targets_exist(self):
        for mapping in self.bridge["mappings"]:
            for subject in mapping.get("workbook_subjects", []):
                with self.subTest(lesson=mapping["lesson"], subject=subject):
                    self.assertIn(subject, self.workbook_subjects)

    def test_workbook_catalog_matches_generator(self):
        source = GENERATOR.read_text(encoding="utf-8")
        self.assertEqual(self.workbook["version"], "3.0.0")
        self.assertEqual(len(self.workbook_subjects), 33)
        for subject in self.workbook_subjects:
            self.assertIn(f'"{subject}"', source, subject)

    def test_bridge_levels_match_catalog(self):
        lesson_map = self.academy.lesson_map()
        for mapping in self.bridge["mappings"]:
            module = self.academy.module_for(mapping["lesson"])
            self.assertEqual(mapping["level"], module.level)
            self.assertEqual(mapping["title"], lesson_map[mapping["lesson"]].title)

    def test_all_placement_skills_are_unique(self):
        self.assertEqual(len(self.placement_ids), 57)

    def test_reference_has_required_progression_sections(self):
        text = REFERENCE.read_text(encoding="utf-8")
        for heading in (
            "Fractions",
            "Percents",
            "Integers",
            "Inequalities",
            "Systems",
            "Exponents",
            "Logarithms",
            "Sequences",
            "Limits",
            "Derivatives",
            "Integrals",
            "Probability",
            "Statistics",
            "Linear Algebra",
            "Discrete",
        ):
            with self.subTest(heading=heading):
                self.assertIn(heading, text)


if __name__ == "__main__":
    unittest.main()
