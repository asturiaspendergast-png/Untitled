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
        self.assertIn("360 lessons", result.stdout)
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
