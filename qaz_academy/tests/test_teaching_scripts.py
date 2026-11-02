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
CLAIMS = PACKAGE / "tests" / "data" / "math_claim_registry.json"


def _load_claim_registry() -> dict:
    return json.loads(CLAIMS.read_text(encoding="utf-8"))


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

    def test_math_claim_registry_is_well_formed(self):
        registry = _load_claim_registry()
        self.assertEqual(registry["schema"], 1)
        claims = registry["claims"]
        self.assertTrue(claims, "claim registry is empty")
        catalog = {lesson.id for lesson in load_catalog().lessons()}
        seen: set[str] = set()
        required_keys = {
            "id",
            "lesson",
            "example",
            "summary",
            "required",
            "forbidden",
        }

        for index, claim in enumerate(claims):
            label = claim.get("id", index) if isinstance(claim, dict) else index
            with self.subTest(claim=label):
                self.assertIsInstance(claim, dict)
                self.assertTrue(required_keys <= set(claim))
                self.assertIsInstance(claim["id"], str)
                self.assertTrue(claim["id"].strip())
                self.assertNotIn(claim["id"], seen)
                seen.add(claim["id"])
                self.assertIsInstance(claim["lesson"], str)
                self.assertIn(claim["lesson"], catalog)
                self.assertIsInstance(claim["example"], int)
                self.assertGreaterEqual(claim["example"], 1)
                self.assertIsInstance(claim["summary"], str)
                self.assertTrue(claim["summary"].strip())

                teaching = json.loads(
                    (TEACHING / f"{claim['lesson']}.json").read_text(
                        encoding="utf-8"
                    )
                )
                self.assertLessEqual(claim["example"], len(teaching["worked"]))

                for field in ("required", "forbidden"):
                    self.assertIsInstance(claim[field], list)
                    self.assertEqual(len(claim[field]), len(set(claim[field])))
                    for phrase in claim[field]:
                        self.assertIsInstance(phrase, str)
                        self.assertTrue(phrase.strip())
                self.assertGreaterEqual(len(claim["required"]), 1)
                self.assertFalse(
                    set(claim["required"]) & set(claim["forbidden"])
                )

    def test_audited_math_claims_stay_aligned(self):
        """Every registered claim must survive in every generated form."""
        registry = _load_claim_registry()
        shared = {
            "generator": MATHEMATICS_SOURCE.read_text(encoding="utf-8"),
            "catalog": CATALOG.read_text(encoding="utf-8"),
        }

        for claim in registry["claims"]:
            lesson_id = claim["lesson"]
            artifacts = {
                **shared,
                "teaching script": (
                    TEACHING / f"{lesson_id}.json"
                ).read_text(encoding="utf-8"),
                "pack": (PACKS / f"{lesson_id}.md").read_text(encoding="utf-8"),
            }
            for artifact, text in artifacts.items():
                with self.subTest(claim=claim["id"], artifact=artifact):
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
