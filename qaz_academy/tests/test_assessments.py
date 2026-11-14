"""Tests — assessment designs must carry evidence and resolve only reviewed links."""
from __future__ import annotations

import copy
import json
import unittest

from qaz_academy import load_catalog, load_domains
from qaz_academy.assessments import (
    ASSESSMENTS_PATH,
    AssessmentCatalog,
    format_assessments,
    load_assessments,
    validate_assessments,
)


class TestAssessmentRecords(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.domains = load_domains(cls.academy)
        cls.catalog = load_assessments(cls.academy, cls.domains)

    def codes(self, catalog):
        return {
            issue.code
            for issue in validate_assessments(catalog, self.academy, self.domains)
        }

    def test_pilot_has_eight_records_and_two_reviewed_links(self):
        stats = self.catalog.stats()
        self.assertEqual(stats["records"], 8)
        self.assertEqual(stats["statuses"]["candidate"], 8)
        self.assertEqual(stats["statuses"]["supported"], 0)
        self.assertEqual(stats["pilots"], 8)
        self.assertEqual(stats["mapped"], 2)
        self.assertEqual(stats["unmapped"], 6)
        self.assertEqual(stats["lesson_links"], 2)
        self.assertEqual(stats["domain_links"], 1)
        self.assertEqual(stats["lessons_cited"], 2)
        self.assertEqual(stats["domains_cited"], 1)

    def test_records_carry_evidence_and_provenance(self):
        for record in self.catalog.records:
            with self.subTest(record=record.id):
                self.assertTrue(record.name)
                self.assertTrue(record.type)
                self.assertTrue(record.source_target)
                self.assertTrue(record.evidence)
                self.assertTrue(record.provenance.startswith("notion:"))
                self.assertEqual(record.status, "candidate")
                self.assertEqual(record.review_status, "Pilot")

    def test_mapping_state_is_explicit(self):
        mapped = {record.id for record in self.catalog.records if record.mapping_status() != "unmapped"}
        self.assertEqual(mapped, {"ASM-0004", "ASM-0008"})
        self.assertEqual(self.catalog.records[3].mapping_status(), "lesson")
        self.assertEqual(self.catalog.records[7].mapping_status(), "lesson+domain")

    def test_every_link_resolves(self):
        lessons = self.academy.lesson_map()
        subtopics = {
            subtopic.id: domain.id
            for domain in self.domains.domains
            for subtopic in domain.subtopics
        }
        for record in self.catalog.records:
            with self.subTest(record=record.id):
                if record.lesson:
                    self.assertIn(record.lesson, lessons)
                if record.subtopic:
                    self.assertIn(record.subtopic, subtopics)
                    self.assertEqual(subtopics[record.subtopic], record.domain)

    def test_source_is_the_notion_pilot(self):
        self.assertIn("Assessment Catalog Pilot", self.catalog.source["title"])
        self.assertIn("notion", self.catalog.source["locator"].lower())
        self.assertIn("not learner results", self.catalog.source["note"].lower())

    def test_report_has_the_real_counts(self):
        text = format_assessments(self.catalog)
        self.assertIn("8 record(s)", text)
        self.assertIn("learner results not stored", text)
        self.assertIn("2/8 mapped", text)
        self.assertIn("6 unmapped", text)
        self.assertIn("ASM-0001  Programming Foundations Diagnostic", text)
        self.assertIn("unmapped (no reviewed lesson or domain link)", text)

    def test_empty_store_is_allowed_and_reported(self):
        empty = AssessmentCatalog(
            schema=1,
            source=copy.deepcopy(self.catalog.source),
            mapping_note=self.catalog.mapping_note,
            records=[],
        )
        self.assertEqual(self.codes(empty), set())
        text = format_assessments(empty)
        self.assertIn("0 record(s)", text)
        self.assertIn("no assessment records have been ingested yet", text)

    def test_duplicate_id_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"].append(copy.deepcopy(raw["records"][0]))
        self.assertIn("assessment.duplicate_id", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_missing_evidence_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["evidence"] = ""
        codes = self.codes(AssessmentCatalog.from_dict(raw))
        self.assertIn("assessment.field", codes)

    def test_placeholder_evidence_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["evidence"] = "TODO"
        self.assertIn("assessment.evidence", self.codes(AssessmentCatalog.from_dict(raw)))
        raw["records"][0]["evidence"] = "TBD — fill this in later"
        self.assertIn("assessment.evidence", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_placeholder_provenance_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["provenance"] = "placeholder"
        self.assertIn("assessment.provenance", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_unknown_lesson_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["lesson"] = "NOPE-000"
        self.assertIn("assessment.unknown_lesson", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_unknown_domain_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["domain"] = "D99"
        self.assertIn("assessment.unknown_domain", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_unknown_subtopic_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["domain"] = "D06"
        raw["records"][0]["subtopic"] = "D06-99"
        self.assertIn("assessment.unknown_subtopic", self.codes(AssessmentCatalog.from_dict(raw)))

    def test_subtopic_without_domain_is_refused(self):
        raw = json.loads(ASSESSMENTS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["subtopic"] = "D06-03"
        self.assertIn("assessment.subtopic_domain", self.codes(AssessmentCatalog.from_dict(raw)))


if __name__ == "__main__":
    unittest.main()
