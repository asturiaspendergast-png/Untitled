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

import smoke_iso  # noqa: E402

FAKE_QEMU = '''#!/usr/bin/env python3
import json, os, socket, sys, time

args = sys.argv[1:]
print("fake-qemu", *args, file=sys.stderr)

def value(flag):
    return args[args.index(flag) + 1] if flag in args else None

qmp = value("-qmp") or ""
path = qmp[5:].split(",")[0] if qmp.startswith("unix:") else ""
serial = value("-serial") or ""
if serial.startswith("file:"):
    serial = serial[5:]
    with open(serial, "w") as handle:
        if "-fw_cfg" in args:
            marker = value("-fw_cfg")
            if "firstboot" in marker:
                handle.write("STITCHREAPEROS-SMOKE: firstboot-ok\\n")
            elif "install" in marker:
                handle.write("STITCHREAPEROS-SMOKE: install-ok\\n")
        handle.flush()
pidfile = value("-pidfile")
if pidfile:
    open(pidfile, "w").write(str(os.getpid()))

def ppm(target):
    w, h = 320, 200
    buf = bytearray(b"P6\\n%d %d\\n255\\n" % (w, h))
    for y in range(h):
        for x in range(w):
            if y < 80:
                rgb = (0x4D, 0xE6, 0xE0)
            elif 20 <= x < 300 and 100 <= y < 104:
                rgb = (0xD9, 0xB6, 0x73)
            elif (x * 7 + y * 3) % 97 == 0:
                rgb = (0xA4, 0xF7, 0xFF)
            else:
                rgb = (2, 5, 7)
            buf.extend(rgb)
    open(target, "wb").write(buf)

if os.path.exists(path):
    os.unlink(path)
server = socket.socket(socket.AF_UNIX)
server.bind(path)
server.listen(1)
conn, _ = server.accept()
stream = conn.makefile("rwb")
stream.write((json.dumps({"QMP": {"version": {}, "capabilities": []}}) + "\\n").encode())
stream.flush()
while True:
    line = stream.readline()
    if not line:
        break
    message = json.loads(line)
    if message.get("execute") == "screendump":
        ppm(message["arguments"]["filename"])
    stream.write((json.dumps({"return": {}}) + "\\n").encode())
    stream.flush()
'''


