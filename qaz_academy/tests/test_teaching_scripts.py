"""The teaching scripts name a real lesson and its real pack; nothing is orphaned."""
from __future__ import annotations

import json
import re
import unittest
from pathlib import Path

from qaz_academy import load_catalog

PACKAGE = Path(__file__).resolve().parents[1]
ROOT = PACKAGE.parent
TEACHING = PACKAGE / "data" / "teaching"
PACKS = PACKAGE / "lessons" / "mathematics"
CATALOG = PACKAGE / "data" / "academy.json"
MATHEMATICS_SOURCE = ROOT / "scripts" / "qaz_mathematics.py"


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
                self.assertGreaterEqual(len(data["worked"]), 4)
                for worked in data["worked"]:
                    self.assertTrue(worked["steps"])
                    self.assertTrue(worked["answer"].strip())
                self.assertGreaterEqual(len(data["practice"]), 4)
                for item in data["practice"]:
                    self.assertTrue(item["answers"], item["prompt"])
                    self.assertTrue(item["hint"].strip(), item["prompt"])
                self.assertTrue(data["check"]["prompt"].strip())
                self.assertTrue(data["check"]["answers"])
                self.assertTrue(data["check"]["hint"].strip())

    def test_audited_symbolic_corrections_stay_aligned(self):
        """The corrected audit claims must survive in every generated form."""
        claims = {
            "MATH-L0-01-01": {
                "required": ("3,508", "3,058"),
                "forbidden": ("35,008",),
            },
            "MATH-L5-03-03": {
                "required": ("start from n even and conclude n^3 even",),
                "forbidden": (
                    "every even integer is a cube",
                    "every even number is a cube",
                ),
            },
        }
        shared = {
            "generator": MATHEMATICS_SOURCE.read_text(encoding="utf-8"),
            "catalog": CATALOG.read_text(encoding="utf-8"),
        }

        for lesson_id, claim in claims.items():
            artifacts = {
                **shared,
                "teaching script": (TEACHING / f"{lesson_id}.json").read_text(
                    encoding="utf-8"
                ),
                "pack": (PACKS / f"{lesson_id}.md").read_text(encoding="utf-8"),
            }
            for artifact, text in artifacts.items():
                with self.subTest(lesson=lesson_id, artifact=artifact):
                    for phrase in claim["required"]:
                        self.assertIn(phrase, text)
                    for phrase in claim["forbidden"]:
                        self.assertNotIn(phrase, text)

    def test_mathematics_packs_have_no_literal_paragraph_markers(self):
        pack_root = Path(__file__).resolve().parents[1] / "lessons" / "mathematics"
        for path in sorted(pack_root.glob("MATH-*.md")):
            with self.subTest(pack=path.name):
                self.assertNotIn(
                    r"\n\n",
                    path.read_text(encoding="utf-8"),
                    f"{path.name} contains literal escaped paragraph markers",
                )

    def test_mathematics_packs_have_four_labelled_examples(self):
        pack_root = Path(__file__).resolve().parents[1] / "lessons" / "mathematics"
        for path in sorted(pack_root.glob("MATH-*.md")):
            with self.subTest(pack=path.name):
                text = path.read_text(encoding="utf-8")
                section = re.search(
                    r"## 5\. Work(?:ed|ing) example\s*(.*?)\n## 6\.", text, re.S
                )
                self.assertIsNotNone(section, f"{path.name} has no worked-example section")
                labels = re.findall(r"\*\*Example\s+\d+\b", section.group(1))
                self.assertEqual(
                    len(labels),
                    4,
                    f"{path.name} has {len(labels)} labelled examples, expected 4",
                )


if __name__ == "__main__":
    unittest.main()
