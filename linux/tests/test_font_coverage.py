from __future__ import annotations

import contextlib
import hashlib
import io
import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import font_coverage  # noqa: E402

LESSONS = (
    "qaz_academy/lessons/mathematics/MATH-L5-08-03.md",
    "qaz_academy/lessons/languages/LANG-L0-01-01.md",
)


def _digest(root: Path) -> str:
    digest = hashlib.sha256()
    for path in sorted(root.rglob("*")):
        if path.is_file():
            digest.update(path.relative_to(root).as_posix().encode())
            digest.update(path.read_bytes())
    return digest.hexdigest()


def _workspace(temporary: str) -> tuple[Path, Path, Path]:
    root = Path(temporary)
    config = root / "config"
    shutil.copytree(font_coverage.CONFIG, config)
    for relative in LESSONS:
        target = root / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(font_coverage.REPO / relative, target)
    return root, config, config / "font-coverage.json"


def _check(root: Path, config: Path, record: Path) -> dict:
    return font_coverage.check(
        record_path=record,
        config=config,
        repo=root,
        defaults=config / "locale-defaults.json",
    )


def _append_line(path: Path, line: str) -> None:
    text = path.read_text(encoding="utf-8")
    if not text.endswith("\n"):
        text += "\n"
    path.write_text(text + line + "\n", encoding="utf-8")


class FontCoverageTests(unittest.TestCase):
    def test_real_corpus_is_covered(self) -> None:
        result = font_coverage.check()
        self.assertEqual(result["errors"], [])
        self.assertEqual(result["files"], 374)
        self.assertEqual(result["distinct"], 88)
        self.assertEqual(result["occurrences"], 10099)
        self.assertEqual(result["scripts"], 5)
        self.assertEqual(
            result["per_script"],
            {
                "greek": 499,
                "ipa": 17,
                "latin": 2160,
                "punctuation": 6765,
                "symbols": 658,
            },
        )
        self.assertIn("fonts-dejavu-core", result["providers"])

    def test_missing_provider_is_a_real_gap(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            console = config / "common" / "package-lists" / "50-console-fonts.list.chroot"
            lines = [
                line
                for line in console.read_text(encoding="utf-8").splitlines()
                if line.strip() != "fonts-dejavu-core"
            ]
            console.write_text("\n".join(lines) + "\n", encoding="utf-8")
            result = _check(root, config, record)
        self.assertTrue(
            any("greek: no declared provider" in error for error in result["errors"])
        )
        self.assertTrue(
            any("fonts-dejavu-core" in error for error in result["errors"])
        )

    def test_uncovered_character_names_file_and_codepoint(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            lesson = root / LESSONS[0]
            lesson.write_text(
                lesson.read_text(encoding="utf-8") + "\n漢字\n", encoding="utf-8"
            )
            result = _check(root, config, record)
        self.assertTrue(
            any(
                "U+6F22" in error and LESSONS[0] in error
                for error in result["errors"]
            )
        )
        self.assertTrue(
            any("no declared font block" in error for error in result["errors"])
        )

    def test_locale_drift_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            defaults = config / "locale-defaults.json"
            data = json.loads(defaults.read_text(encoding="utf-8"))
            data["locale"] = "de_DE.UTF-8"
            defaults.write_text(json.dumps(data), encoding="utf-8")
            result = _check(root, config, record)
        self.assertTrue(
            any("de_DE.UTF-8" in error for error in result["errors"])
        )

    def test_unaccounted_shipped_font_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            console = config / "common" / "package-lists" / "50-console-fonts.list.chroot"
            _append_line(console, "fonts-noto-cjk")
            result = _check(root, config, record)
        self.assertTrue(
            any(
                "fonts-noto-cjk" in error and "not_required" in error
                for error in result["errors"]
            )
        )

    def test_stale_script_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            data = json.loads(record.read_text(encoding="utf-8"))
            data["scripts"].append(
                {
                    "name": "cyrillic",
                    "blocks": [["U+0400", "U+04FF"]],
                    "providers": ["fonts-dejavu-core"],
                    "sample": "Ж",
                }
            )
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(root, config, record)
        self.assertTrue(
            any(
                "cyrillic" in error and "no characters in the corpus" in error
                for error in result["errors"]
            )
        )

    def test_overlapping_blocks_are_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            data = json.loads(record.read_text(encoding="utf-8"))
            data["scripts"][0]["blocks"].append(["U+0200", "U+0300"])
            record.write_text(json.dumps(data), encoding="utf-8")
            with self.assertRaises(font_coverage.CoverageError):
                _check(root, config, record)

    def test_simulated_runs_leave_the_real_tree_untouched(self) -> None:
        lessons = font_coverage.REPO / "qaz_academy" / "lessons"
        before = (_digest(font_coverage.CONFIG), _digest(lessons))
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            _check(root, config, record)
            lesson = root / LESSONS[0]
            lesson.write_text(
                lesson.read_text(encoding="utf-8") + "\n漢\n", encoding="utf-8"
            )
            _check(root, config, record)
        font_coverage.check()
        after = (_digest(font_coverage.CONFIG), _digest(lessons))
        self.assertEqual(before, after)

    def test_cli_exit_codes(self) -> None:
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(font_coverage.main(["--report"]), 0)
        with tempfile.TemporaryDirectory() as temporary:
            root, config, record = _workspace(temporary)
            lesson = root / LESSONS[0]
            lesson.write_text(
                lesson.read_text(encoding="utf-8") + "\n漢\n", encoding="utf-8"
            )
            arguments = [
                "--record",
                str(record),
                "--config",
                str(config),
                "--repo",
                str(root),
                "--defaults",
                str(config / "locale-defaults.json"),
            ]
            with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(
                io.StringIO()
            ):
                self.assertEqual(font_coverage.main(arguments), 1)
            data = json.loads(record.read_text(encoding="utf-8"))
            data["scripts"][0]["blocks"].append(["U+0200", "U+0300"])
            record.write_text(json.dumps(data), encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(
                io.StringIO()
            ):
                self.assertEqual(font_coverage.main(arguments), 2)


if __name__ == "__main__":
    unittest.main()
