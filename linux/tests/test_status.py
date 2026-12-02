from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import stage as stager  # noqa: E402


class StatusTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.stage = stager.stage("gnome", build_root=Path(self.temporary.name))
        self.includes = self.stage / "config" / "includes.chroot"
        self.payload = self.includes / "opt" / "stitchreaperos"

    def status(self) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPTS / "status.py"), "--root", str(self.payload)],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_healthy_staged_payload(self) -> None:
        result = self.status()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        for name in ("payload", "host", "catalog", "vera", "qaz", "stitchrip"):
            self.assertIn(name, result.stdout)
        self.assertIn("status: healthy", result.stdout)

        migration = json.loads((self.payload / "MIGRATION.json").read_text(encoding="utf-8"))
        payload_root = migration["payload_root"]
        self.assertEqual(self.payload, self.includes / payload_root.lstrip("/"))
        wrapper = self.includes / "usr" / "local" / "bin" / "stitchreaperos"
        self.assertTrue(wrapper.is_file())
        self.assertTrue(wrapper.stat().st_mode & 0o111)
        self.assertIn(f"python3 {payload_root}/status.py", wrapper.read_text(encoding="utf-8"))
        self.assertTrue((self.payload / "status.py").is_file())

        installed = subprocess.run(
            [sys.executable, str(self.payload / "status.py"), "status"],
            cwd="/",
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(installed.returncode, 0, installed.stdout + installed.stderr)
        self.assertIn("status: healthy", installed.stdout)

    def test_missing_vera_fails(self) -> None:
        (self.payload / "vera_bishop" / "VERSION").unlink()
        result = self.status()
        self.assertEqual(result.returncode, 1)
        self.assertIn("status: unhealthy", result.stdout)
        self.assertIn("vera", result.stdout)
        self.assertIn("VERSION missing", result.stdout)

    def test_broken_catalog_fails(self) -> None:
        (self.payload / "qaz_academy" / "data" / "academy.json").write_text(
            "{not json\n", encoding="utf-8"
        )
        result = self.status()
        self.assertEqual(result.returncode, 1)
        self.assertIn("status: unhealthy", result.stdout)
        self.assertIn("catalog", result.stdout)

    def test_migration_version_mismatch_fails(self) -> None:
        migration = json.loads((self.payload / "MIGRATION.json").read_text(encoding="utf-8"))
        migration["version"] = "9.9.9"
        (self.payload / "MIGRATION.json").write_text(json.dumps(migration), encoding="utf-8")
        result = self.status()
        self.assertEqual(result.returncode, 1)
        self.assertIn("status: unhealthy", result.stdout)
        self.assertIn("migration version '9.9.9'", result.stdout)


if __name__ == "__main__":
    unittest.main()
