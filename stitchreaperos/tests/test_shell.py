"""StitchRIP: builtins, history, palettes, external commands."""
from __future__ import annotations

import io
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from stitchreaperos.terminal.config import Config
from stitchreaperos.terminal.shell import PALETTES, Shell


class ShellCase(unittest.TestCase):
    def setUp(self):
        self.home = tempfile.mkdtemp(prefix="stitchrip-")
        self.previous = os.getcwd()
        os.chdir(self.home)
        self.environment = mock.patch.dict(os.environ, {"STITCHRIP_HOME": self.home})
        self.environment.start()
        self.out = io.StringIO()
        self.shell = Shell(out=self.out, err=self.out, banner=False,
                           config=Config(), home=Path(self.home), interactive=False)

    def tearDown(self):
        os.chdir(self.previous)
        self.environment.stop()
        shutil.rmtree(self.home, ignore_errors=True)

    def text(self) -> str:
        return self.out.getvalue()


class TestBuiltins(ShellCase):
    def test_ver_reports_name_and_version(self):
        self.assertEqual(self.shell.execute("ver"), 0)
        self.assertIn("StitchRIP", self.text())
        self.assertIn("StitchReaperOS", self.text())

    def test_help_lists_builtins_and_one_topic(self):
        self.shell.execute("help")
        self.assertIn("theme", self.text())
        self.shell.execute("help theme")
        self.assertIn("palettes", self.text())

    def test_echo_and_pwd(self):
        self.shell.execute("echo one two")
        self.assertIn("one two", self.text())
        self.shell.execute("pwd")
        self.assertIn(self.home, self.text())

    def test_theme_switches_and_rejects(self):
        self.assertEqual(self.shell.execute("theme matrix"), 0)
        self.assertEqual(self.shell.palette.name, "matrix")
        self.assertEqual(self.shell.config.palette, "matrix")
        self.assertEqual(self.shell.execute("theme nope"), 1)
        self.assertIn("unknown palette", self.text())

    def test_cd_moves_and_reports_failure(self):
        self.assertEqual(self.shell.execute("cd /"), 0)
        self.assertEqual(os.getcwd(), "/")
        self.assertEqual(self.shell.execute("cd /definitely/not/here"), 1)
        self.assertIn("cd:", self.text())

    def test_history_is_numbered(self):
        import re

        self.shell.run(["echo one", "echo two"])
        self.shell.execute("history")
        plain = re.sub(r"\x1b\[[0-9;]*m", "", self.text())
        self.assertIn("1  echo one", plain)
        self.assertIn("2  echo two", plain)

    def test_exit_sets_the_flag(self):
        self.shell.execute("exit")
        self.assertTrue(self.shell.should_exit)

    def test_clear_emits_erase_sequence(self):
        self.shell.execute("clear")
        self.assertIn("\x1b[2J\x1b[H", self.text())

    def test_empty_line_is_a_no_op(self):
        self.assertEqual(self.shell.execute("   "), 0)
        self.assertEqual(self.shell.history, [])

    def test_unbalanced_quotes_are_a_parse_error(self):
        self.assertEqual(self.shell.execute("echo 'unclosed"), 2)
        self.assertIn("parse:", self.text())


class TestExternal(unittest.TestCase):
    """External commands inherit stdio, so they are tested as a real process."""

    def run_shell(self, *lines: str) -> subprocess.CompletedProcess:
        command = [sys.executable, "-m", "stitchreaperos.terminal.shell", "--no-banner"]
        for line in lines:
            command += ["-c", line]
        with tempfile.TemporaryDirectory() as home:
            env = {**os.environ, "STITCHRIP_HOME": home}
            return subprocess.run(command, capture_output=True, text=True, timeout=30, env=env)

    def test_external_command_returns_its_code(self):
        result = self.run_shell("exit 7" if os.name == "nt" else "sh -c 'exit 7'")
        self.assertEqual(result.returncode, 7)

    def test_external_output_reaches_the_terminal(self):
        result = self.run_shell("printf external-hi")
        self.assertIn("external-hi", result.stdout)

    def test_pipe_and_redirect_go_to_the_host_shell(self):
        result = self.run_shell("printf 'a\\nb\\n' | wc -l")
        self.assertIn("2", result.stdout)

    def test_prompt_names_the_user_and_the_directory(self):
        with tempfile.TemporaryDirectory() as home:
            shell = Shell(out=io.StringIO(), banner=False, config=Config(),
                          home=Path(home), interactive=False)
        shell.user = "tester"
        prompt = shell.prompt()
        self.assertIn("tester", prompt)
        self.assertIn("$", prompt)
        self.assertIn(os.path.basename(os.getcwd()), prompt)


if __name__ == "__main__":
    unittest.main()
