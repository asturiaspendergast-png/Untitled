#!/usr/bin/env python3
"""Negative tests for the project-volume map in ``check_plan.py``.

Each test copies the planning set to a temporary directory, changes only the
project-volume map in that copy, and runs the copied checker. The real planning
set is never modified.

Run from the repository root:

    python3 documentation/tools/test_check_plan.py
"""

from __future__ import annotations

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

DOCS = Path(__file__).resolve().parent.parent
CHECKER = Path(__file__).with_name("check_plan.py")

VOLUME_ROW = (
    "| `V03_VERA_BISHOP` | VERA | "
    "[V03.00](volumes/V03_VERA_BISHOP/V03.00_ROADMAP.md) |"
)
PROJECT_ROW = (
    "| `V01_OPERATING_SYSTEMS` | OS-FUSION | "
    "[V01.05](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md) |"
)


class ProjectVolumeNegativeTests(unittest.TestCase):
    def setUp(self) -> None:
        self._temp = tempfile.TemporaryDirectory()
        self.temp = Path(self._temp.name)
        self.root = self.temp / "documentation"
        shutil.copytree(
            DOCS,
            self.root,
            ignore=shutil.ignore_patterns("test_check_plan.py", "__pycache__"),
        )
        for rel in (
            "linux/docs/04_BUILD_AND_TEST.md",
            "linux/docs/06_SMOKE_TEST.md",
            "linux/docs/builds/README.md",
        ):
            target = self.temp / rel
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(DOCS.parent / rel, target)
        self.index = self.root / "02_INDEX.md"

    def tearDown(self) -> None:
        self._temp.cleanup()

    def run_checker(self) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(self.root / "tools" / "check_plan.py")],
            cwd=self.temp,
            capture_output=True,
            text=True,
        )

    def edit_index(self, old: str, new: str) -> None:
        text = self.index.read_text(encoding="utf-8")
        self.assertIn(old, text)
        self.index.write_text(text.replace(old, new, 1), encoding="utf-8")

    def assert_failure(self, needle: str) -> None:
        result = self.run_checker()
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn(needle, output)

    def test_baseline_is_green(self) -> None:
        result = self.run_checker()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("OK files=", result.stdout)

    def test_missing_volume_row_fails(self) -> None:
        self.edit_index(VOLUME_ROW + "\n", "")
        self.assert_failure("volume V03_VERA_BISHOP has no project row")

    def test_missing_volume_directory_fails(self) -> None:
        shutil.rmtree(self.root / "volumes" / "V03_VERA_BISHOP")
        self.assert_failure("unknown volume in project map: V03_VERA_BISHOP")

    def test_duplicated_volume_row_fails(self) -> None:
        self.edit_index(VOLUME_ROW, VOLUME_ROW + "\n" + VOLUME_ROW)
        self.assert_failure(
            "duplicate project-volume row: V03_VERA_BISHOP/VERA"
        )

    def test_missing_project_row_fails(self) -> None:
        self.edit_index(PROJECT_ROW + "\n", "")
        self.assert_failure(
            "project OS-FUSION appears 0 times; expected once"
        )

    def test_duplicated_project_row_fails(self) -> None:
        self.edit_index(PROJECT_ROW, PROJECT_ROW + "\n" + PROJECT_ROW)
        self.assert_failure(
            "project OS-FUSION appears 2 times; expected once"
        )


if __name__ == "__main__":
    unittest.main(verbosity=2)