class SmokeRunnerTests(unittest.TestCase):
    def run_cli(self, *arguments: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPTS / "smoke_iso.py"), *arguments],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_support_files_are_shipped(self) -> None:
        for relative in (
            "overlay/usr/lib/systemd/system/stitchreaperos-smoke.service",
            "overlay/usr/local/lib/stitchreaperos/smoke-install",
            "overlay/usr/local/lib/stitchreaperos/smoke-install-ui",
            "overlay/etc/xdg/autostart/stitchreaperos-smoke.desktop",
            "overlay/usr/share/stitchreaperos-smoke/calamares/modules/partition.conf",
            "overlay/usr/share/stitchreaperos-smoke/calamares/modules/users.conf",
            "config/common/hooks/50-smoke.hook.chroot",
        ):
            self.assertTrue((LINUX / relative).is_file(), relative)
        service = (LINUX / "overlay/usr/lib/systemd/system/stitchreaperos-smoke.service").read_text(
            encoding="utf-8"
        )
        self.assertIn("ConditionPathExists=/sys/firmware/qemu_fw_cfg", service)
        for script in (
            LINUX / "overlay/usr/local/lib/stitchreaperos/smoke-install",
            LINUX / "overlay/usr/local/lib/stitchreaperos/smoke-install-ui",
            LINUX / "config/common/hooks/50-smoke.hook.chroot",
        ):
            result = subprocess.run(["sh", "-n", str(script)], capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, f"{script}: {result.stderr}")

    def test_plan_needs_no_image_or_qemu(self) -> None:
        result = self.run_cli("--plan")
        self.assertEqual(result.returncode, 0, result.stderr)
        for token in (
            "gnome/bios",
            "gnome/uefi",
            "plasma/bios",
            "plasma/uefi",
            "hyprland/bios",
            "hyprland/uefi",
        ):
            self.assertIn(token, result.stdout)

    def test_missing_iso_is_blocked(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = self.run_cli(
                "--edition", "gnome", "--firmware", "bios", "--iso-dir", tmp,
                "--qemu", "/bin/true", "--out", str(Path(tmp) / "out"),
            )
        self.assertEqual(result.returncode, 2, result.stderr)
        self.assertIn("ISO not found", result.stderr)

    def test_missing_uefi_firmware_is_blocked(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            iso = root / smoke_iso.iso_name("gnome")
            iso.write_bytes(b"fake iso")
            result = self.run_cli(
                "--edition", "gnome", "--firmware", "uefi", "--iso-dir", tmp,
                "--qemu", "/bin/true", "--ovmf-code", str(root / "missing-code"),
                "--ovmf-vars", str(root / "missing-vars"),
                "--out", str(root / "out"),
            )
        self.assertEqual(result.returncode, 2, result.stderr)
        self.assertIn("OVMF code not found", result.stderr)

    def test_dry_run_shows_offline_phases(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            iso = root / smoke_iso.iso_name("gnome")
            iso.write_bytes(b"fake iso")
            result = self.run_cli(
                "--edition", "gnome", "--firmware", "bios", "--iso-dir", tmp,
                "--qemu", "/bin/true", "--out", str(root / "out"), "--dry-run",
            )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("-nic none", result.stdout)
        self.assertIn("install:/dev/vda", result.stdout)
        self.assertIn("firstboot", result.stdout)

    def test_fake_qemu_uefi_copies_firmware_vars(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            fake = root / "qemu-system-x86_64"
            fake.write_text(FAKE_QEMU, encoding="utf-8")
            fake.chmod(0o755)
            code = root / "OVMF_CODE.fd"
            variables = root / "OVMF_VARS.fd"
            code.write_bytes(b"code")
            variables.write_bytes(b"vars")
            iso = root / smoke_iso.iso_name("plasma")
            iso.write_bytes(b"fake iso")
            out = root / "out"
            result = self.run_cli(
                "--edition", "plasma", "--firmware", "uefi", "--iso-dir", tmp,
                "--qemu", str(fake), "--out", str(out), "--disk-size", "1M",
                "--ovmf-code", str(code), "--ovmf-vars", str(variables),
                "--timeout", "5", "--install-timeout", "5",
                "--firstboot-timeout", "5", "--poll", "0.1",
            )
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            report = json.loads((out / "smoke.json").read_text(encoding="utf-8"))
            self.assertEqual(report["status"], "ok")
            cell = report["cells"][0]
            self.assertEqual(cell["firmware"], "uefi")
            self.assertEqual(cell["status"], "ok")
            self.assertTrue((out / "plasma" / "uefi" / "ovmf-vars.fd").is_file())
            self.assertIn(
                "if=pflash",
                (out / "plasma" / "uefi" / "live" / "qemu.log").read_text(encoding="utf-8"),
            )

    def test_fake_qemu_runs_live_install_and_firstboot(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            fake = root / "qemu-system-x86_64"
            fake.write_text(FAKE_QEMU, encoding="utf-8")
            fake.chmod(0o755)
            iso = root / smoke_iso.iso_name("gnome")
            iso.write_bytes(b"fake iso")
            out = root / "out"
            result = self.run_cli(
                "--edition", "gnome", "--firmware", "bios", "--iso-dir", tmp,
                "--qemu", str(fake), "--out", str(out), "--disk-size", "1M",
                "--timeout", "5", "--install-timeout", "5",
                "--firstboot-timeout", "5", "--poll", "0.1",
            )
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            report = json.loads((out / "smoke.json").read_text(encoding="utf-8"))
            self.assertEqual(report["status"], "ok")
            cell = report["cells"][0]
            self.assertEqual(cell["status"], "ok")
            self.assertEqual(set(cell["phases"]), {"live", "install", "firstboot"})
            self.assertTrue((out / "gnome" / "bios" / "live" / "live.png").is_file())
            self.assertTrue((out / "gnome" / "bios" / "firstboot" / "firstboot.png").is_file())



if __name__ == "__main__":
    unittest.main()
