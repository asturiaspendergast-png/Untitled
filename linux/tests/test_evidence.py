from __future__ import annotations

import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
EVIDENCE = LINUX / "scripts" / "evidence.py"
FIXTURE = LINUX / "tests" / "fixtures" / "e4-session-complete"


def run_report(root: Path) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [sys.executable, str(EVIDENCE), "--root", str(root)],
        capture_output=True,
        text=True,
        timeout=60,
    )


class EvidenceReportTests(unittest.TestCase):
    def setUp(self) -> None:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.tmp = Path(temporary.name)
        self.root = self.tmp / "linux"
        self.root.mkdir()

    def l4_level(self, output: str) -> str:
        match = re.search(r"(?m)^L4\s+Session and payload proof\s+(\S+)", output)
        if match is None:
            self.fail(f"no L4 row in:\n{output}")
        return match.group(1)

    def make_bundle(self) -> Path:
        bundle = (
            self.tmp
            / "applications"
            / "evidence"
            / "2026-12-02-gnome-uefi-e4"
        )
        bundle.parent.mkdir(parents=True)
        shutil.copytree(FIXTURE, bundle)
        return bundle

    def test_next_gate_names_g_l1_on_debian_13_8(self) -> None:
        result = subprocess.run(
            [sys.executable, str(EVIDENCE)],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn(
            "Next gate: G-L1 — three ISOs and checksums on a Debian 13.8 amd64 root host.",
            result.stdout,
        )
        self.assertNotIn("Debian 13.7", result.stdout)

    def test_l4_is_e0_without_an_evidence_folder(self) -> None:
        result = run_report(self.root)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.l4_level(result.stdout), "E0")
        self.assertIn("0 dated E4 bundle(s)", result.stdout)

    def test_l4_is_e4_with_a_complete_dated_bundle(self) -> None:
        self.make_bundle()
        result = run_report(self.root)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.l4_level(result.stdout), "E4")
        self.assertIn(
            "2026-12-02-gnome-uefi-e4: session.md + 10/10 screenshots",
            result.stdout,
        )

    def test_l4_is_e0_when_a_screenshot_is_missing(self) -> None:
        bundle = self.make_bundle()
        (bundle / "03-gem.png").unlink()
        result = run_report(self.root)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.l4_level(result.stdout), "E0")
        self.assertIn("none complete", result.stdout)


if __name__ == "__main__":
    unittest.main()
