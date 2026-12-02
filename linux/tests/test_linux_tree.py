from __future__ import annotations

import json
import os
import re
import shutil
import socket
import struct
import subprocess
import sys
import time
import unittest
import urllib.error
import urllib.request
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
REPO = LINUX.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import stage as stager  # noqa: E402


def read_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def desktop_entries(root: Path) -> dict[str, dict[str, str]]:
    entries: dict[str, dict[str, str]] = {}
    for path in sorted(root.rglob("*.desktop")):
        current: dict[str, str] = {}
        in_entry = False
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line == "[Desktop Entry]":
                in_entry = True
                continue
            if not in_entry or not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            current[key] = value
        entries[path.name] = current
    return entries


class LinuxTreeTests(unittest.TestCase):
    def test_version_and_identity(self) -> None:
        version = (LINUX / "VERSION").read_text(encoding="utf-8").strip()
        self.assertRegex(version, r"^\d+\.\d+\.\d+$")
        identity = (LINUX / "branding" / "os-release").read_text(encoding="utf-8")
        self.assertIn('PRETTY_NAME="StitchReaperOS Linux', identity)
        self.assertIn("ID=stitchreaperos", identity)
        self.assertIn("ID_LIKE=debian", identity)
        self.assertIn("VERSION_CODENAME=trixie", identity)

    def test_package_lists(self) -> None:
        lists = sorted((LINUX / "config").rglob("*.list.chroot"))
        self.assertGreaterEqual(len(lists), 5)
        packages: set[str] = set()
        for path in lists:
            names = []
            for line in path.read_text(encoding="utf-8").splitlines():
                line = line.strip()
                if not line or line.startswith("#"):
                    continue
                self.assertRegex(line, r"^[a-z0-9][a-z0-9+.-]*$", f"bad package in {path}")
                names.append(line)
            self.assertTrue(names, f"empty package list: {path}")
            self.assertEqual(len(names), len(set(names)), f"duplicate package in {path}")
            packages.update(names)

        required = {
            "live-boot",
            "git",
            "calamares",
            "calamares-settings-debian",
            "gnome-shell",
            "gdm3",
            "kde-plasma-desktop",
            "hyprland",
            "sddm",
            "chromium",
            "grub-pc-bin",
            "grub-efi-amd64-bin",
            "efibootmgr",
            "dosfstools",
            "squashfs-tools",
        }
        self.assertTrue(required.issubset(packages), f"missing packages: {required - packages}")
        for banned in (
            "gnome",
            "task-gnome-desktop",
            "task-kde-desktop",
            "kde-standard",
            "kde-full",
            "grub-pc",
            "grub-efi-amd64",
            "grub-efi",
            "plasma-workspace-wayland",
        ):
            self.assertNotIn(banned, packages)

    def test_desktop_entries(self) -> None:
        common = desktop_entries(LINUX / "overlay" / "usr/share/applications")
        self.assertIn("stitchreaperos-shell.desktop", common)
        for name, entry in common.items():
            self.assertEqual(entry.get("Type"), "Application", name)
            for key in ("Name", "Exec", "Icon", "Categories"):
                self.assertTrue(entry.get(key), f"{name} missing {key}")
        self.assertIn("stitchreaperos-gem.desktop", common)
        self.assertIn("stitchreaperos-academy.desktop", common)
        self.assertIn("stitchreaperos-installer.desktop", common)
        self.assertEqual(common["calamares-install-debian.desktop"].get("NoDisplay"), "true")
        autostart = (LINUX / "overlay" / "etc/xdg/autostart/calamares-desktop-icon.desktop").read_text(
            encoding="utf-8"
        )
        self.assertIn("Hidden=true", autostart)

        gnome = desktop_entries(LINUX / "config" / "editions" / "gnome" / "overlay")
        plasma = desktop_entries(LINUX / "config" / "editions" / "plasma" / "overlay")
        hyprland = desktop_entries(LINUX / "config" / "editions" / "hyprland" / "overlay")
        self.assertIn("nautilus", gnome["stitchreaperos-files.desktop"]["Exec"])
        self.assertIn("dolphin", plasma["stitchreaperos-files.desktop"]["Exec"])
        self.assertIn("thunar", hyprland["stitchreaperos-files.desktop"]["Exec"])
        self.assertIn("gnome-text-editor", gnome["stitchreaperos-notes.desktop"]["Exec"])
        self.assertIn("kate", plasma["stitchreaperos-notes.desktop"]["Exec"])
        self.assertIn("mousepad", hyprland["stitchreaperos-notes.desktop"]["Exec"])
        self.assertIn("gnome-control-center", gnome["stitchreaperos-settings.desktop"]["Exec"])
        self.assertIn("systemsettings", plasma["stitchreaperos-settings.desktop"]["Exec"])
        self.assertIn("gnome-control-center", hyprland["stitchreaperos-settings.desktop"]["Exec"])

    def test_migration_and_app_manifests(self) -> None:
        migration = read_json(LINUX / "migration" / "manifest.json")
        self.assertEqual(migration["payload_root"], "/opt/stitchreaperos")
        for entry in migration["entries"]:
            self.assertTrue((REPO / entry["source"]).exists(), entry)
            target = Path(entry["target"])
            self.assertFalse(target.is_absolute(), entry)
            self.assertNotIn("..", target.parts, entry)
        self.assertEqual(
            {entry["id"] for entry in migration["entries"]},
            {"desktop", "art", "math-engine", "qaz-academy", "vera-bishop", "stitchrip"},
        )

        apps = read_json(LINUX / "apps" / "manifest.json")
        self.assertGreaterEqual(len(apps["apps"]), 8)
        for app in apps["apps"]:
            self.assertEqual(app["status"], "staged", app["id"])
            self.assertTrue(app["desktop"].endswith(".desktop"))

    def test_branding_assets_and_configs(self) -> None:
        for name, size in (("logo.png", (512, 512)), ("wallpaper.png", (1920, 1080)), ("welcome.png", (880, 560))):
            data = (LINUX / "branding" / name).read_bytes()
            self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n", name)
            self.assertEqual(struct.unpack(">II", data[16:24]), size, name)

        branding = (LINUX / "branding" / "calamares" / "branding" / "stitchreaperos" / "branding.desc").read_text(encoding="utf-8")
        for token in ("componentName: stitchreaperos", "productName: StitchReaperOS", "productLogo: logo.png"):
            self.assertIn(token, branding)

        plymouth = (LINUX / "branding" / "plymouth" / "stitchreaperos.plymouth").read_text(encoding="utf-8")
        self.assertIn("ModuleName=script", plymouth)
        self.assertTrue((LINUX / "overlay" / "etc" / "plymouth" / "plymouthd.conf").is_file())
        self.assertTrue((LINUX / "overlay" / "usr/lib/systemd/user/stitchreaperos-host.service").is_file())

    def test_build_host_bootstrap(self) -> None:
        script = SCRIPTS / "bootstrap-build-host.sh"
        self.assertTrue(script.is_file())
        self.assertTrue(os.access(script, os.X_OK))
        result = subprocess.run(["bash", "-n", str(script)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        source = script.read_text(encoding="utf-8")
        for package in (
            "live-build",
            "debootstrap",
            "debian-archive-keyring",
            "squashfs-tools",
            "xorriso",
            "grub-common",
            "grub-pc-bin",
            "grub-efi-amd64-bin",
            "mtools",
        ):
            self.assertIn(package, source)
        self.assertIn("/usr/lib/grub/i386-pc", source)
        self.assertIn("/usr/lib/grub/x86_64-efi", source)
        self.assertIn("boot_hybrid.img", source)
        self.assertIn("make iso-gnome", source)

    def test_scripts_parse(self) -> None:
        for path in sorted((LINUX / "scripts").glob("*.py")):
            compile(path.read_text(encoding="utf-8"), str(path), "exec")
        bootstrap = LINUX / "scripts" / "bootstrap-build-host.sh"
        result = subprocess.run(["bash", "-n", str(bootstrap)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, f"{bootstrap}: {result.stderr}")
        for path in sorted((LINUX / "config" / "common" / "hooks").glob("*.hook.chroot")):
            result = subprocess.run(["sh", "-n", str(path)], capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, f"{path}: {result.stderr}")
        for path in sorted((LINUX / "config" / "editions").glob("*/overlay/lib/live/config/*")):
            result = subprocess.run(["sh", "-n", str(path)], capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, f"{path}: {result.stderr}")
        for path in sorted((LINUX / "overlay" / "usr/local/bin").iterdir()):
            result = subprocess.run(["sh", "-n", str(path)], capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, f"{path}: {result.stderr}")
        helper = LINUX / "overlay" / "usr/share/calamares/helpers/calamares-bootloader-config"
        result = subprocess.run(["bash", "-n", str(helper)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, f"{helper}: {result.stderr}")
        auto = LINUX / "config" / "auto" / "config"
        result = subprocess.run(["sh", "-n", str(auto)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, f"{auto}: {result.stderr}")
        self.assertIn("--backports true", auto.read_text(encoding="utf-8"))

    def test_stage_all_editions(self) -> None:
        targets = []
        try:
            for edition in ("gnome", "plasma", "hyprland"):
                target = stager.stage(edition)
                targets.append(target)
                includes = target / "config" / "includes.chroot"
                self.assertTrue((includes / "opt/stitchreaperos/desktop/host.py").is_file())
                self.assertTrue((includes / "opt/stitchreaperos/qaz_academy/site/index.html").is_file())
                self.assertFalse((includes / "opt/stitchreaperos/desktop/qaz-academy.html").exists())
                self.assertTrue((includes / "opt/stitchreaperos/qaz_academy/data/academy.json").is_file())
                self.assertTrue((includes / "etc/os-release").is_file())
                self.assertTrue((includes / "etc/calamares/branding/stitchreaperos/logo.png").is_file())
                self.assertTrue((includes / "usr/share/plymouth/themes/stitchreaperos/wallpaper.png").is_file())
                self.assertTrue((includes / "usr/share/stitchreaperos/help/index.html").is_file())
                for slug in ("gem", "qaz-academy", "stitchrip", "system", "vera"):
                    self.assertTrue(
                        (includes / "usr/share/applications" / f"stitchreaperos-help-{slug}.desktop").is_file()
                    )
                help_wrapper = includes / "usr/local/bin/stitchreaperos-help"
                self.assertTrue(help_wrapper.is_file())
                self.assertTrue(os.access(help_wrapper, os.X_OK))
                helper = includes / "usr/share/calamares/helpers/calamares-bootloader-config"
                self.assertTrue(helper.is_file())
                self.assertTrue(os.access(helper, os.X_OK))
                self.assertFalse((includes / "opt/stitchreaperos/desktop/tests").exists())
                self.assertFalse((includes / "opt/stitchreaperos/qaz_academy/tests").exists())
                self.assertTrue((target / "auto/config").is_file())
                self.assertTrue((target / "config" / "hooks" / "live" / "20-calamares.hook.chroot").is_file())
                self.assertEqual((target / "config" / "edition").read_text().strip(), edition)
                if edition == "hyprland":
                    self.assertTrue((includes / "etc/skel/.config/hypr/hyprland.conf").is_file())
                    self.assertTrue((includes / "etc/skel/.config/waybar/config").is_file())
                    self.assertTrue((includes / "usr/share/applications/stitchreaperos-files.desktop").is_file())
                    live_sddm = includes / "lib/live/config/0086-hyprland-sddm"
                    self.assertTrue(live_sddm.is_file())
                    self.assertTrue(os.access(live_sddm, os.X_OK))
        finally:
            for target in targets:
                shutil.rmtree(target, ignore_errors=True)

    def test_staged_host_serves_the_apps(self) -> None:
        target = stager.stage("gnome")
        payload = target / "config" / "includes.chroot" / "opt" / "stitchreaperos"
        sock = socket.socket()
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
        sock.close()
        env = os.environ.copy()
        env["PYTHONPATH"] = str(payload)
        process = subprocess.Popen(
            [sys.executable, "desktop/host.py", "--host", "127.0.0.1", "--port", str(port)],
            cwd=payload,
            env=env,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
        )
        base = f"http://127.0.0.1:{port}"
        try:
            for _ in range(50):
                if process.poll() is not None:
                    break
                try:
                    with urllib.request.urlopen(f"{base}/api/state", timeout=0.5) as response:
                        if response.status == 200:
                            break
                except (OSError, urllib.error.URLError):
                    time.sleep(0.1)
            else:
                self.fail("staged host did not become ready")

            with urllib.request.urlopen(f"{base}/api/state", timeout=5) as response:
                state = json.load(response)
            self.assertTrue(state["catalog"]["available"])
            self.assertGreater(state["catalog"]["lessons"], 0)

            with urllib.request.urlopen(f"{base}/api/gem", timeout=5) as response:
                gem = json.load(response)
            self.assertGreater(gem["math"]["workbook_subjects"], 0)

            for path, minimum in (
                ("/desktop/gem.html", 10_000),
                ("/qaz-academy", 1_000_000),
                ("/desktop/index.html", 1_000),
            ):
                with urllib.request.urlopen(f"{base}{path}", timeout=10) as response:
                    body = response.read()
                self.assertEqual(response.status, 200, path)
                self.assertGreater(len(body), minimum, path)

            with self.assertRaises(urllib.error.HTTPError) as error:
                urllib.request.urlopen(f"{base}/etc/passwd", timeout=5)
            self.assertEqual(error.exception.code, 404)
        finally:
            process.terminate()
            try:
                process.communicate(timeout=5)
            except subprocess.TimeoutExpired:
                process.kill()
                process.communicate(timeout=5)
            shutil.rmtree(target, ignore_errors=True)

    def test_staged_terminal_entrypoints(self) -> None:
        target = stager.stage("gnome")
        payload = target / "config" / "includes.chroot" / "opt" / "stitchreaperos"
        env = os.environ.copy()
        env["PYTHONPATH"] = str(payload)
        try:
            for module in ("stitchreaperos.terminal", "vera_bishop.leaves.stitchrip"):
                result = subprocess.run(
                    [sys.executable, "-m", module, "--help"],
                    cwd=payload,
                    env=env,
                    capture_output=True,
                    text=True,
                    timeout=30,
                )
                self.assertEqual(result.returncode, 0, f"{module}: {result.stderr}")
                self.assertIn("usage:", result.stdout.lower(), module)
        finally:
            shutil.rmtree(target, ignore_errors=True)

    def test_no_other_platform_imports(self) -> None:
        migration = (LINUX / "migration" / "manifest.json").read_text(encoding="utf-8").lower()
        for platform in ("android_host", "windows", "win32", "macos"):
            self.assertNotIn(platform, migration)


if __name__ == "__main__":
    unittest.main()
