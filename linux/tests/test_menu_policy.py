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

import menu_policy  # noqa: E402

APPLICATIONS = menu_policy.APPLICATIONS


class MenuPolicyTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.fixture = Path(self.temporary.name) / "linux"
        shutil.copytree(
            LINUX / "overlay" / APPLICATIONS,
            self.fixture / "overlay" / APPLICATIONS,
        )
        for edition in menu_policy.EDITIONS:
            shutil.copytree(
                LINUX / "config" / "editions" / edition / "overlay" / APPLICATIONS,
                self.fixture / "config" / "editions" / edition / "overlay" / APPLICATIONS,
            )

    def policy(self, root: Path | None = None) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "menu_policy.py"),
                "--linux-root",
                str(root or LINUX),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_source_tree_obeys_menu_policy(self) -> None:
        result = self.policy()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("menu policy: ok", result.stdout)
        self.assertIn("3 editions", result.stdout)
        self.assertIn("33 branded launchers", result.stdout)
        self.assertIn("12 native surfaces", result.stdout)
        self.assertIn("0 upstream app shims", result.stdout)

    def test_upstream_app_shadow_is_rejected(self) -> None:
        shadow = self.fixture / "config" / "editions" / "gnome" / "overlay" / APPLICATIONS
        (shadow / "nautilus.desktop").write_text(
            "[Desktop Entry]\n"
            "Type=Application\n"
            "Name=Files\n"
            "Exec=nautilus %U\n"
            "Categories=System;FileManager;\n",
            encoding="utf-8",
        )
        result = self.policy(self.fixture)
        self.assertEqual(result.returncode, 1)
        self.assertIn("shadows an upstream application entry", result.stderr)
        self.assertIn("nautilus.desktop", result.stderr)

    def test_hidden_or_nodisplay_launcher_is_rejected(self) -> None:
        launcher = (
            self.fixture
            / "config"
            / "editions"
            / "gnome"
            / "overlay"
            / APPLICATIONS
            / "stitchreaperos-files.desktop"
        )
        original = launcher.read_text(encoding="utf-8")
        for key in ("NoDisplay", "Hidden"):
            launcher.write_text(original + f"{key}=true\n", encoding="utf-8")
            result = self.policy(self.fixture)
            self.assertEqual(result.returncode, 1, key)
            self.assertIn(f"{key}=true", result.stderr)
        launcher.write_text(original, encoding="utf-8")

    def test_wrong_edition_binary_is_rejected(self) -> None:
        launcher = (
            self.fixture
            / "config"
            / "editions"
            / "gnome"
            / "overlay"
            / APPLICATIONS
            / "stitchreaperos-files.desktop"
        )
        launcher.write_text(
            launcher.read_text(encoding="utf-8").replace("Exec=nautilus %U", "Exec=dolphin %U"),
            encoding="utf-8",
        )
        result = self.policy(self.fixture)
        self.assertEqual(result.returncode, 1)
        self.assertIn("files exec dolphin does not match nautilus", result.stderr)


if __name__ == "__main__":
    unittest.main()
