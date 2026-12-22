"""SH-051: the terminal package is the only PTY authority.

``terminal_ownership.scan`` is exercised against the live tree and against
small fixtures. The live-tree assertions are deliberately strict: the only
production file that allocates a PTY is ``terminal/session.py``; tests inside
the package may allocate one to drive a real child. A second production owner
would fail this suite even though it is still inside ``stitchreaperos/``.
"""

from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.dev.terminal_ownership import scan

ROOT = Path(__file__).resolve().parents[2]
CHECKER = ROOT / "scripts" / "check_terminal_ownership.py"


class TestLiveTree(unittest.TestCase):
    def test_no_pty_code_outside_the_terminal_package(self) -> None:
        result = scan(ROOT)
        self.assertEqual(result.violations, ())
        self.assertGreater(result.scanned, 400)

    def test_session_py_is_the_only_production_owner(self) -> None:
        result = scan(ROOT)
        production = [
            path for path in result.owner_files if "/tests/" not in path
        ]
        self.assertEqual(production, ["stitchreaperos/terminal/session.py"])

    def test_owner_report_names_the_real_pty_user(self) -> None:
        result = scan(ROOT)
        self.assertIn("stitchreaperos/terminal/session.py", result.owner_files)


class TestDetection(unittest.TestCase):
    def setUp(self) -> None:
        self._temporary = tempfile.TemporaryDirectory()
        self.root = Path(self._temporary.name)

    def tearDown(self) -> None:
        self._temporary.cleanup()

    def write(self, relative: str, text: str) -> Path:
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        return path

    def violations(self):
        return scan(self.root).violations

    def test_import_pty_outside_the_owner_is_a_violation(self) -> None:
        self.write("desktop/host.py", "import pty\n\nsession = pty.openpty()\n")
        found = self.violations()
        self.assertEqual(found[0].path, "desktop/host.py")
        self.assertEqual(found[0].line, 1)
        self.assertIn("imports pty", found[0].detail)
        self.assertTrue(any("references pty.openpty" in item.detail for item in found))

    def test_os_forkpty_call_is_a_violation(self) -> None:
        self.write("ue5/tools/probe.py", "import os\n\npid, fd = os.forkpty()\n")
        found = self.violations()
        self.assertEqual([item.path for item in found], ["ue5/tools/probe.py"])
        self.assertIn("references os.forkpty", found[0].detail)

    def test_from_pty_import_is_a_violation(self) -> None:
        self.write("desktop/probe.py", "from pty import openpty\n")
        found = self.violations()
        self.assertEqual(found[0].path, "desktop/probe.py")
        self.assertIn("imports from pty", found[0].detail)

    def test_native_allocator_is_a_violation(self) -> None:
        self.write("ue5/Source/PtyProbe.cpp", "int pid = forkpty(&fd, NULL, NULL, NULL);\n")
        found = self.violations()
        self.assertEqual(found[0].path, "ue5/Source/PtyProbe.cpp")
        self.assertIn("forkpty", found[0].detail)

    def test_node_pty_is_a_violation(self) -> None:
        self.write("desktop/pty.js", "const pty = require('node-pty');\n")
        found = self.violations()
        self.assertEqual(found[0].path, "desktop/pty.js")
        self.assertIn("node-pty", found[0].detail)

    def test_comments_strings_and_docstrings_do_not_count(self) -> None:
        self.write(
            "desktop/probe.py",
            '"""A docstring mentioning import pty and os.forkpty."""\n'
            "# import pty; os.forkpty()\n"
            'note = "os.openpty is not called here"\n',
        )
        self.write(
            "ue5/Source/PtyProbe.cpp",
            "// forkpty is a comment\n"
            "/* openpty is also a comment */\n"
            "int value = 0;\n",
        )
        self.write("desktop/host.js", "// node-pty is not used\nconst value = 1;\n")
        self.assertEqual(self.violations(), ())

    def test_files_inside_the_owner_are_allowed(self) -> None:
        self.write("stitchreaperos/terminal/session.py", "import pty\n")
        self.write("stitchreaperos/tests/test_session.py", "import pty\n")
        result = scan(self.root)
        self.assertEqual(result.violations, ())
        self.assertEqual(
            result.owner_files,
            (
                "stitchreaperos/terminal/session.py",
                "stitchreaperos/tests/test_session.py",
            ),
        )

    def test_separate_qaz_gemstone_product_is_excluded(self) -> None:
        self.write("qaz_gemstone/app/src/main/cpp/qaz_pty_core.cpp", "int pid = forkpty(&fd, 0, 0, 0);\n")
        self.write("desktop/host.py", "import pty\n")
        result = scan(self.root)
        self.assertEqual([item.path for item in result.violations], ["desktop/host.py"])

    def test_frozen_snapshots_are_evidence(self) -> None:
        self.write("v5.2.0/stitchreaperos/terminal/session.py", "import pty\n")
        self.write("v0.4.0/stitchreaperos/terminal/session.py", "import pty\n")
        result = scan(self.root)
        self.assertEqual(result.violations, ())
        self.assertEqual(result.scanned, 0)

    def test_syntax_error_outside_the_owner_is_a_failure(self) -> None:
        self.write("desktop/broken.py", "def broken(:\n")
        found = self.violations()
        self.assertEqual(found[0].path, "desktop/broken.py")
        self.assertIn("cannot parse Python", found[0].detail)


class TestCommand(unittest.TestCase):
    def run_checker(self, root: Path) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(CHECKER), "--root", str(root)],
            cwd=ROOT,
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_clean_fixture_exits_zero(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = self.run_checker(Path(tmp))
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("terminal ownership: ok", result.stdout)
        self.assertIn("0 owner file(s)", result.stdout)

    def test_violation_exits_one_and_names_the_file(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "desktop").mkdir()
            (root / "desktop" / "host.py").write_text("import pty\n", encoding="utf-8")
            result = self.run_checker(root)
        self.assertEqual(result.returncode, 1)
        self.assertIn("terminal ownership: FAIL", result.stdout)
        self.assertIn("desktop/host.py:1: imports pty", result.stdout)


if __name__ == "__main__":
    unittest.main()
