from __future__ import annotations

import re
import shutil
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import identity_boundary  # noqa: E402


class IdentityBoundaryTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name) / "linux"
        shutil.copytree(LINUX / "config", self.root / "config")
        shutil.copytree(LINUX / "overlay", self.root / "overlay")

    def check(self) -> tuple[list[str], dict[str, object]]:
        return identity_boundary.check(self.root)

    def auto_config(self) -> Path:
        return self.root / "config" / "auto" / "config"

    def test_real_tree_has_a_clean_identity_boundary(self) -> None:
        errors, report = identity_boundary.check(LINUX)
        self.assertEqual(errors, [])
        self.assertEqual(report["live_user"], "stitch")
        self.assertEqual(report["boot_entries"], 2)
        self.assertEqual(report["installed_autologins"], 0)
        self.assertTrue(report["live_component"])
        self.assertTrue(report["smoke_test_only"])

    def test_missing_live_user_is_rejected(self) -> None:
        text = self.auto_config().read_text(encoding="utf-8")
        self.auto_config().write_text(
            text.replace("username=stitch", "username=debian", 1), encoding="utf-8"
        )
        errors, _ = self.check()
        self.assertTrue(any("username=stitch" in error for error in errors), errors)

    def test_missing_failsafe_boot_entry_is_rejected(self) -> None:
        text = self.auto_config().read_text(encoding="utf-8")
        self.auto_config().write_text(
            re.sub(r"\n\s*--bootappend-live-failsafe[^\n]*", "", text, count=1),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(
            any("--bootappend-live-failsafe must appear exactly once" in error for error in errors),
            errors,
        )

    def test_duplicate_live_boot_entry_is_rejected(self) -> None:
        text = self.auto_config().read_text(encoding="utf-8")
        line = next(
            line for line in text.splitlines() if "--bootappend-live \"" in line
        )
        self.auto_config().write_text(f"{text.rstrip()}\n{line}\n", encoding="utf-8")
        errors, _ = self.check()
        self.assertTrue(
            any("--bootappend-live must appear exactly once" in error for error in errors),
            errors,
        )

    def test_wrong_live_hostname_is_rejected(self) -> None:
        text = self.auto_config().read_text(encoding="utf-8")
        self.auto_config().write_text(
            text.replace("hostname=stitchreaperos", "hostname=debian", 1), encoding="utf-8"
        )
        errors, _ = self.check()
        self.assertTrue(any("hostname=stitchreaperos" in error for error in errors), errors)

    def test_gdm_autologin_is_rejected(self) -> None:
        path = self.root / "overlay" / "etc" / "gdm3" / "daemon.conf"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(
            "[daemon]\nAutomaticLoginEnable=true\nAutomaticLogin=stitch\n",
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("installed autologin declaration" in error for error in errors), errors)

    def test_sddm_autologin_is_rejected(self) -> None:
        path = self.root / "overlay" / "etc" / "sddm.conf"
        path.write_text("[Autologin]\nUser=stitch\nSession=hyprland.desktop\n", encoding="utf-8")
        errors, _ = self.check()
        self.assertTrue(any("SDDM [Autologin] section" in error for error in errors), errors)

    def test_lightdm_autologin_is_rejected(self) -> None:
        path = self.root / "overlay" / "etc" / "lightdm" / "lightdm.conf.d" / "50-autologin.conf"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("[Seat:*]\nautologin-user=stitch\n", encoding="utf-8")
        errors, _ = self.check()
        self.assertTrue(any("autologin-user=stitch" in error for error in errors), errors)

    def test_production_calamares_autologin_is_rejected(self) -> None:
        path = self.root / "overlay" / "etc" / "calamares" / "modules" / "users.conf"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("doAutologin: true\n", encoding="utf-8")
        errors, _ = self.check()
        self.assertTrue(any("doautologin=true" in error for error in errors), errors)

    def test_live_component_must_be_executable(self) -> None:
        path = self.root / identity_boundary.LIVE_COMPONENT
        path.chmod(path.stat().st_mode & ~stat.S_IXUSR)
        errors, _ = self.check()
        self.assertTrue(any("not executable" in error for error in errors), errors)

    def test_live_component_must_select_hyprland(self) -> None:
        path = self.root / identity_boundary.LIVE_COMPONENT
        text = path.read_text(encoding="utf-8")
        path.write_text(
            text.replace("Session=hyprland.desktop", "Session=plasma.desktop"),
            encoding="utf-8",
        )
        errors, _ = self.check()
        self.assertTrue(any("Session=hyprland.desktop" in error for error in errors), errors)

    def test_missing_live_component_is_rejected(self) -> None:
        (self.root / identity_boundary.LIVE_COMPONENT).unlink()
        errors, _ = self.check()
        self.assertTrue(any("live-only Hyprland SDDM component is missing" in error for error in errors), errors)

    def test_live_component_copied_outside_live_config_is_rejected(self) -> None:
        source = self.root / identity_boundary.LIVE_COMPONENT
        copied = self.root / "overlay" / "etc" / source.name
        copied.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, copied)
        errors, _ = self.check()
        self.assertTrue(any("copied outside lib/live/config" in error for error in errors), errors)

    def test_smoke_autologin_is_test_only(self) -> None:
        smoke = self.root / identity_boundary.SMOKE_CONFIG
        production = self.root / "overlay" / "etc" / "calamares" / "modules" / "users.conf"
        production.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(smoke, production)
        errors, _ = self.check()
        self.assertTrue(any("doautologin=true" in error for error in errors), errors)

    def test_make_target_passes_on_real_tree(self) -> None:
        result = subprocess.run(
            [
                "make",
                "-C",
                str(LINUX),
                "identity-boundary",
                f"IDENTITY_BOUNDARY_ROOT={LINUX}",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("identity boundary: ok", result.stdout)

    def test_make_target_fails_on_broken_input(self) -> None:
        text = self.auto_config().read_text(encoding="utf-8")
        self.auto_config().write_text(
            text.replace("username=stitch", "username=debian", 1), encoding="utf-8"
        )
        result = subprocess.run(
            [
                "make",
                "-C",
                str(LINUX),
                "identity-boundary",
                f"IDENTITY_BOUNDARY_ROOT={self.root}",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("identity boundary:", result.stderr)


if __name__ == "__main__":
    unittest.main()
