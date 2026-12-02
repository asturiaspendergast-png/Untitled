from __future__ import annotations

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
CHECKER = LINUX / "scripts" / "session_evidence.py"
FIXTURE = LINUX / "tests" / "fixtures" / "e4-session-complete"


def run_checker(bundle: Path) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [sys.executable, str(CHECKER), "--bundle", str(bundle)],
        capture_output=True,
        text=True,
        timeout=30,
        cwd=LINUX,
    )


class SessionEvidenceTests(unittest.TestCase):
    def setUp(self) -> None:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.tmp = Path(temporary.name)
        self.bundle = self.tmp / "e4-session-complete"
        shutil.copytree(FIXTURE, self.bundle)

    def output(self, result: subprocess.CompletedProcess[str]) -> str:
        return result.stdout + result.stderr

    def edit_notes(self, old: str, new: str) -> None:
        path = self.bundle / "session.md"
        text = path.read_text(encoding="utf-8")
        self.assertIn(old, text)
        path.write_text(text.replace(old, new, 1), encoding="utf-8")

    def test_complete_fixture_passes(self) -> None:
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 0, self.output(result))
        self.assertIn("10/10 items pass", result.stdout)
        self.assertIn("shape only", result.stdout)

    def test_empty_directory_is_rejected(self) -> None:
        empty = self.tmp / "empty-bundle"
        empty.mkdir()
        result = run_checker(empty)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("missing session.md", self.output(result))
        self.assertIn("missing screenshot for OS-L-037: 01-desktop.png", self.output(result))

    def test_partial_bundle_names_the_missing_item(self) -> None:
        (self.bundle / "03-gem.png").unlink()
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("missing screenshot for OS-L-039: 03-gem.png", self.output(result))

    def test_misnamed_screenshot_is_rejected(self) -> None:
        (self.bundle / "03-gem.png").rename(self.bundle / "03-Gem.png")
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("missing screenshot for OS-L-039: 03-gem.png", self.output(result))
        self.assertIn("misnamed screenshot 03-Gem.png", self.output(result))

    def test_missing_note_field_is_rejected(self) -> None:
        self.edit_notes("- host: fixture (synthetic; not a host run)\n", "")
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("missing required field 'host'", self.output(result))

    def test_blank_note_field_is_rejected(self) -> None:
        self.edit_notes(
            "- host: fixture (synthetic; not a host run)",
            "- host:   ",
        )
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("blank required field 'host'", self.output(result))

    def test_blank_observation_is_rejected(self) -> None:
        self.edit_notes("| fixture desktop visible after login", "|   ")
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("OS-L-037 observation is blank", self.output(result))

    def test_non_png_payload_is_rejected(self) -> None:
        (self.bundle / "03-gem.png").write_bytes(b"not a png\n" * 200)
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("03-gem.png: not a PNG", self.output(result))

    def test_bundle_field_must_match_directory(self) -> None:
        self.edit_notes("- bundle: e4-session-complete", "- bundle: some-other-run")
        result = run_checker(self.bundle)
        self.assertEqual(result.returncode, 1, self.output(result))
        self.assertIn("does not match directory name", self.output(result))


if __name__ == "__main__":
    unittest.main()
