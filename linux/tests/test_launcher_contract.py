from __future__ import annotations

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import launcher_contract  # noqa: E402
import stage as stager  # noqa: E402

APPLICATIONS = Path("usr") / "share" / "applications"


class LauncherContractTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.stage = stager.stage("gnome", build_root=Path(self.temporary.name))
        self.applications = (
            self.stage / "config" / "includes.chroot" / APPLICATIONS
        )

    def contract(self, applications: Path | None = None) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "launcher_contract.py"),
                "--applications",
                str(applications or self.applications),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_staged_launchers_obey_the_contract(self) -> None:
        result = self.contract()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        for surface in launcher_contract.PRIMARY_IDS:
            self.assertIn(f"  {surface:<16}", result.stdout)
        self.assertIn("launcher contract: ok", result.stdout)

        help_entry = (self.applications / "stitchreaperos-help-gem.desktop").read_text(
            encoding="utf-8"
        )
        self.assertIn("X-StitchReaper-Id=help-gem", help_entry)

    def test_missing_key_is_rejected(self) -> None:
        copy = Path(self.temporary.name) / "applications-missing"
        shutil.copytree(self.applications, copy)
        entry = copy / "stitchreaperos-gem.desktop"
        entry.write_text(
            "\n".join(
                line
                for line in entry.read_text(encoding="utf-8").splitlines()
                if not line.startswith("X-StitchReaper-Id=")
            ),
            encoding="utf-8",
        )
        result = self.contract(copy)
        self.assertEqual(result.returncode, 1)
        self.assertIn("stitchreaperos-gem.desktop", result.stderr)
        self.assertIn("X-StitchReaper-Id", result.stderr)

    def test_duplicate_surface_id_is_rejected(self) -> None:
        copy = Path(self.temporary.name) / "applications-duplicate"
        shutil.copytree(self.applications, copy)
        entry = copy / "stitchreaperos-files.desktop"
        entry.write_text(
            entry.read_text(encoding="utf-8").replace(
                "X-StitchReaper-Id=files", "X-StitchReaper-Id=shell"
            ),
            encoding="utf-8",
        )
        result = self.contract(copy)
        self.assertEqual(result.returncode, 1)
        self.assertIn("duplicate X-StitchReaper-Id 'shell'", result.stderr)

    def test_source_launchers_carry_unique_keys(self) -> None:
        common = LINUX / "overlay" / APPLICATIONS
        seen: dict[str, Path] = {}
        for edition in ("gnome", "plasma", "hyprland"):
            edition_dir = LINUX / "config" / "editions" / edition / "overlay" / APPLICATIONS
            for path in sorted([*common.glob("*.desktop"), *edition_dir.glob("*.desktop")]):
                fields = launcher_contract.parse_entry(path)
                surface = fields.get("X-StitchReaper-Id")
                self.assertTrue(surface, f"{path} has no X-StitchReaper-Id")
                self.assertRegex(surface, r"^[a-z][a-z0-9-]*$", path)
            ids = [
                launcher_contract.parse_entry(path)["X-StitchReaper-Id"]
                for path in sorted([*common.glob("*.desktop"), *edition_dir.glob("*.desktop")])
            ]
            self.assertEqual(len(ids), len(set(ids)), f"duplicate launcher id in {edition}")
        self.assertTrue(set(launcher_contract.PRIMARY_IDS).issubset(ids))


if __name__ == "__main__":
    unittest.main()
