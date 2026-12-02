from __future__ import annotations

import os
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import welcome  # noqa: E402


class WelcomePageTests(unittest.TestCase):
    def setUp(self) -> None:
        self.text = welcome.PAGE.read_text(encoding="utf-8")

    def copy(self, text: str) -> Path:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        path = Path(temporary.name) / "welcome.html"
        path.write_text(text, encoding="utf-8")
        return path

    def test_page_links_the_three_guides_and_dismisses(self) -> None:
        self.assertEqual(welcome.check(), [])
        self.assertEqual(welcome.report()["links"], 3)
        self.assertTrue(welcome.report()["dismiss"])

    def test_external_link_is_rejected(self) -> None:
        text = self.text.replace('href="gem.html"', 'href="https://example.invalid/gem.html"')
        errors = welcome.check(self.copy(text))
        self.assertTrue(any("network" in error for error in errors), errors)

    def test_missing_vera_link_is_rejected(self) -> None:
        text = self.text.replace('href="vera.html"', 'href="#vera"')
        errors = welcome.check(self.copy(text))
        self.assertTrue(any("vera.html" in error for error in errors), errors)

    def test_missing_dismiss_control_is_rejected(self) -> None:
        text = self.text.replace('id="welcome-dismiss"', 'id="welcome"')
        errors = welcome.check(self.copy(text))
        self.assertTrue(any("dismiss" in error for error in errors), errors)

    def test_wrapper_opens_once_and_writes_marker(self) -> None:
        wrapper = LINUX / "overlay" / "usr" / "local" / "bin" / "stitchreaperos-welcome"
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            page = root / "welcome.html"
            page.write_text(self.text, encoding="utf-8")
            log = root / "browser.log"
            browser = root / "browser"
            browser.write_text(
                "#!/bin/sh\nprintf '%s\\n' \"$@\" >> \"$WELCOME_LOG\"\n",
                encoding="utf-8",
            )
            browser.chmod(browser.stat().st_mode | stat.S_IXUSR)
            environment = os.environ.copy()
            environment.update(
                {
                    "HOME": str(root / "home"),
                    "XDG_CONFIG_HOME": str(root / "config"),
                    "STITCHREAPEROS_WELCOME_PAGE": str(page),
                    "STITCHREAPEROS_WELCOME_BROWSER": str(browser),
                    "WELCOME_LOG": str(log),
                }
            )
            first = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            second = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            self.assertEqual(first.returncode, 0, first.stderr)
            self.assertEqual(second.returncode, 0, second.stderr)
            self.assertTrue((root / "config" / "stitchreaperos" / "welcome-shown").is_file())
            arguments = log.read_text(encoding="utf-8").splitlines()
            app_arguments = [arg for arg in arguments if arg.startswith("--app=")]
            self.assertEqual(app_arguments, ["--app=file://" + str(page)])

    def test_failed_launch_does_not_write_marker_or_suppress_retry(self) -> None:
        wrapper = LINUX / "overlay" / "usr" / "local" / "bin" / "stitchreaperos-welcome"
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            page = root / "welcome.html"
            page.write_text(self.text, encoding="utf-8")
            log = root / "browser.log"
            fail = root / "fail-launch"
            fail.write_text("1", encoding="utf-8")
            browser = root / "browser"
            browser.write_text(
                "#!/bin/sh\n"
                "printf '%s\\n' \"$@\" >> \"$WELCOME_LOG\"\n"
                "[ ! -e \"$WELCOME_FAIL\" ]\n",
                encoding="utf-8",
            )
            browser.chmod(browser.stat().st_mode | stat.S_IXUSR)
            environment = os.environ.copy()
            environment.update(
                {
                    "HOME": str(root / "home"),
                    "XDG_CONFIG_HOME": str(root / "config"),
                    "STITCHREAPEROS_WELCOME_PAGE": str(page),
                    "STITCHREAPEROS_WELCOME_BROWSER": str(browser),
                    "WELCOME_LOG": str(log),
                    "WELCOME_FAIL": str(fail),
                }
            )
            marker = root / "config" / "stitchreaperos" / "welcome-shown"
            first = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            self.assertNotEqual(first.returncode, 0, first.stderr)
            self.assertFalse(marker.exists())
            first_arguments = log.read_text(encoding="utf-8").splitlines()
            self.assertEqual(
                [arg for arg in first_arguments if arg.startswith("--app=")],
                ["--app=file://" + str(page)],
            )

            fail.unlink()
            second = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            self.assertEqual(second.returncode, 0, second.stderr)
            self.assertTrue(marker.is_file())
            arguments = log.read_text(encoding="utf-8").splitlines()
            self.assertEqual(
                [arg for arg in arguments if arg.startswith("--app=")],
                ["--app=file://" + str(page), "--app=file://" + str(page)],
            )

    def test_failed_xdg_open_does_not_write_marker_or_suppress_retry(self) -> None:
        wrapper = LINUX / "overlay" / "usr" / "local" / "bin" / "stitchreaperos-welcome"
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            page = root / "welcome.html"
            page.write_text(self.text, encoding="utf-8")
            log = root / "xdg-open.log"
            fail = root / "fail-launch"
            fail.write_text("1", encoding="utf-8")
            bin_dir = root / "bin"
            bin_dir.mkdir()
            opener = bin_dir / "xdg-open"
            opener.write_text(
                "#!/bin/sh\n"
                "printf '%s\\n' \"$@\" >> \"$WELCOME_LOG\"\n"
                "[ ! -e \"$WELCOME_FAIL\" ]\n",
                encoding="utf-8",
            )
            opener.chmod(opener.stat().st_mode | stat.S_IXUSR)
            environment = os.environ.copy()
            environment.update(
                {
                    "HOME": str(root / "home"),
                    "XDG_CONFIG_HOME": str(root / "config"),
                    "STITCHREAPEROS_WELCOME_PAGE": str(page),
                    "STITCHREAPEROS_WELCOME_BROWSER": "/nonexistent/stitchreaperos-browser",
                    "WELCOME_LOG": str(log),
                    "WELCOME_FAIL": str(fail),
                    "PATH": str(bin_dir) + os.pathsep + environment["PATH"],
                }
            )
            marker = root / "config" / "stitchreaperos" / "welcome-shown"
            first = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            self.assertNotEqual(first.returncode, 0, first.stderr)
            self.assertFalse(marker.exists())
            self.assertEqual(
                log.read_text(encoding="utf-8").splitlines(),
                ["file://" + str(page)],
            )

            fail.unlink()
            second = subprocess.run(
                ["sh", str(wrapper)], env=environment, capture_output=True, text=True
            )
            self.assertEqual(second.returncode, 0, second.stderr)
            self.assertTrue(marker.is_file())
            self.assertEqual(
                log.read_text(encoding="utf-8").splitlines(),
                ["file://" + str(page), "file://" + str(page)],
            )


if __name__ == "__main__":
    unittest.main()
