#!/usr/bin/env python3
"""Boot the kiosk ISO in headless QEMU and save a screenshot.

QEMU runs with ``-display none`` and a QMP socket. The monitor's ``screendump``
command writes a PPM frame; this script converts it to PNG and waits until the
frame contains the StitchReaperOS palette (cyan, gold or ice), then saves
``boot.png`` and ``desktop.png`` under ``build/smoke``. KVM is used when
``/dev/kvm`` is readable, otherwise TCG.

A missing ISO or QEMU exits 2. A guest that never paints the palette exits 1 and
keeps its last frame, QEMU log and serial log for inspection.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import socket
import struct
import subprocess
import sys
import time
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DIST = ROOT / "dist"
DEFAULT_OUT = ROOT / "build" / "smoke"

PALETTE = {
    "cyan": (0x4D, 0xE6, 0xE0),
    "gold": (0xD9, 0xB6, 0x73),
    "ice": (0xA4, 0xF7, 0xFF),
}
MIN_PALETTE = 250
MIN_BRIGHT = 400


class Blocked(RuntimeError):
    """A prerequisite is missing; nothing was booted."""


class SmokeFailed(RuntimeError):
    """QEMU ran but the guest never produced a usable frame."""


def resolve_iso(explicit: str | None) -> Path:
    if explicit:
        path = Path(explicit)
        if not path.is_file():
            raise Blocked(f"ISO not found: {path}")
        return path.resolve()
    candidates = sorted(DIST.glob("stitchreaperos-live-*.iso"))
    if not candidates:
        raise Blocked(
            f"no ISO in {DIST.relative_to(ROOT)}; build one with "
            "`sudo python3 scripts/build_iso.py iso`"
        )
    return candidates[-1]


def resolve_qemu(explicit: str | None) -> str | None:
    if explicit:
        path = Path(explicit)
        if not path.is_file():
            raise Blocked(f"QEMU not found: {path}")
        return str(path.resolve())
    return shutil.which("qemu-system-x86_64")


def has_kvm() -> bool:
    return os.access("/dev/kvm", os.R_OK | os.W_OK)


def build_command(qemu: str, iso: Path, out: Path, gpu: str) -> list[str]:
    socket_path = out / "qmp.sock"
    command = [
        qemu,
        "-name", "stitchreaperos-smoke",
        "-m", "3072",
        "-smp", "2",
        "-no-reboot",
        "-rtc", "base=utc",
        "-display", "none",
        "-vga", gpu,
        "-net", "none",
        "-boot", "d",
        "-drive", f"file={iso},media=cdrom,readonly=on",
        "-qmp", f"unix:{socket_path},server=on,wait=off",
        "-serial", f"file:{out / 'serial.log'}",
        "-pidfile", str(out / "qemu.pid"),
    ]
    if has_kvm():
        command += ["-enable-kvm", "-cpu", "host"]
    else:
        command += ["-accel", "tcg,thread=multi"]
    return command


def wait_for_file(path: Path, timeout: float) -> None:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if path.is_file() and path.stat().st_size > 0:
            return
        time.sleep(0.05)
    raise SmokeFailed(f"QEMU did not write {path.name}")


class Qmp:
    def __init__(self, path: Path, timeout: float = 15.0) -> None:
        deadline = time.monotonic() + timeout
        while not path.exists():
            if time.monotonic() > deadline:
                raise SmokeFailed("QMP socket did not appear")
            time.sleep(0.05)
        self.socket = socket.socket(socket.AF_UNIX, socket.SOCK_STREAM)
        self.socket.settimeout(timeout)
        self.socket.connect(str(path))
        self.file = self.socket.makefile("rwb")
        self._read()  # greeting
        self.command("qmp_capabilities")

    def _read(self) -> dict:
        line = self.file.readline()
        if not line:
            raise SmokeFailed("QMP connection closed")
        return json.loads(line)

    def command(self, name: str, arguments: dict | None = None) -> dict:
        payload: dict[str, object] = {"execute": name}
        if arguments:
            payload["arguments"] = arguments
        self.file.write((json.dumps(payload) + "\n").encode())
        self.file.flush()
        while True:
            message = self._read()
            if "error" in message:
                raise SmokeFailed(f"QMP {name}: {message['error'].get('desc', 'error')}")
            if "return" in message:
                return message["return"]

    def close(self) -> None:
        try:
            self.file.close()
            self.socket.close()
        except OSError:
            pass


def read_ppm(path: Path) -> tuple[int, int, bytes]:
    data = path.read_bytes()
    if not data.startswith(b"P6"):
        raise SmokeFailed(f"{path.name} is not a binary PPM")
    index = 2
    tokens: list[int] = []
    while len(tokens) < 3:
        while index < len(data) and data[index] in b" \t\r\n":
            index += 1
        if index >= len(data):
            raise SmokeFailed("truncated PPM header")
        if data[index:index + 1] == b"#":
            while index < len(data) and data[index] not in b"\r\n":
                index += 1
            continue
        start = index
        while index < len(data) and data[index] not in b" \t\r\n":
            index += 1
        try:
            tokens.append(int(data[start:index]))
        except ValueError as error:
            raise SmokeFailed("unsupported PPM header") from error
    width, height, maximum = tokens
    if maximum != 255:
        raise SmokeFailed(f"unsupported PPM maxval {maximum}")
    if data[index:index + 2] == b"\r\n":
        index += 2
    else:
        index += 1
    pixels = data[index:index + width * height * 3]
    if len(pixels) != width * height * 3:
        raise SmokeFailed("truncated PPM pixel data")
    return width, height, pixels


def image_stats(pixels: bytes) -> dict[str, int]:
    bright = palette = nonblack = 0
    for index in range(0, len(pixels), 3):
        red, green, blue = pixels[index], pixels[index + 1], pixels[index + 2]
        if max(red, green, blue) > 12:
            nonblack += 1
        if max(red, green, blue) > 90:
            bright += 1
        for target in PALETTE.values():
            if abs(red - target[0]) + abs(green - target[1]) + abs(blue - target[2]) <= 90:
                palette += 1
                break
    return {"palette": palette, "bright": bright, "nonblack": nonblack}


def write_png(path: Path, width: int, height: int, pixels: bytes) -> None:
    raw = bytearray()
    stride = width * 3
    for row in range(height):
        raw.append(0)
        raw += pixels[row * stride:(row + 1) * stride]

    def chunk(tag: bytes, payload: bytes) -> bytes:
        body = tag + payload
        return struct.pack(">I", len(payload)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(raw), 6))
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png)


def tail(path: Path, lines: int = 15) -> str:
    try:
        text = path.read_text(encoding="utf-8", errors="replace").strip().splitlines()
    except OSError:
        return "(no log)"
    return "\n".join(text[-lines:]) or "(empty)"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for block in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest()


def run(iso: Path, qemu: str, out: Path, args: argparse.Namespace) -> int:
    out.mkdir(parents=True, exist_ok=True)
    for name in ("qmp.sock", "qemu.pid", "serial.log", "qemu.log", "frame.ppm"):
        (out / name).unlink(missing_ok=True)

    command = build_command(qemu, iso, out, args.gpu)
    log_path = out / "qemu.log"
    log = log_path.open("wb")
    process = None
    qmp = None
    started = time.monotonic()
    accel = "kvm" if has_kvm() else "tcg"
    first_stats: dict[str, int] | None = None
    last_stats: dict[str, int] | None = None
    last_frame: tuple[int, int, bytes] | None = None
    width = height = 0

    try:
        try:
            process = subprocess.Popen(command, stdout=log, stderr=subprocess.STDOUT)
        except OSError as error:
            raise SmokeFailed(f"could not start QEMU: {error}") from error
        try:
            qmp = Qmp(out / "qmp.sock")
        except SmokeFailed as error:
            raise SmokeFailed(f"{error}\n{tail(log_path)}") from error
        deadline = time.monotonic() + args.timeout
        frame_path = out / "frame.ppm"

        while time.monotonic() < deadline:
            if process.poll() is not None:
                raise SmokeFailed(
                    f"QEMU exited with {process.returncode}\n" + tail(log_path)
                )
            frame_path.unlink(missing_ok=True)
            qmp.command("screendump", {"filename": str(frame_path)})
            wait_for_file(frame_path, 10)
            width, height, pixels = read_ppm(frame_path)
            last_frame = (width, height, pixels)
            stats = image_stats(pixels)
            last_stats = stats
            if stats["palette"] >= MIN_PALETTE and stats["bright"] >= MIN_BRIGHT:
                if first_stats is None:
                    first_stats = stats
                    write_png(out / "boot.png", width, height, pixels)
                write_png(out / "desktop.png", width, height, pixels)
                break
            time.sleep(args.poll)
        else:
            if last_frame is not None:
                write_png(out / "last.png", *last_frame)
            raise SmokeFailed(
                f"no StitchReaperOS palette after {args.timeout:.0f}s: {last_stats or 'no frames'}\n"
                f"serial: {out / 'serial.log'}\n" + tail(out / "serial.log")
            )

        if args.settle > 0:
            time.sleep(args.settle)
            if process.poll() is not None:
                raise SmokeFailed(f"QEMU exited during settle\n" + tail(log_path))
            frame_path.unlink(missing_ok=True)
            qmp.command("screendump", {"filename": str(frame_path)})
            wait_for_file(frame_path, 10)
            width, height, pixels = read_ppm(frame_path)
            final_stats = image_stats(pixels)
            last_stats = final_stats
            if final_stats["palette"] < MIN_PALETTE or final_stats["bright"] < MIN_BRIGHT:
                write_png(out / "last.png", width, height, pixels)
                raise SmokeFailed(
                    f"frame went blank after boot: {final_stats}\n"
                    f"serial: {out / 'serial.log'}\n" + tail(out / "serial.log")
                )
            write_png(out / "desktop.png", width, height, pixels)

        elapsed = time.monotonic() - started
        report = {
            "status": "ok",
            "iso": str(iso),
            "iso_sha256": sha256(iso),
            "qemu": qemu,
            "accel": accel,
            "gpu": args.gpu,
            "resolution": f"{width}x{height}",
            "first_frame": first_stats,
            "final_frame": last_stats,
            "elapsed_s": round(elapsed, 1),
            "screenshots": {
                "boot": str(out / "boot.png"),
                "desktop": str(out / "desktop.png"),
            },
            "serial_log": str(out / "serial.log"),
            "qemu_log": str(out / "qemu.log"),
        }
        (out / "smoke.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(f"booted {iso.name} with {accel} in {elapsed:.0f}s at {width}x{height}")
        print(f"  palette {last_stats['palette']} px · bright {last_stats['bright']} px")
        print(f"  screenshot {out / 'desktop.png'}")
        print(f"  report     {out / 'smoke.json'}")
        return 0
    finally:
        if qmp is not None:
            qmp.close()
        if process is not None and process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=10)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=5)
        log.close()
        for name in ("qmp.sock", "qemu.pid"):
            (out / name).unlink(missing_ok=True)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument("--iso", help="image to boot (default: newest dist/stitchreaperos-live-*.iso)")
    parser.add_argument("--qemu", help="qemu-system-x86_64 binary (default: from PATH)")
    parser.add_argument("--out", default=str(DEFAULT_OUT), help="output directory")
    parser.add_argument("--timeout", type=float, default=240.0, help="seconds to wait for a branded frame")
    parser.add_argument("--settle", type=float, default=8.0, help="seconds to wait after the first branded frame")
    parser.add_argument("--poll", type=float, default=3.0, help="seconds between frames")
    parser.add_argument("--gpu", choices=("std", "virtio"), default="std", help="QEMU VGA device")
    parser.add_argument("--dry-run", action="store_true", help="print the QEMU command and exit")
    args = parser.parse_args(argv)

    try:
        iso = resolve_iso(args.iso)
        qemu = resolve_qemu(args.qemu)
        if args.dry_run:
            command = build_command(qemu or "qemu-system-x86_64", iso, Path(args.out).resolve(), args.gpu)
            print(" ".join(command))
            print(f"iso  {iso} ({iso.stat().st_size} bytes)")
            return 0
        if qemu is None:
            raise Blocked(
                "qemu-system-x86_64 not found; install qemu-system-x86 "
                "(and qemu-utils for image tools)"
            )
        return run(iso, qemu, Path(args.out).resolve(), args)
    except Blocked as error:
        print(f"BLOCKED: {error}", file=sys.stderr)
        return 2
    except SmokeFailed as error:
        print(f"FAILED: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
