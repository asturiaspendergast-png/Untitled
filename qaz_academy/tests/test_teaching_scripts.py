"""The teaching scripts name a real lesson and its real pack; nothing is orphaned."""
from __future__ import annotations

import json
import unittest
from pathlib import Path

from qaz_academy import load_catalog

TEACHING = Path(__file__).resolve().parents[1] / "data" / "teaching"


class TeachingScriptTest(unittest.TestCase):
    def test_every_script_describes_a_catalog_lesson(self):
        catalog = load_catalog()
        by_id = {lesson.id: lesson for lesson in catalog.lessons()}
        scripts = sorted(TEACHING.glob("*.json"))
        self.assertTrue(scripts, "no teaching scripts found")

        for path in scripts:
            with self.subTest(script=path.name):
                data = json.loads(path.read_text(encoding="utf-8"))
                self.assertEqual(data["schema"], 1)
                lesson = by_id[data["id"]]
                self.assertEqual(data["title"], lesson.title)
                self.assertEqual(data["track"], "mathematics")
                self.assertEqual(data["citation"], f"file:{lesson.deep}")
                self.assertTrue(data["opening"].strip())
                self.assertGreaterEqual(len(data["worked"]), 1)
                for worked in data["worked"]:
                    self.assertTrue(worked["steps"])
                    self.assertTrue(worked["answer"].strip())
                self.assertGreaterEqual(len(data["practice"]), 2)
                for item in data["practice"]:
                    self.assertTrue(item["answers"], item["prompt"])
                    self.assertTrue(item["hint"].strip(), item["prompt"])
                self.assertTrue(data["check"]["prompt"].strip())
                self.assertTrue(data["check"]["answers"])
                self.assertTrue(data["check"]["hint"].strip())


if __name__ == "__main__":
    unittest.main()
