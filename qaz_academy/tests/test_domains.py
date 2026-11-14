"""Tests — the domain inventory must be complete and honest about coverage."""
from __future__ import annotations

import copy
import json
import unittest

from qaz_academy import load_catalog
from qaz_academy.domains import (
    DOMAINS_PATH,
    DomainMap,
    format_domain_map,
    load_domains,
    validate_domain_map,
)


class TestDomainMap(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.domain_map = load_domains(cls.academy)

    def codes(self, domain_map):
        return {issue.code for issue in validate_domain_map(domain_map, self.academy)}

    def test_charter_inventory_is_complete(self):
        stats = self.domain_map.stats()
        self.assertEqual(stats["domains"], 21)
        self.assertEqual(stats["subtopics"], 224)
        self.assertEqual(len({domain.id for domain in self.domain_map.domains}), 21)

    def test_every_subtopic_has_a_unique_id_and_valid_coverage(self):
        ids = [subtopic.id for subtopic in self.domain_map.subtopics()]
        self.assertEqual(len(ids), len(set(ids)))
        for subtopic in self.domain_map.subtopics():
            with self.subTest(subtopic=subtopic.id):
                self.assertTrue(subtopic.name)
                self.assertIn(subtopic.coverage, {"full", "partial", "none"})
                self.assertLessEqual(len(subtopic.lessons), 3)

    def test_second_pass_reviews_every_subtopic_and_keeps_gaps_explicit(self):
        stats = self.domain_map.stats()
        self.assertEqual(stats["mapping_status"], "in-progress")
        self.assertEqual(stats["mapped"], 121)
        self.assertEqual(stats["unmapped"], 103)
        self.assertEqual(
            stats["coverage"], {"full": 22, "partial": 99, "none": 103}
        )
        self.assertEqual(
            stats["mapped"], stats["coverage"]["full"] + stats["coverage"]["partial"]
        )
        for subtopic in self.domain_map.subtopics():
            if subtopic.lessons:
                self.assertNotEqual(subtopic.coverage, "none")
            else:
                self.assertEqual(subtopic.coverage, "none")

    def test_gaps_include_domains_outside_the_academy_tracks(self):
        gaps = {
            subtopic.id
            for subtopic in self.domain_map.subtopics()
            if not subtopic.lessons
        }
        self.assertEqual(len(gaps), 103)
        for subtopic_id in ("D01-01", "D02-03", "D10-13", "D20-01"):
            self.assertIn(subtopic_id, gaps)

    def test_source_records_the_intake_and_mapping_boundary(self):
        source = self.domain_map.source
        self.assertIn("full-depth", source["title"].lower())
        self.assertIn("qaz_education", source["locator"])
        self.assertIn("not", self.domain_map.mapping_note.lower())
        self.assertIn("224", self.domain_map.mapping_note)
        self.assertIn("121", self.domain_map.mapping_note)
        self.assertIn("103", self.domain_map.mapping_note)

    def test_report_states_that_none_is_not_a_curriculum_finding(self):
        text = format_domain_map(self.domain_map)
        self.assertIn("21 domains / 224 subtopics", text)
        self.assertIn("in-progress", text)
        self.assertIn("mapped: 121/224", text)
        self.assertIn("not proof", text)
        self.assertIn("D01  Human Development", text)

    def test_json_round_trip_is_deterministic(self):
        raw = json.loads(json.dumps(self.domain_map.to_dict()))
        again = DomainMap.from_dict(raw)
        self.assertEqual(again.to_dict(), self.domain_map.to_dict())

    def test_unknown_lesson_link_is_refused(self):
        raw = json.loads(DOMAINS_PATH.read_text(encoding="utf-8"))
        raw["domains"][0]["subtopics"][0]["lessons"] = ["NOPE-000"]
        raw["domains"][0]["subtopics"][0]["coverage"] = "partial"
        self.assertIn("domain.unknown_lesson", self.codes(DomainMap.from_dict(raw)))

    def test_lesson_link_with_none_coverage_is_refused(self):
        raw = json.loads(DOMAINS_PATH.read_text(encoding="utf-8"))
        raw["domains"][0]["subtopics"][0]["lessons"] = ["MATH-L0-01-01"]
        domain_map = DomainMap.from_dict(raw)
        self.assertIn("domain.coverage_mismatch", self.codes(domain_map))

    def test_too_many_lessons_is_refused(self):
        raw = json.loads(DOMAINS_PATH.read_text(encoding="utf-8"))
        raw["domains"][0]["subtopics"][0]["lessons"] = [
            "MATH-L0-01-01",
            "MATH-L0-01-02",
            "MATH-L0-01-03",
            "MATH-L0-02-01",
        ]
        raw["domains"][0]["subtopics"][0]["coverage"] = "full"
        self.assertIn("domain.too_many_lessons", self.codes(DomainMap.from_dict(raw)))

    def test_missing_domain_or_subtopic_is_refused(self):
        raw = json.loads(DOMAINS_PATH.read_text(encoding="utf-8"))
        raw["domains"] = raw["domains"][:-1]
        self.assertIn("domain.count", self.codes(DomainMap.from_dict(raw)))
        raw["domains"][0]["subtopics"] = raw["domains"][0]["subtopics"][:-1]
        self.assertIn("domain.subtopic_count", self.codes(DomainMap.from_dict(raw)))


if __name__ == "__main__":
    unittest.main()
