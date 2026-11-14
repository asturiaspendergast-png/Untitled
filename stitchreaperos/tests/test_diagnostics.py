"""Tests for the developer diagnostics hook (not the session runtime)."""

from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


class DiagnosticsTests(unittest.TestCase):
    def probe(self, body: str, directory: Path) -> subprocess.CompletedProcess[str]:
        preamble = textwrap.dedent(
            f"""
            import sys
            sys.path.insert(0, {str(ROOT)!r})
            from stitchreaperos.dev.diagnostics import install
            run = install("probe.py", directory={str(directory)!r})
            """
        ).strip()
        code = preamble + "\n" + textwrap.dedent(body).strip() + "\n"
        probe_path = directory / "probe.py"
        probe_path.write_text(code, encoding="utf-8")
        return subprocess.run(
            [sys.executable, str(probe_path)],
            cwd=ROOT,
            capture_output=True,
            text=True,
            timeout=30,
        )

    def read_records(self, directory: Path) -> list[dict]:
        path = directory / "script-diagnostics.jsonl"
        return [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines()]

    def test_clean_run_records_no_error_yet_found(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            result = self.probe("print('clean probe')", directory)
            self.assertEqual(result.returncode, 0, result.stderr)
            records = self.read_records(directory)
            self.assertEqual(len(records), 1)
            record = records[0]
            self.assertEqual(record["script"], "probe.py")
            self.assertEqual(record["status"], "no_error_yet_found")
            self.assertIn("probe.py no error yet found", record["message"])
            self.assertEqual(record["frames"], [])
            self.assertEqual(record["error_count"], 0)
            text = (directory / "script-diagnostics.log").read_text(encoding="utf-8")
            self.assertIn("probe.py no error yet found", text)

    def test_uncaught_error_records_line_and_traceback(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            result = self.probe(
                "def explode():\n    raise RuntimeError('boom')\nexplode()",
                directory,
            )
            self.assertNotEqual(result.returncode, 0)
            records = self.read_records(directory)
            self.assertEqual(len(records), 1)
            record = records[0]
            self.assertEqual(record["status"], "error")
            self.assertEqual(record["exception"]["type"], "RuntimeError")
            self.assertIn("boom", record["exception"]["message"])
            self.assertTrue(record["frames"])
            last = record["frames"][-1]
            self.assertEqual(last["function"], "explode")
            self.assertIn("raise RuntimeError", last["source"])
            self.assertIn("RuntimeError: boom", record["traceback"])
            self.assertIn("probe.py failed", record["message"])

    def test_handled_error_wins_at_close(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            result = self.probe(
                "run.record_error('validation failed')\n",
                directory,
            )
            self.assertEqual(result.returncode, 0, result.stderr)
            records = self.read_records(directory)
            self.assertEqual(len(records), 1)
            self.assertEqual(records[0]["status"], "error")
            self.assertIn("validation failed", records[0]["exception"]["message"])


if __name__ == "__main__":
    unittest.main()
