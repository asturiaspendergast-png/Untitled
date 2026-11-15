"""Tests for the headless QEMU smoke test. Run: python -m unittest discover -s iso/tests."""

from __future__ import annotations

import json
import struct
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

import smoke_iso  # noqa: E402

FAKE_QEMU = '''#!/usr/bin/env python3
import json, os, socket, sys, time

args = sys.argv[1:]

def value(flag):
    return args[args.index(flag) + 1] if flag in args else None

qmp = value("-qmp") or ""
path = qmp[5:].split(",")[0] if qmp.startswith("unix:") else ""
serial = value("-serial") or ""
if serial.startswith("file:"):
    open(serial[5:], "w").write("fake serial: kiosk unit started\\n")
pidfile = value("-pidfile")
if pidfile:
    open(pidfile, "w").write(str(os.getpid()))

def ppm(target):
    w, h = 320, 200
    buf = bytearray(b"P6\\n%d %d\\n255\\n" % (w, h))
    for y in range(h):
        for x in range(w):
            if 20 <= x < 140 and 20 <= y < 60:
                rgb = (0x4d, 0xe6, 0xe0)
            elif 20 <= x < 300 and 100 <= y < 104:
                rgb = (0xd9, 0xb6, 0x73)
            elif (x * 7 + y * 3) % 97 == 0:
                rgb = (0xa4, 0xf7, 0xff)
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
while True:
    time.sleep(1)
'''


class PpmPngTests(unittest.TestCase):
    def test_ppm_roundtrip_and_png(self) -> None:
        width, height = 4, 3
        pixels = bytes(
            [
                0x4D, 0xE6, 0xE0, 0xD9, 0xB6, 0x73, 0x00, 0x00, 0x00, 0xFF, 0xFF, 0xFF,
                0x02, 0x05, 0x07, 0x4D, 0xE6, 0xE0, 0xD9, 0xB6, 0x73, 0x00, 0x00, 0x00,
                0xFF, 0xFF, 0xFF, 0x02, 0x05, 0x07, 0x4D, 0xE6, 0xE0, 0xD9, 0xB6, 0x73,
            ]
        )
        with tempfile.TemporaryDirectory() as tmp:
            ppm = Path(tmp) / "frame.ppm"
            png = Path(tmp) / "frame.png"
            ppm.write_bytes(b"P6\n4 3\n255\n" + pixels)
            parsed_width, parsed_height, parsed = smoke_iso.read_ppm(ppm)
            self.assertEqual((parsed_width, parsed_height), (width, height))
            self.assertEqual(parsed, pixels)
            smoke_iso.write_png(png, width, height, pixels)
            data = png.read_bytes()
            self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n")
            self.assertEqual(struct.unpack(">II", data[16:24]), (width, height))

    def test_stats_count_the_palette(self) -> None:
        pixels = bytes([0x4D, 0xE6, 0xE0] * 300 + [0xD9, 0xB6, 0x73] * 200 + [0, 0, 0] * 500)
        stats = smoke_iso.image_stats(pixels)
        self.assertEqual(stats["palette"], 500)
        self.assertEqual(stats["nonblack"], 500)
        self.assertEqual(stats["bright"], 500)


class CliTests(unittest.TestCase):
    def run_cli(self, *arguments: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(ROOT / "scripts" / "smoke_iso.py"), *arguments],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_missing_iso_is_blocked(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = self.run_cli("--iso", str(Path(tmp) / "missing.iso"), "--dry-run")
        self.assertEqual(result.returncode, 2, result.stderr)
        self.assertIn("ISO not found", result.stderr)

    def test_missing_qemu_is_blocked(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            iso = Path(tmp) / "image.iso"
            iso.write_bytes(b"not really an iso")
            result = self.run_cli("--iso", str(iso), "--qemu", str(Path(tmp) / "no-qemu"))
        self.assertEqual(result.returncode, 2, result.stderr)
        self.assertIn("QEMU not found", result.stderr)

    def test_dry_run_prints_headless_command(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            iso = Path(tmp) / "image.iso"
            iso.write_bytes(b"not really an iso")
            result = self.run_cli(
                "--iso", str(iso), "--qemu", "/bin/true", "--dry-run", "--out", str(Path(tmp) / "out")
            )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("-display none", result.stdout)
        self.assertIn("qmp.sock", result.stdout)
        if not smoke_iso.has_kvm():
            self.assertIn("-accel tcg", result.stdout)

    def test_fake_qemu_produces_a_screenshot(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            fake = root / "qemu-system-x86_64"
            fake.write_text(FAKE_QEMU, encoding="utf-8")
            fake.chmod(0o755)
            iso = root / "image.iso"
            iso.write_bytes(b"fake iso for qmp")
            out = root / "out"
            result = self.run_cli(
                "--iso", str(iso), "--qemu", str(fake), "--out", str(out),
                "--timeout", "20", "--settle", "0.2", "--poll", "0.2",
            )
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertTrue((out / "desktop.png").is_file())
            self.assertEqual((out / "desktop.png").read_bytes()[:8], b"\x89PNG\r\n\x1a\n")
            self.assertTrue((out / "boot.png").is_file())
            report = json.loads((out / "smoke.json").read_text(encoding="utf-8"))
            self.assertEqual(report["status"], "ok")
            self.assertEqual(report["resolution"], "320x200")
            self.assertGreaterEqual(report["final_frame"]["palette"], smoke_iso.MIN_PALETTE)


if __name__ == "__main__":
    unittest.main()
