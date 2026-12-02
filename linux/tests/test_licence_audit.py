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

import licence_audit  # noqa: E402


def _digest(root: Path) -> str:
    digest = hashlib.sha256()
    for path in sorted(root.rglob("*")):
        if path.is_file():
            digest.update(path.relative_to(root).as_posix().encode())
            digest.update(path.read_bytes())
    return digest.hexdigest()


def _workspace(temporary: str) -> tuple[Path, Path]:
    config = Path(temporary) / "config"
    shutil.copytree(licence_audit.CONFIG, config)
    return config, config / "licence-audit.json"


def _check(config: Path, record: Path) -> dict:
    return licence_audit.check(
        record_path=record, config=config, repo=licence_audit.REPO
    )


def _record(record: Path) -> dict:
    return json.loads(record.read_text(encoding="utf-8"))


def _row(record: dict, package: str) -> dict:
    return next(row for row in record["packages"] if row["package"] == package)


def _append_line(path: Path, line: str) -> None:
    text = path.read_text(encoding="utf-8")
    if not text.endswith("\n"):
        text += "\n"
    path.write_text(text + line + "\n", encoding="utf-8")


class LicenceAuditTests(unittest.TestCase):
    def test_real_tree_is_fully_declared(self) -> None:
        result = licence_audit.check()
        self.assertEqual(result["errors"], [])
        self.assertEqual(result["packages"], 53)
        self.assertEqual(result["declarations"], 53)
        self.assertEqual(result["resolved_repo"], 2)
        self.assertEqual(result["resolved_image"], 0)
        self.assertEqual(result["gaps"], 51)
        self.assertEqual(result["own"], 3)
        self.assertEqual(result["review"], 4)
        self.assertEqual(
            result["categories"],
            {
                "firmware": 1,
                "font": 4,
                "metapackage": 1,
                "permissive": 1,
                "redistribution-sensitive": 1,
                "strong-copyleft": 1,
                "unresolved": 44,
            },
        )

    def test_unaccounted_shipped_package_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            _append_line(
                config / "common" / "package-lists" / "00-live-init.list.chroot", "hello"
            )
            result = _check(config, record)
        self.assertTrue(
            any(
                "hello" in error and "no licence row" in error
                for error in result["errors"]
            )
        )

    def test_declared_package_not_shipped_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            data["packages"].append(
                {
                    "package": "ghost-package",
                    "licence": "UNRESOLVED",
                    "category": "unresolved",
                    "basis": "gap",
                    "text_source": "image:/usr/share/doc/ghost-package/copyright",
                    "reason": "test fixture",
                }
            )
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(config, record)
        self.assertTrue(
            any(
                "ghost-package" in error and "declared but not shipped" in error
                for error in result["errors"]
            )
        )

    def test_blank_licence_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            _row(data, "git")["licence"] = "   "
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(config, record)
        self.assertTrue(
            any(
                "git" in error and "licence is missing or blank" in error
                for error in result["errors"]
            )
        )

    def test_category_outside_allowed_set_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            _row(data, "git")["category"] = "proprietary"
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(config, record)
        self.assertTrue(
            any(
                "git" in error and "category 'proprietary' is not allowed" in error
                for error in result["errors"]
            )
        )

    def test_duplicate_declaration_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            data["packages"].append(dict(_row(data, "git")))
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(config, record)
        self.assertTrue(
            any(
                "git" in error and "duplicate declaration" in error
                for error in result["errors"]
            )
        )

    def test_malformed_record_cannot_be_audited(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            data["schema"] = 2
            record.write_text(json.dumps(data), encoding="utf-8")
            with self.assertRaises(licence_audit.AuditError):
                _check(config, record)

    def test_missing_own_evidence_is_refused(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            data = _record(record)
            own = next(row for row in data["own"] if row["component"] == "veracodex")
            own["path"] = "missing/LICENSE"
            record.write_text(json.dumps(data), encoding="utf-8")
            result = _check(config, record)
        self.assertTrue(
            any(
                "veracodex" in error and "evidence path does not exist" in error
                for error in result["errors"]
            )
        )

    def test_cli_exit_codes(self) -> None:
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(licence_audit.main(["--report"]), 0)
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            arguments = [
                "--record",
                str(record),
                "--config",
                str(config),
                "--repo",
                str(licence_audit.REPO),
            ]
            data = _record(record)
            _row(data, "git")["licence"] = " "
            record.write_text(json.dumps(data), encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(
                io.StringIO()
            ):
                self.assertEqual(licence_audit.main(arguments), 1)
            data["schema"] = 2
            record.write_text(json.dumps(data), encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(
                io.StringIO()
            ):
                self.assertEqual(licence_audit.main(arguments), 2)

    def test_simulated_runs_leave_the_real_tree_untouched(self) -> None:
        before = _digest(licence_audit.CONFIG)
        with tempfile.TemporaryDirectory() as temporary:
            config, record = _workspace(temporary)
            _check(config, record)
            data = _record(record)
            _row(data, "git")["licence"] = " "
            record.write_text(json.dumps(data), encoding="utf-8")
            _check(config, record)
        licence_audit.check()
        self.assertEqual(_digest(licence_audit.CONFIG), before)


if __name__ == "__main__":
    unittest.main()
