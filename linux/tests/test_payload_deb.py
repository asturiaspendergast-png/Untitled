from __future__ import annotations

import hashlib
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

import payload_deb  # noqa: E402
import stage as stager  # noqa: E402


def tree_digest(root: Path) -> dict[str, tuple[str, int]]:
    """Compare package contents without Python cache files."""
    digest: dict[str, tuple[str, int]] = {}
    for path in sorted(root.rglob("*")):
        rel = path.relative_to(root).as_posix()
        if "__pycache__" in path.parts or path.suffix == ".pyc":
            continue
        if path.is_dir():
            digest[rel] = ("dir", path.stat().st_mode & 0o777)
        elif path.is_file():
            body = path.read_bytes()
            digest[rel] = (hashlib.sha256(body).hexdigest(), path.stat().st_mode & 0o777)
    return digest


class PayloadDebTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.temp = Path(self.temporary.name)
        self.stage = stager.stage("gnome", build_root=self.temp / "stage")
        self.source = self.stage / "config" / "includes.chroot" / "opt" / "stitchreaperos"
        self.deb = payload_deb.build(stage_root=self.stage, output=self.temp / "payload.deb")

    def test_package_controls_and_name(self) -> None:
        self.assertEqual(self.deb.name, "payload.deb")
        self.assertTrue(self.deb.is_file())
        result = subprocess.run(
            ["dpkg-deb", "--field", str(self.deb), "Package", "Version", "Architecture"],
            capture_output=True,
            text=True,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        fields = [line.split(": ", 1)[-1] for line in result.stdout.splitlines()]
        self.assertEqual(fields, ["stitchreaperos-linux", payload_deb.version(), "all"])

    def test_package_is_reproducible(self) -> None:
        second = payload_deb.build(
            stage_root=self.stage,
            output=self.temp / "payload-second.deb",
        )
        self.assertEqual(
            hashlib.sha256(self.deb.read_bytes()).hexdigest(),
            hashlib.sha256(second.read_bytes()).hexdigest(),
        )

    def test_extracted_payload_matches_stage_and_runs(self) -> None:
        extracted = payload_deb.extract(self.deb, self.temp / "extract")
        self.assertEqual(tree_digest(self.source), tree_digest(extracted))
        self.assertFalse(
            any("__pycache__" in path.parts or path.suffix == ".pyc" for path in extracted.rglob("*"))
        )

        result = subprocess.run(
            [sys.executable, str(extracted / "status.py"), "--root", str(extracted)],
            cwd=self.temp,
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("status: healthy", result.stdout)

    def test_package_does_not_contain_test_or_build_trees(self) -> None:
        extracted = payload_deb.extract(self.deb, self.temp / "extract-no-dev")
        for forbidden in ("tests", "build", "dist", ".git"):
            self.assertFalse((extracted / forbidden).exists(), forbidden)

    def test_missing_stage_fails_cleanly(self) -> None:
        with self.assertRaises(payload_deb.PayloadDebError):
            payload_deb.build(stage_root=self.temp / "missing", output=self.temp / "bad.deb")

    def test_package_owns_unit_launchers_wrappers_and_payload(self) -> None:
        files = set(payload_deb.package_files(self.deb))
        includes = self.stage / "config" / "includes.chroot"
        self.assertIn("opt/stitchreaperos/status.py", files)
        self.assertIn(payload_deb.UNIT_PATH.as_posix(), files)
        self.assertIn((payload_deb.HELP_PATH / "index.html").as_posix(), files)
        self.assertIn("usr/local/bin/stitchrip", files)
        self.assertIn("usr/local/bin/vera-bishop", files)

        staged = {
            path.relative_to(includes).as_posix()
            for path in (includes / "usr/share/applications").glob(
                "stitchreaperos-*.desktop"
            )
        }
        packaged = {
            name
            for name in files
            if name.startswith("usr/share/applications/stitchreaperos-")
        }
        self.assertEqual(packaged, staged)
        self.assertGreaterEqual(len(packaged), len(payload_deb.PRIMARY_LAUNCHERS))
        self.assertTrue(all(payload_deb.is_owned(name) for name in files))
        self.assertNotIn("etc/os-release", files)

    def test_uninstall_leaves_no_unit_launcher_or_payload(self) -> None:
        result = payload_deb.uninstall_check(self.deb)
        self.assertGreater(result["payload_files"], 100)
        self.assertEqual(result["units"], 1)
        self.assertGreaterEqual(result["launchers"], 9)
        self.assertGreaterEqual(result["wrappers"], 7)
        self.assertGreaterEqual(result["help_pages"], 1)

    def test_uninstall_check_detects_a_planted_leftover(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary) / "root"
            payload_deb.extract(self.deb, root)
            payload_deb.remove_owned(root, payload_deb.package_files(self.deb))
            stray = root / "opt" / "stitchreaperos" / "stray"
            stray.parent.mkdir(parents=True, exist_ok=True)
            stray.write_text("left behind", encoding="utf-8")
            self.assertIn(
                "opt/stitchreaperos/stray", payload_deb.owned_leftovers(root)
            )


if __name__ == "__main__":
    unittest.main()
