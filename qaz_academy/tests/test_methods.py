"""Tests — method records must carry evidence and resolve to real lessons."""
from __future__ import annotations

import json
import unittest

from qaz_academy import load_catalog
from qaz_academy.methods import (
    METHODS_PATH,
    MethodCatalog,
    format_methods,
    load_methods,
    validate_methods,
)


class TestMethodRecords(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.catalog = load_methods(cls.academy)

    def codes(self, catalog):
        return {issue.code for issue in validate_methods(catalog, self.academy)}

    def test_pilot_has_eight_records_and_all_are_candidates(self):
        stats = self.catalog.stats()
        self.assertEqual(stats["records"], 8)
        self.assertEqual(stats["statuses"]["candidate"], 8)
        self.assertEqual(stats["statuses"]["supported"], 0)
        self.assertEqual(stats["pilots"], 5)
        self.assertEqual(stats["candidates"], 3)
        self.assertEqual(stats["mapped"], 1)
        self.assertEqual(stats["unmapped"], 7)
        self.assertEqual(stats["lessons_used"], 1)

    def test_records_carry_evidence_and_an_honest_mapping_state(self):
        mapped = 0
        for record in self.catalog.records:
            with self.subTest(record=record.id):
                self.assertTrue(record.claim)
                self.assertTrue(record.evidence)
                self.assertTrue(record.source_target)
                self.assertTrue(record.provenance.startswith("notion:"))
                self.assertIn(record.review_status, {"Pilot", "Candidate"})
                expected = "mapped" if record.used_by else "unmapped"
                self.assertEqual(record.to_dict()["mapping_status"], expected)
                mapped += bool(record.used_by)
        self.assertEqual(mapped, 1)

    def test_every_used_by_lesson_exists(self):
        lessons = self.academy.lesson_map()
        for record in self.catalog.records:
            for lesson_id in record.used_by:
                self.assertIn(lesson_id, lessons, record.id)

    def test_source_is_the_notion_pilot(self):
        self.assertIn("Method Catalog Pilot", self.catalog.source["title"])
        self.assertIn("notion", self.catalog.source["locator"].lower())
        self.assertIn("pilot hypotheses", self.catalog.to_dict()["source"]["note"].lower())

    def test_format_reports_status_and_evidence(self):
        text = format_methods(self.catalog)
        self.assertIn("8 record(s)", text)
        self.assertIn("MTH-0001  Worked Examples + Fading", text)
        self.assertIn("candidate / Pilot", text)
        self.assertIn("evidence:", text)
        self.assertIn("provenance: notion:", text)

    def test_missing_evidence_is_refused(self):
        raw = json.loads(METHODS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["evidence"] = "TBD"
        self.assertIn("method.evidence", self.codes(MethodCatalog.from_dict(raw)))

    def test_provenance_must_name_a_source(self):
        for value in ("", "elsewhere"):
            with self.subTest(provenance=value):
                raw = json.loads(METHODS_PATH.read_text(encoding="utf-8"))
                raw["records"][0]["provenance"] = value
                self.assertIn(
                    "method.provenance",
                    self.codes(MethodCatalog.from_dict(raw)),
                )

    def test_unknown_lesson_is_refused(self):
        raw = json.loads(METHODS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["used_by"] = ["NOPE-000"]
        self.assertIn("method.unknown_lesson", self.codes(MethodCatalog.from_dict(raw)))

    def test_empty_mapping_is_explicit_and_allowed(self):
        raw = json.loads(METHODS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["used_by"] = []
        catalog = MethodCatalog.from_dict(raw)
        self.assertNotIn("method.used_by", self.codes(catalog))
        self.assertEqual(catalog.records[0].to_dict()["mapping_status"], "unmapped")

    def test_invalid_status_is_refused(self):
        raw = json.loads(METHODS_PATH.read_text(encoding="utf-8"))
        raw["records"][0]["status"] = "probably"
        self.assertIn("method.status", self.codes(MethodCatalog.from_dict(raw)))


if __name__ == "__main__":
    unittest.main()
