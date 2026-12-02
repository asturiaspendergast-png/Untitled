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


class PreviewContractTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.staged = stager.stage("gnome", build_root=Path(self.temporary.name))
        self.includes = self.staged / "config" / "includes.chroot"
        self.payload = self.includes / "opt" / "stitchreaperos"

    def check(self, script: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / script),
                "--stage",
                str(self.includes),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_cache_contract_passes_on_staged_payload(self) -> None:
        result = self.check("cache_headers.py")
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("cache headers: ok", result.stdout)
        self.assertIn("7 responses", result.stdout)
        self.assertIn("Cache-Control no-store", result.stdout)
        self.assertIn("Pragma no-cache", result.stdout)

    def test_cache_contract_fails_without_pragma_header(self) -> None:
        host = self.payload / "desktop" / "host.py"
        text = host.read_text(encoding="utf-8")
        patched = text.replace('        self.send_header("Pragma", "no-cache")\n', "")
        self.assertNotEqual(patched, text, "test patch did not remove the Pragma header")
        host.write_text(patched, encoding="utf-8")

        result = self.check("cache_headers.py")
        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("Pragma", result.stderr)

    def test_loopback_contract_passes_on_staged_payload(self) -> None:
        result = self.check("loopback_only.py")
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("loopback-only: ok", result.stdout)
        self.assertIn("public bind refused", result.stdout)
        self.assertIn("2 packaged entry points pinned", result.stdout)

    def test_loopback_contract_fails_when_bind_guard_is_removed(self) -> None:
        host = self.payload / "desktop" / "host.py"
        text = host.read_text(encoding="utf-8")
        patched = text.replace("    loopback_host(hostname)\n", "")
        self.assertNotEqual(patched, text, "test patch did not remove the bind guard")
        host.write_text(patched, encoding="utf-8")

        result = self.check("loopback_only.py")
        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("0.0.0.0", result.stderr)


if __name__ == "__main__":
    unittest.main()
