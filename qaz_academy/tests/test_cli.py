import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def run(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, "-m", "qaz_academy", *args],
        cwd=ROOT,
        text=True,
        capture_output=True,
        check=False,
    )


class TestCLI(unittest.TestCase):
    def test_stats(self):
        result = run("stats")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("374 lessons", result.stdout)
        self.assertIn("Languages", result.stdout)
        self.assertIn("Science", result.stdout)

    def test_validate(self):
        result = run("validate")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("0 error(s)", result.stdout)

    def test_search(self):
        result = run("search", "counterclaim")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("LANG-L2-02-03", result.stdout)

    def test_search_track_filter(self):
        result = run("search", "quantum", "--track", "science", "--level", "L5")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("SCI-L5-01-01", result.stdout)

    def test_show(self):
        result = run("show", "MATH-L4-01-03")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Optimisation and Related Rates", result.stdout)
        self.assertIn("WHAT", result.stdout)
        self.assertIn("PROVE", result.stdout)

    def test_show_full(self):
        result = run("show", "MATH-L4-01-03", "--full")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("## 13. Archive", result.stdout)

    def test_unknown_lesson(self):
        result = run("show", "NOPE-000")
        self.assertEqual(result.returncode, 2)
        self.assertIn("unknown lesson", result.stderr)

    def test_export_json_round_trip(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "export.json"
            result = run("export", str(path), "--format", "json")
            self.assertEqual(result.returncode, 0, result.stderr)
            data = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(data["version"], "5.2.0")
            self.assertEqual(len(data["tracks"]), 4)

    def test_catalogs(self):
        result = run("catalogs")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("374 knowledge", result.stdout)
        self.assertIn("374 skills", result.stdout)
        self.assertIn("121 methods", result.stdout)
        self.assertIn("4 roadmaps", result.stdout)
        self.assertIn("1118 typed edges", result.stdout)
        self.assertIn("integrity: 0 error(s)", result.stdout)

    def test_catalogs_json(self):
        result = run("catalogs", "--json")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["stats"]["nodes"], 873)
        self.assertEqual(data["stats"]["edges"], 1118)
        self.assertEqual(data["stats"]["edge_types"]["requires"], 370)

    def test_domains(self):
        result = run("domains")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("21 domains / 224 subtopics", result.stdout)
        self.assertIn("in-progress", result.stdout)
        self.assertIn("mapped: 121/224", result.stdout)
        self.assertIn("D01  Human Development", result.stdout)

    def test_domains_json(self):
        result = run("domains", "--json")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["stats"]["domains"], 21)
        self.assertEqual(data["stats"]["subtopics"], 224)
        self.assertEqual(data["stats"]["mapped"], 121)
        self.assertEqual(data["stats"]["unmapped"], 103)

    def test_domains_check(self):
        result = run("domains", "--check")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("224 subtopics", result.stdout)
        self.assertIn("121 mapped", result.stdout)
        self.assertIn("103 none", result.stdout)
        self.assertIn("0 error(s)", result.stdout)

    def test_methods(self):
        result = run("methods")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("8 record(s)", result.stdout)
        self.assertIn("MTH-0001  Worked Examples + Fading", result.stdout)

    def test_methods_json(self):
        result = run("methods", "--json")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["stats"]["records"], 8)
        self.assertEqual(data["stats"]["statuses"]["candidate"], 8)
        self.assertTrue(data["records"][0]["provenance"].startswith("notion:"))

    def test_methods_check(self):
        result = run("methods", "--check")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("8 records", result.stdout)
        self.assertIn("0 error(s)", result.stdout)

    def test_assessments(self):
        result = run("assessments")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("8 record(s)", result.stdout)
        self.assertIn("2/8 mapped", result.stdout)
        self.assertIn("6 unmapped", result.stdout)

    def test_assessments_json(self):
        result = run("assessments", "--json")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["stats"]["records"], 8)
        self.assertEqual(data["stats"]["mapped"], 2)
        self.assertEqual(data["stats"]["unmapped"], 6)

    def test_assessments_check(self):
        result = run("assessments", "--check")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("8 records", result.stdout)
        self.assertIn("2 mapped", result.stdout)
        self.assertIn("0 error(s)", result.stdout)

    def test_build(self):
        with tempfile.TemporaryDirectory() as tmp:
            site = Path(tmp) / "site.html"
            docs = Path(tmp) / "docs"
            result = run("build", "--site", str(site), "--docs", str(docs))
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertTrue(site.exists())
            self.assertTrue((docs / "CURRICULUM.md").exists())


if __name__ == "__main__":
    unittest.main()
