"""Tests for the kiosk ISO recipe. Run: python -m unittest discover -s iso/tests."""

from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
import unittest
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

import build_iso  # noqa: E402

ISO = ROOT / "iso"


class PayloadTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.payload = build_iso.build_payload(dest=build_iso.BUILD / "test-payload")

    @classmethod
    def tearDownClass(cls) -> None:
        shutil.rmtree(cls.payload, ignore_errors=True)

    def test_layout_is_installed_where_the_units_expect(self) -> None:
        for relative in build_iso.EXPECTED_PAYLOAD:
            self.assertTrue((self.payload / relative).is_file(), relative)

    def test_payload_has_no_bytecode(self) -> None:
        self.assertEqual([str(path) for path in self.payload.rglob("__pycache__")], [])

    def test_installed_host_reports_state(self) -> None:
        app = self.payload / "opt" / "stitchreaperos"
        result = subprocess.run(
            [sys.executable, str(app / "desktop" / "host.py"), "--check"],
            cwd=app,
            capture_output=True,
            text=True,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["app"]["desktop_version"], build_iso.version())
        self.assertEqual(data["catalog"]["modules"], 120)
        self.assertEqual(data["catalog"]["lessons"], 368)
        self.assertEqual((data["vera"]["runtime_bones"], data["vera"]["detail_bones"]), (39, 49))
        self.assertFalse(data["vera"]["engine_import"])

    def test_installed_host_serves_the_shell(self) -> None:
        app = self.payload / "opt" / "stitchreaperos"
        process = subprocess.Popen(
            [sys.executable, str(app / "desktop" / "host.py"), "--port", "0"],
            stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL,
            text=True,
        )
        try:
            line = process.stdout.readline()
            match = re.search(r"http://127\.0\.0\.1:(\d+)/", line)
            self.assertIsNotNone(match, line)
            base = f"http://127.0.0.1:{match.group(1)}"

            with urllib.request.urlopen(base + "/", timeout=10) as response:
                self.assertIn("STITCHREAPEROS", response.read().decode("utf-8"))
            with urllib.request.urlopen(
                base + "/art/stitchreaperos/concept_board.png", timeout=10
            ) as response:
                self.assertEqual(response.read(8), b"\x89PNG\r\n\x1a\n")
            with urllib.request.urlopen(base + "/api/state", timeout=10) as response:
                self.assertTrue(json.loads(response.read())["catalog"]["available"])
            with self.assertRaises(urllib.error.HTTPError) as caught:
                urllib.request.urlopen(
                    base + "/desktop/%2e%2e/%2e%2e/pyproject.toml", timeout=10
                )
            self.assertEqual(caught.exception.code, 404)
        finally:
            process.terminate()
            process.wait(timeout=10)
            if process.stdout is not None:
                process.stdout.close()


class UnitTests(unittest.TestCase):
    def read(self, relative: str) -> str:
        return (ISO / relative).read_text(encoding="utf-8")

    def test_kiosk_runs_cage_then_chromium(self) -> None:
        text = self.read("overlay/etc/systemd/system/stitchreaperos-kiosk.service")
        for expected in (
            "User=stitch",
            "PAMName=cage",
            "TTYPath=/dev/tty1",
            "TTYReset=yes",
            "Conflicts=getty@tty1.service",
            "StandardInput=tty-fail",
            "UtmpMode=user",
            "RuntimeDirectory=stitchreaperos",
            "StateDirectory=stitchreaperos",
            "Restart=always",
            "WantedBy=graphical.target",
        ):
            self.assertIn(expected, text)
        self.assertLess(text.index("ExecStart=/usr/bin/cage"), text.index("/usr/bin/chromium"))
        self.assertIn("--app=http://127.0.0.1:8788/", text)
        self.assertIn("--ozone-platform=wayland", text)
        # --kiosk is deliberately absent from the command: known black screen on
        # Ozone/Wayland. The comment above ExecStart names it, so strip comments.
        directives = "\n".join(
            line for line in text.splitlines() if not line.lstrip().startswith("#")
        )
        self.assertNotIn("--kiosk", directives)
        # The Chromium sandbox stays on.
        self.assertNotIn("--no-sandbox", text)

    def test_kiosk_waits_for_the_host_and_owns_tty1(self) -> None:
        text = self.read("overlay/etc/systemd/system/stitchreaperos-kiosk.service")
        self.assertIn("stitchreaperos-host.service", text)
        self.assertIn("ConditionPathExists=/dev/tty1", text)
        self.assertIn("Before=graphical.target", text)

    def test_host_unit_matches_the_real_entry_point(self) -> None:
        text = self.read("overlay/etc/systemd/system/stitchreaperos-host.service")
        self.assertIn(
            "ExecStart=/usr/bin/python3 /opt/stitchreaperos/desktop/host.py --port 8788", text
        )
        self.assertIn("User=stitch", text)
        self.assertIn("ExecStartPre=+/sbin/ip link set lo up", text)
        self.assertIn("AF_NETLINK", text)
        self.assertIn("ProtectSystem=strict", text)
        self.assertIn("WantedBy=graphical.target", text)
        self.assertTrue((ROOT / "desktop" / "host.py").is_file())

    def test_pam_is_auto_login_without_passwords(self) -> None:
        text = self.read("overlay/etc/pam.d/cage")
        self.assertRegex(text, r"(?m)^auth\s+required\s+pam_permit\.so$")
        self.assertIn("pam_systemd.so", text)
        self.assertNotIn("nullok", text)

    def test_os_release_brands_the_image(self) -> None:
        text = self.read("overlay/etc/os-release")
        self.assertIn("ID=stitchreaperos", text)
        self.assertIn("ID_LIKE=debian", text)
        self.assertIn('PRETTY_NAME="StitchReaperOS 0.1.0', text)

    def test_grub_entries(self) -> None:
        text = self.read("grub.cfg")
        self.assertEqual(text.count("menuentry "), 3)
        self.assertIn("set default=0", text)
        self.assertIn("set timeout=3", text)
        self.assertIn("boot=live quiet", text)
        self.assertIn("init=/bin/bash", text)
        self.assertIn("systemd.mask=stitchreaperos-kiosk.service", text)
        self.assertEqual(text.count("linux /live/vmlinuz"), 3)
        self.assertEqual(text.count("initrd /live/initrd.img"), 3)


class PreflightTests(unittest.TestCase):
    def test_check_exits_2_with_reasons_or_reports_ready(self) -> None:
        result = subprocess.run(
            [sys.executable, str(ROOT / "scripts" / "build_iso.py"), "check"],
            capture_output=True,
            text=True,
        )
        output = result.stdout + result.stderr
        if result.returncode == 0:
            self.assertIn("READY", result.stdout)
        else:
            self.assertEqual(result.returncode, 2, output)
            self.assertIn("BLOCKED", output)
            self.assertTrue(
                any(name in output for name in build_iso.HOST_TOOLS + ("root",)), output
            )

    def test_payload_refuses_to_write_outside_the_build_tree(self) -> None:
        with self.assertRaises(build_iso.BuildError):
            build_iso.build_payload(dest=ROOT / "iso" / "nope")


if __name__ == "__main__":
    unittest.main()
