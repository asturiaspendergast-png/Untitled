"""Tests for the documentation generation modes and the drift gate."""

from __future__ import annotations

import contextlib
import io
import os
import re
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

DOCS = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DOCS))

import build_all  # noqa: E402
import build_volumes  # noqa: E402


class BuildAllModeTests(unittest.TestCase):
    def _main(self, argv, **patches):
        defaults = {
            "report_unstaged": mock.patch.object(
                build_all.build_volumes, "report_unstaged", return_value=True
            ),
            "current": mock.patch.object(build_all, "_current", return_value=True),
        }
        defaults.update(patches)
        for patcher in defaults.values():
            patcher.start()
            self.addCleanup(patcher.stop)
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            status = build_all.main(argv)
        return status, out.getvalue()

    def test_strict_mode_refuses_a_dirty_tracked_input_before_rendering(self) -> None:
        with mock.patch.object(
            build_volumes,
            "unstaged_paths",
            return_value=["docs/000_START_HERE.md"],
        ):
            out = io.StringIO()
            with contextlib.redirect_stdout(out):
                self.assertFalse(build_volumes.report_unstaged(strict=True))
        self.assertIn("docs/000_START_HERE.md", out.getvalue())
        self.assertIn("Stage or stash", out.getvalue())

        guard = mock.patch.object(
            build_all.build_volumes, "report_unstaged", return_value=False
        )
        current = mock.patch.object(build_all, "_current")
        with guard as guard_mock, current as current_mock:
            with contextlib.redirect_stdout(io.StringIO()):
                status = build_all.main(["--check", "--strict"])
        self.assertEqual(status, 1)
        guard_mock.assert_called_once_with(strict=True)
        current_mock.assert_not_called()

    def test_ci_defaults_to_strict_and_explicit_working_tree_overrides(self) -> None:
        with mock.patch.dict(os.environ, {"CI": "true"}, clear=False):
            guard = mock.patch.object(
                build_all.build_volumes, "report_unstaged", return_value=False
            )
            with guard as guard_mock:
                with contextlib.redirect_stdout(io.StringIO()):
                    status = build_all.main(["--check"])
            self.assertEqual(status, 1)
            guard_mock.assert_called_once_with(strict=True)

        with mock.patch.dict(os.environ, {"CI": "true"}, clear=False):
            guard = mock.patch.object(
                build_all.build_volumes, "report_unstaged", return_value=True
            )
            with mock.patch.object(build_all, "_current", return_value=True), guard as guard_mock:
                with contextlib.redirect_stdout(io.StringIO()):
                    status = build_all.main(["--check", "--working-tree"])
            self.assertEqual(status, 0)
            guard_mock.assert_called_once_with(strict=False)

    def test_working_tree_mode_warns_and_still_fails_on_stale_parts(self) -> None:
        guard = mock.patch.object(
            build_all.build_volumes, "report_unstaged", return_value=True
        )
        with mock.patch.object(build_all, "_current", return_value=False), guard as guard_mock:
            with contextlib.redirect_stdout(io.StringIO()):
                status = build_all.main(["--check", "--working-tree"])
        self.assertEqual(status, 1)
        guard_mock.assert_called_once_with(strict=False)

    def test_working_tree_mode_renders_the_current_generated_set(self) -> None:
        with mock.patch.object(
            build_all.build_volumes, "report_unstaged", return_value=True
        ):
            with contextlib.redirect_stdout(io.StringIO()):
                status = build_all.main(["--check", "--working-tree"])
        self.assertEqual(status, 0)
        for relative in (
            "V03_trees/V03.01_working_tree.md",
            "V04_files/V04.01_summary_by_area.md",
            "V15_academy/V15.01_languages_l0.md",
            "V100_indexes/V100.01_document_index.md",
        ):
            self.assertTrue((build_all.build_volumes.OUT / relative).is_file(), relative)

    def test_document_index_lists_every_existing_docs_markdown_file(self) -> None:
        docs = Path(build_all.build_volumes.ROOT) / "docs"
        index = docs / "volumes" / "V100_indexes" / "V100.01_document_index.md"
        listed = set(re.findall(r"^\| `([^`]+\.md)` \|", index.read_text(encoding="utf-8"), re.M))
        actual = {path.relative_to(docs).as_posix() for path in docs.rglob("*.md")}
        self.assertEqual(actual - listed, set())


class DriftTests(unittest.TestCase):
    def setUp(self) -> None:
        self.folder = tempfile.TemporaryDirectory(prefix="build-volumes-")
        self.root = Path(self.folder.name)
        self.addCleanup(self.folder.cleanup)
        build_volumes.set_writing(True)
        build_volumes._RENDERED.clear()
        self.addCleanup(build_volumes.set_writing, True)
        self.addCleanup(build_volumes._RENDERED.clear)

    def test_a_stale_generated_part_fails_even_in_generator_mode(self) -> None:
        with mock.patch.object(build_volumes, "ROOT", self.root), mock.patch.object(
            build_volumes, "OUT", self.root / "docs" / "volumes"
        ):
            path = build_volumes.write("V03_trees/test.md", "# Test", "body")
            self.assertTrue(path.is_file())
            path.write_text("stale\n", encoding="utf-8")
            build_volumes.set_writing(False)
            build_volumes._RENDERED.clear()
            build_volumes.write("V03_trees/test.md", "# Test", "body")
            out = io.StringIO()
            with contextlib.redirect_stdout(out):
                status = build_volumes.report([path])
        self.assertEqual(status, 1)
        self.assertIn("differs", out.getvalue())


if __name__ == "__main__":
    unittest.main()
