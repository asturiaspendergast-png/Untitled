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

import keyboard_surface  # noqa: E402

APPLICATIONS = Path("usr") / "share" / "applications"


class KeyboardSurfaceTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name) / "linux"
        shutil.copytree(LINUX / "config", self.root / "config")
        shutil.copytree(LINUX / "overlay", self.root / "overlay")

    def check(self) -> tuple[list[str], list[tuple[str, str, str]]]:
        return keyboard_surface.check(self.root)

    def common_entry(self, name: str) -> Path:
        return self.root / "overlay" / APPLICATIONS / name

    def test_real_tree_has_keyboard_paths(self) -> None:
        errors, rows = keyboard_surface.check(LINUX)
        self.assertEqual(errors, [])
        self.assertEqual(len(rows), 33)
        help_rows = [row for row in rows if row[1] == "help"]
        self.assertEqual(
            help_rows,
            [
                ("gnome", "help", "Super+Shift+H"),
                ("plasma", "help", "Super+Shift+H"),
                ("hyprland", "help", "Super+Shift+H"),
            ],
        )

    def test_hidden_help_entry_is_rejected(self) -> None:
        path = self.common_entry("stitchreaperos-help.desktop")
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "Categories=System;Documentation;",
                "Categories=System;Documentation;\nNoDisplay=true",
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(
            any("stitchreaperos-help.desktop: keyboard surface is hidden" in error for error in errors),
            errors,
        )

    def test_untracked_visible_launcher_is_rejected(self) -> None:
        path = self.common_entry("stitchreaperos-rogue.desktop")
        path.write_text(
            "[Desktop Entry]\n"
            "Type=Application\n"
            "Name=Rogue\n"
            "Exec=rogue\n"
            "Categories=Utility;\n"
            "X-StitchReaper-Id=rogue\n",
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("visible launcher rogue is not in the keyboard surface" in error for error in errors), errors)

    def test_missing_surface_is_rejected(self) -> None:
        self.common_entry("stitchreaperos-help.desktop").unlink()
        errors, _ = self.check()
        self.assertTrue(any("missing stitchreaperos-help.desktop" in error for error in errors), errors)

    def test_missing_gnome_binding_is_rejected(self) -> None:
        path = self.root / "overlay/etc/dconf/db/local.d/00-stitchreaperos-keyboard"
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "binding='<Super><Shift>h'\n", ""
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("gnome/help: binding (missing)" in error for error in errors), errors)

    def test_gnome_binding_must_match_the_shared_accelerator(self) -> None:
        path = self.root / "overlay/etc/dconf/db/local.d/00-stitchreaperos-keyboard"
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "binding='<Super><Shift>h'", "binding='<Super><Shift>j'"
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("gnome/help: binding Super+Shift+J does not match" in error for error in errors), errors)

    def test_missing_plasma_accelerator_is_rejected(self) -> None:
        path = self.common_entry("stitchreaperos-help.desktop")
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "X-KDE-Shortcuts=Meta+Shift+H\n", ""
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(
            any("plasma/help: X-KDE-Shortcuts=(missing)" in error for error in errors),
            errors,
        )

    def test_missing_plasma_registration_is_rejected(self) -> None:
        path = self.root / "config/editions/plasma/overlay/usr/share/kglobalaccel/stitchreaperos-help.desktop"
        path.unlink()
        errors, _ = self.check()
        self.assertTrue(any("plasma/help: missing KGlobalAccel registration" in error for error in errors), errors)

    def test_conflicting_plasma_accelerator_is_rejected(self) -> None:
        path = self.common_entry("stitchreaperos-help.desktop")
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "X-KDE-Shortcuts=Meta+Shift+H", "X-KDE-Shortcuts=Meta+Shift+G"
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("plasma/help: accelerator Super+Shift+G also used by gem" in error for error in errors), errors)

    def test_missing_hyprland_binding_is_rejected(self) -> None:
        path = self.root / "config/editions/hyprland/overlay/etc/skel/.config/hypr/hyprland.conf"
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "bind = $mod SHIFT, H, exec, stitchreaperos-help\n", ""
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("hyprland/help: no binding for Super+Shift+H" in error for error in errors), errors)

    def test_missing_hyprland_launcher_is_rejected(self) -> None:
        path = self.root / "config/editions/hyprland/overlay/etc/skel/.config/hypr/hyprland.conf"
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "bind = $mod, D, exec, $menu\n", ""
            ),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("hyprland: menu launcher Super+D" in error for error in errors), errors)

    def test_make_target_passes_on_real_tree(self) -> None:
        result = subprocess.run(
            [
                "make",
                "-C",
                str(LINUX),
                "keyboard-surface",
                f"KEYBOARD_SURFACE_ROOT={LINUX}",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("keyboard surface: ok", result.stdout)

    def test_make_target_fails_on_broken_input(self) -> None:
        path = self.common_entry("stitchreaperos-help.desktop")
        path.write_text(
            path.read_text(encoding="utf-8").replace(
                "Categories=System;Documentation;",
                "Categories=System;Documentation;\nNoDisplay=true",
            ),
            encoding="utf-8",
        )
        result = subprocess.run(
            [
                "make",
                "-C",
                str(LINUX),
                "keyboard-surface",
                f"KEYBOARD_SURFACE_ROOT={self.root}",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("keyboard surface:", result.stderr)

    def test_edition_drift_is_rejected(self) -> None:
        path = (
            self.root
            / "config/editions/plasma/overlay/usr/share/applications/stitchreaperos-rogue.desktop"
        )
        path.write_text(
            "[Desktop Entry]\n"
            "Type=Application\n"
            "Name=Rogue\n"
            "Exec=rogue\n"
            "Categories=Utility;\n"
            "X-StitchReaper-Id=rogue\n",
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("plasma/stitchreaperos-rogue.desktop" in error for error in errors), errors)


if __name__ == "__main__":
    unittest.main()
