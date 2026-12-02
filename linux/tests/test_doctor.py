from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import stage as stager  # noqa: E402


class DoctorTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.stage = stager.stage("gnome", build_root=Path(self.temporary.name))
        self.includes = self.stage / "config" / "includes.chroot"
        self.payload = self.includes / "opt" / "stitchreaperos"

    def doctor(self) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPTS / "doctor.py"), "--root", str(self.payload)],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_healthy_staged_payload(self) -> None:
        result = self.doctor()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        for name in ("payload", "config", "host", "catalog", "vera", "qaz", "stitchrip"):
            self.assertIn(name, result.stdout)
        self.assertIn("diagnosis: no fault found", result.stdout)
        self.assertIn("next: stitchreaperos status", result.stdout)

    def test_stopped_host_names_the_service_fix(self) -> None:
        (self.payload / "desktop" / "host.py").write_text(
            "import sys\nsys.exit(3)\n", encoding="utf-8"
        )
        result = self.doctor()
        self.assertEqual(result.returncode, 1)
        self.assertIn("host", result.stdout)
        self.assertIn("systemctl --user start stitchreaperos-host.service", result.stdout)
        self.assertIn("1 failure", result.stdout)

    def test_missing_catalog_names_reinstall(self) -> None:
        (self.payload / "qaz_academy" / "data" / "academy.json").unlink()
        result = self.doctor()
        self.assertEqual(result.returncode, 1)
        self.assertIn("catalog", result.stdout)
        self.assertIn("reinstall the payload", result.stdout)

    def test_bad_migration_config_is_diagnosed(self) -> None:
        import json

        manifest = self.payload / "MIGRATION.json"
        data = json.loads(manifest.read_text(encoding="utf-8"))
        data["payload_root"] = "opt/stitchreaperos"
        manifest.write_text(json.dumps(data), encoding="utf-8")
        result = self.doctor()
        self.assertEqual(result.returncode, 1)
        self.assertIn("config", result.stdout)
        self.assertIn("payload_root 'opt/stitchreaperos' is not an absolute", result.stdout)
        self.assertIn("MIGRATION.json is generated", result.stdout)

    def test_wrapper_dispatches_status_and_doctor(self) -> None:
        wrapper = self.includes / "usr" / "local" / "bin" / "stitchreaperos"
        text = wrapper.read_text(encoding="utf-8")
        self.assertIn("python3 /opt/stitchreaperos/doctor.py", text)
        self.assertIn("python3 /opt/stitchreaperos/status.py", text)

        local = Path(self.temporary.name) / "stitchreaperos"
        local.write_text(
            text.replace("/opt/stitchreaperos", str(self.payload)), encoding="utf-8"
        )
        local.chmod(0o755)

        healthy = subprocess.run(
            [str(local), "doctor"], capture_output=True, text=True, timeout=60
        )
        self.assertEqual(healthy.returncode, 0, healthy.stdout + healthy.stderr)
        self.assertIn("diagnosis: no fault found", healthy.stdout)

        default = subprocess.run(
            [str(local)], capture_output=True, text=True, timeout=60
        )
        self.assertEqual(default.returncode, 0, default.stdout + default.stderr)
        self.assertIn("status: healthy", default.stdout)

        unknown = subprocess.run(
            [str(local), "nonsense"], capture_output=True, text=True, timeout=60
        )
        self.assertEqual(unknown.returncode, 2)
        self.assertIn("unknown command 'nonsense'", unknown.stderr)


if __name__ == "__main__":
    unittest.main()
