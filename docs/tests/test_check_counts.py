"""Focused tests for ``docs/check_counts.py``.

The checker reads its source of truth from module-level paths. Each test builds
a small synthetic repository so the assertions do not depend on the current
catalog totals or on the real generated volumes.
"""
from __future__ import annotations

import contextlib
import importlib.util
import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest import mock

CHECKER_PATH = Path(__file__).resolve().parents[1] / "check_counts.py"
SPEC = importlib.util.spec_from_file_location("check_counts_under_test", CHECKER_PATH)
assert SPEC is not None and SPEC.loader is not None
check_counts = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(check_counts)


class CheckCountsCase(unittest.TestCase):
    """A synthetic checker tree with known modules, lessons, hours and tests."""

    def setUp(self) -> None:
        self.folder = tempfile.TemporaryDirectory(prefix="check-counts-")
        self.root = Path(self.folder.name)
        self.write_catalog(modules=12, lessons=34, minutes=100)
        self.write_test_matrix(100)
        self.paths = mock.patch.multiple(
            check_counts,
            ROOT=self.root,
            VOLUMES=self.root / "docs" / "volumes",
        )
        self.paths.start()

    def tearDown(self) -> None:
        self.paths.stop()
        self.folder.cleanup()

    def write_catalog(self, *, modules: int, lessons: int, minutes: int) -> None:
        payload = [{"lessons": []} for _ in range(modules)]
        payload[0]["lessons"] = [{"minutes": minutes} for _ in range(lessons)]
        path = self.root / "qaz_academy" / "data" / "academy.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"tracks": [{"modules": payload}]}), encoding="utf-8")

    def write_test_matrix(self, total: int) -> None:
        path = self.root / "docs" / "volumes" / "V100_indexes" / "V100.05_test_matrix.md"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(f"| **total** | **0** | **{total:,}** |\n", encoding="utf-8")

    def write_document(self, name: str, text: str) -> None:
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def run_main(self, *documents: str) -> tuple[int, str, str]:
        out = io.StringIO()
        err = io.StringIO()
        with mock.patch.object(check_counts, "DOCUMENTS", tuple(documents)):
            with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
                status = check_counts.main()
        return status, out.getvalue(), err.getvalue()


class TestCheckCounts(CheckCountsCase):
    def test_current_count_drift_reports_the_line_and_expected_total(self) -> None:
        self.write_document(
            "README.md",
            "QAZ Academy: 12 modules, 33 lessons, 56.7 learner hours.\n",
        )

        status, out, err = self.run_main("README.md")

        self.assertEqual(status, 1)
        self.assertEqual(out, "")
        self.assertIn(
            "README.md:1: lessons is 33; current is 34 (frozen: 360)",
            err,
        )
        self.assertEqual(err.count("README.md:1:"), 1)

    def test_frozen_snapshot_values_are_allowed(self) -> None:
        self.write_document(
            "README.md",
            "Frozen v5.2.0: 120 modules, 360 lessons, 357.8 learner hours.\n",
        )

        status, out, err = self.run_main("README.md")

        self.assertEqual(status, 0)
        self.assertEqual(err, "")
        self.assertEqual(
            out,
            "counts match: 12 modules, 34 lessons, 56.7 learner hours, "
            "100 tracked test functions\n",
        )

    def test_non_frozen_historical_values_are_rejected(self) -> None:
        self.write_document(
            "README.md",
            "Historical v5.1: 119 modules, 359 lessons, 357.7 learner hours.\n",
        )

        status, _, err = self.run_main("README.md")

        self.assertEqual(status, 1)
        for expected in (
            "README.md:1: modules is 119; current is 12 (frozen: 120)",
            "README.md:1: lessons is 359; current is 34 (frozen: 360)",
            "README.md:1: learner hours is 357.7; current is 56.7 (frozen: 357.8)",
        ):
            self.assertIn(expected, err)
        self.assertEqual(err.count("README.md:1:"), 3)

    def test_changelog_checks_only_the_unreleased_section(self) -> None:
        self.write_document(
            check_counts.CHANGELOG,
            "# QAZ Academy — version record\n"
            "\n"
            "## Unreleased — Release A\n"
            "\n"
            "12 modules, 34 lessons, 56.7 learner hours.\n"
            "\n"
            "## 5.4.93 — older release\n"
            "\n"
            "120 modules, 368 lessons, 357.8 learner hours.\n"
            "\n"
            "## 5.2.0 — frozen release\n"
            "\n"
            "120 modules, 360 lessons, 357.8 learner hours.\n",
        )

        status, out, err = self.run_main(check_counts.CHANGELOG)

        self.assertEqual(status, 0)
        self.assertEqual(err, "")
        self.assertIn("12 modules, 34 lessons, 56.7 learner hours", out)

    def test_changelog_drift_is_reported_in_the_unreleased_section(self) -> None:
        self.write_document(
            check_counts.CHANGELOG,
            "# QAZ Academy — version record\n"
            "\n"
            "## Unreleased — Release A\n"
            "\n"
            "12 modules, 33 lessons, 56.7 learner hours.\n"
            "\n"
            "## 5.4.93 — older release\n"
            "\n"
            "120 modules, 368 lessons, 357.8 learner hours.\n",
        )

        status, _, err = self.run_main(check_counts.CHANGELOG)

        self.assertEqual(status, 1)
        self.assertIn(
            "qaz_academy/CHANGELOG.md:5: lessons is 33; current is 34 (frozen: 360)",
            err,
        )
        self.assertNotIn("qaz_academy/CHANGELOG.md:9:", err)

    def test_malformed_catalog_is_rejected(self) -> None:
        path = self.root / "qaz_academy" / "data" / "academy.json"
        path.write_text("{", encoding="utf-8")

        status, out, err = self.run_main()

        self.assertEqual(status, 1)
        self.assertEqual(out, "")
        self.assertTrue(err.strip())

    def test_repeated_failure_output_is_identical(self) -> None:
        self.write_document(
            "README.md",
            "12 modules, 33 lessons, 56.7 learner hours. 100 tracked test functions.\n",
        )
        self.write_document(
            "CONTRIBUTING.md",
            "11 modules, 34 lessons, 56.7 learner hours. 99 tracked test functions.\n",
        )

        first = self.run_main("README.md", "CONTRIBUTING.md")
        second = self.run_main("README.md", "CONTRIBUTING.md")

        self.assertEqual(first, second)
        status, out, err = first
        self.assertEqual(status, 1)
        self.assertEqual(out, "")
        self.assertEqual(err.count("  README.md:1:"), 1)
        self.assertEqual(err.count("  CONTRIBUTING.md:1:"), 2)
        self.assertIn(
            "README.md:1: lessons is 33; current is 34 (frozen: 360)",
            err,
        )


if __name__ == "__main__":
    unittest.main()
