"""The bank is a sidecar: 67 drafts, each attached to a real lesson or to nothing."""

import csv
import json
import tempfile
import unittest
from pathlib import Path

from qaz_academy import load_catalog
from qaz_academy.bank import DRAFT_STATUS, BankError, load_bank

ROOT = Path(__file__).resolve().parents[2]
MAP = ROOT / "catalog" / "CI02_ID_MAP.csv"
DATA = ROOT / "qaz_academy" / "data" / "ci02_bank.json"


class BankTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.bank = load_bank()
        cls.academy = load_catalog()

    def test_summary(self):
        self.assertEqual(
            self.bank.summary(),
            {
                "items": 67,
                "mapped": 67,
                "unmapped": 0,
                "lessons": 47,
                "direct": 40,
                "related": 27,
                "none": 0,
            },
        )

    def test_every_item_is_still_a_draft(self):
        self.assertEqual({item.status for item in self.bank}, {DRAFT_STATUS})

    def test_mapped_items_point_at_real_lessons(self):
        known = self.academy.lesson_map()
        for item in self.bank.mapped:
            with self.subTest(item=item.ci02_id):
                self.assertIn(item.lesson_id, known)

    def test_unmapped_items_carry_no_lesson(self):
        for item in self.bank.unmapped:
            self.assertIsNone(item.lesson_id)

    def test_for_lesson_groups_by_lesson(self):
        items = self.bank.for_lesson("PROG-L1-02-02")
        self.assertEqual(
            {item.ci02_id for item in items},
            {"CI-02-SC-02-T-02", "CI-02-SC-05-T-01", "CI-02-SC-05-T-02"},
        )

    def test_map_file_agrees_with_the_bank(self):
        with MAP.open(encoding="utf-8") as handle:
            rows = {row["ci02_id"]: row for row in csv.DictReader(handle)}
        self.assertEqual(set(rows), {item.ci02_id for item in self.bank})
        for item in self.bank:
            with self.subTest(item=item.ci02_id):
                self.assertEqual(rows[item.ci02_id]["academy_lesson_id"] or None, item.lesson_id)
                self.assertEqual(rows[item.ci02_id]["basis"], item.basis)

    def _tampered(self, change) -> Path:
        payload = json.loads(DATA.read_text(encoding="utf-8"))
        change(payload)
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        path = Path(directory.name) / "bank.json"
        path.write_text(json.dumps(payload), encoding="utf-8")
        return path

    def test_loader_refuses_a_reviewed_claim(self):
        path = self._tampered(lambda payload: payload["items"][0].__setitem__("status", "reviewed"))
        with self.assertRaises(BankError):
            load_bank(path)

    def test_loader_refuses_an_unknown_lesson(self):
        def change(payload):
            item = next(entry for entry in payload["items"] if entry["basis"] != "none")
            item["lesson_id"] = "PROG-L9-99-99"

        path = self._tampered(change)
        with self.assertRaises(BankError):
            load_bank(path)

    def test_loader_refuses_a_count_mismatch(self):
        path = self._tampered(lambda payload: payload.__setitem__("count", 66))
        with self.assertRaises(BankError):
            load_bank(path)


if __name__ == "__main__":
    unittest.main()
