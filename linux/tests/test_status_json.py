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

EXPECTED_VERSIONS = {
    "payload": "0.1.0",
    "host": "0.1.0",
    "catalog": "5.2.0",
    "vera": "5.2.54",
    "qaz": "5.4.93",
    "stitchrip": "0.4.0",
}


class StatusJsonTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.stage = stager.stage("gnome", build_root=Path(self.temporary.name))
        self.includes = self.stage / "config" / "includes.chroot"
        self.payload = self.includes / "opt" / "stitchreaperos"

    def status(self, *extra: str, payload: Path | None = None) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "status.py"),
                "--root",
                str(payload or self.payload),
                *extra,
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_json_reports_the_staged_payload(self) -> None:
        result = self.status("--json")
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["schema"], 1)
        self.assertEqual(data["command"], "status")
        self.assertEqual(data["root"], str(self.payload))
        self.assertTrue(data["healthy"])
        self.assertEqual(data["summary"], {"total": 6, "ok": 6, "failed": 0})

        names = [row["name"] for row in data["checks"]]
        self.assertEqual(
            names, ["payload", "host", "catalog", "vera", "qaz", "stitchrip"]
        )
        for row in data["checks"]:
            self.assertIsInstance(row["ok"], bool)
            self.assertTrue(row["detail"])

        tools = {tool["name"]: tool for tool in data["tools"]}
        self.assertEqual(set(tools), set(EXPECTED_VERSIONS))
        self.assertEqual(
            {name: tool["version"] for name, tool in tools.items()},
            EXPECTED_VERSIONS,
        )
        self.assertEqual(tools["stitchrip"]["role"], "terminal")
        self.assertEqual(tools["host"]["role"], "session")
        self.assertTrue(all(tool["ok"] for tool in tools.values()))

    def test_json_stays_valid_and_reports_failure(self) -> None:
        (self.payload / "vera_bishop" / "VERSION").unlink()
        result = self.status("--json")
        self.assertEqual(result.returncode, 1)
        data = json.loads(result.stdout)
        self.assertFalse(data["healthy"])
        self.assertEqual(data["summary"], {"total": 6, "ok": 5, "failed": 1})

        checks = {row["name"]: row for row in data["checks"]}
        self.assertFalse(checks["vera"]["ok"])
        self.assertIn("VERSION missing", checks["vera"]["detail"])
        self.assertIsNone(checks["vera"]["version"])

        tools = {tool["name"]: tool for tool in data["tools"]}
        self.assertFalse(tools["vera"]["ok"])
        self.assertIsNone(tools["vera"]["version"])
        self.assertEqual(tools["stitchrip"]["version"], "0.4.0")

    def test_human_output_is_unchanged_and_not_json(self) -> None:
        result = self.status()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("StitchReaperOS status", result.stdout)
        self.assertIn("status: healthy", result.stdout)
        with self.assertRaises(json.JSONDecodeError):
            json.loads(result.stdout)

    def test_wrapper_dispatches_status_json(self) -> None:
        wrapper = self.includes / "usr" / "local" / "bin" / "stitchreaperos"
        text = wrapper.read_text(encoding="utf-8")
        self.assertIn("python3 /opt/stitchreaperos/status.py", text)

        local = Path(self.temporary.name) / "stitchreaperos"
        local.write_text(
            text.replace("/opt/stitchreaperos", str(self.payload)), encoding="utf-8"
        )
        local.chmod(0o755)
        result = subprocess.run(
            [str(local), "status", "--json"],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        data = json.loads(result.stdout)
        self.assertTrue(data["healthy"])
        self.assertEqual(data["root"], str(self.payload))


if __name__ == "__main__":
    unittest.main()
