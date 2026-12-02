from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import locale_defaults  # noqa: E402
import stage as stager  # noqa: E402

CARRIER_FILES = (
    "etc/locale.gen",
    "etc/default/locale",
    "etc/locale.conf",
    "etc/timezone",
    "etc/default/keyboard",
    "etc/vconsole.conf",
)


def copy_carriers(source: Path, directory: Path) -> Path:
    """Copy the seven shipped carriers so a test can break one of them."""
    includes = directory / "includes"
    for relative in CARRIER_FILES:
        target = includes / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source / relative, target)
    os.symlink(os.readlink(source / "etc/localtime"), includes / "etc/localtime")
    return includes


def write_decision(directory: Path, **changes: str) -> Path:
    data = json.loads(locale_defaults.DEFAULTS.read_text(encoding="utf-8"))
    data.update(changes)
    path = directory / "defaults.json"
    path.write_text(json.dumps(data), encoding="utf-8")
    return path


class LocaleDefaultsTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.temporary = tempfile.TemporaryDirectory()
        cls.staged = stager.stage("gnome", build_root=Path(cls.temporary.name))
        cls.includes = cls.staged / "config" / "includes.chroot"

    @classmethod
    def tearDownClass(cls) -> None:
        cls.temporary.cleanup()

    def test_shipped_defaults_agree(self) -> None:
        self.assertEqual(locale_defaults.validate(self.includes), [])
        decision = json.loads(locale_defaults.DEFAULTS.read_text(encoding="utf-8"))
        self.assertEqual(decision["locale"], "en_US.UTF-8")
        self.assertEqual(decision["timezone"], "Etc/UTC")
        self.assertEqual(decision["keymap"], "us")
        self.assertEqual(
            os.readlink(self.includes / "etc/localtime"),
            "/usr/share/zoneinfo/Etc/UTC",
        )

    def test_contradictory_keymap_carrier_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            includes = copy_carriers(self.includes, Path(temporary))
            vconsole = includes / "etc/vconsole.conf"
            vconsole.write_text("KEYMAP=gb\n", encoding="utf-8")
            errors = locale_defaults.validate(includes)
        self.assertTrue(
            any("KEYMAP=gb does not match the decision us" in error for error in errors),
            errors,
        )

    def test_missing_timezone_file_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            includes = copy_carriers(self.includes, Path(temporary))
            (includes / "etc/timezone").unlink()
            errors = locale_defaults.validate(includes)
        self.assertTrue(
            any("etc/timezone: missing" in error for error in errors), errors
        )

    def test_unknown_time_zone_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            includes = copy_carriers(self.includes, directory)
            (includes / "etc/timezone").write_text("Mars/Olympus\n", encoding="utf-8")
            link = includes / "etc/localtime"
            link.unlink()
            os.symlink("/usr/share/zoneinfo/Mars/Olympus", link)
            defaults = write_decision(directory, timezone="Mars/Olympus")
            errors = locale_defaults.validate(includes, defaults)
        self.assertTrue(
            any("unknown time zone 'Mars/Olympus'" in error for error in errors), errors
        )

    def test_malformed_locale_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            includes = copy_carriers(self.includes, directory)
            defaults = write_decision(directory, locale="english")
            errors = locale_defaults.validate(includes, defaults)
        self.assertTrue(
            any("not a well-formed POSIX locale" in error for error in errors), errors
        )

    def test_locale_that_is_not_generated_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            includes = copy_carriers(self.includes, Path(temporary))
            gen = includes / "etc/locale.gen"
            gen.write_text(
                "# nothing generated\nen_GB.UTF-8 UTF-8\n", encoding="utf-8"
            )
            errors = locale_defaults.validate(includes)
        self.assertTrue(
            any("no uncommented entry generates en_US.UTF-8" in error for error in errors),
            errors,
        )

    def test_cli_reports_ok_and_refuses_a_missing_stage(self) -> None:
        result = subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "locale_defaults.py"),
                "--stage",
                str(self.includes),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("locale defaults: ok", result.stdout)
        self.assertIn("7 files agree", result.stdout)

        with tempfile.TemporaryDirectory() as temporary:
            missing = subprocess.run(
                [
                    sys.executable,
                    str(SCRIPTS / "locale_defaults.py"),
                    "--stage",
                    temporary,
                ],
                capture_output=True,
                text=True,
                timeout=60,
            )
        self.assertEqual(missing.returncode, 2, missing.stdout + missing.stderr)
        self.assertIn("run make stage-gnome", missing.stderr)

    def test_stage_targets_enforce_the_defaults(self) -> None:
        lines = (LINUX / "Makefile").read_text(encoding="utf-8").splitlines()
        for target in ("stage:", "stage-gnome:"):
            start = lines.index(target)
            recipe = []
            for line in lines[start + 1 :]:
                if not line.startswith("\t"):
                    break
                recipe.append(line)
            self.assertTrue(
                any("locale_defaults.py" in line for line in recipe),
                f"{target} does not validate the locale defaults",
            )


if __name__ == "__main__":
    unittest.main()
