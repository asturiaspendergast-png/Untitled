#!/usr/bin/env python3
"""Run the StitchReaperOS Linux ISO smoke matrix in headless QEMU.

For each edition (GNOME, Plasma, Hyprland) and firmware (BIOS, UEFI), the runner performs:

1. a live-ISO boot and branded-frame screenshot;
2. a second live boot with QEMU ``fw_cfg`` set, which makes the gated service
   request a live autostart and runs Calamares against a blank virtio disk
   with networking disabled;
3. an installed-disk boot, a first-boot serial marker, and a branded-frame
   screenshot.

The runner is intentionally explicit about evidence: a cell is only ``ok`` when
all three phases produce their expected marker or frame. It never claims an ISO
booted when QEMU, OVMF, or the image is unavailable; those cases are ``blocked``
and exit 2. The current Cloud workspace cannot run the real matrix.

Outputs go to ``linux/build/smoke/<edition>/<firmware>/`` and include the QEMU
command log, serial log, screenshots, the raw test disk, and ``smoke.json``.
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import socket
import struct
import subprocess
import sys
import time
import urllib.parse
import zlib
from dataclasses import dataclass
from pathlib import Path
from typing import Iterator

ROOT = Path(__file__).resolve().parent.parent
DIST = ROOT / "dist"
DEFAULT_OUT = ROOT / "build" / "smoke"
VERSION_FILE = ROOT / "VERSION"
EDITIONS = ("gnome", "plasma", "hyprland")
FIRMWARE = ("bios", "uefi")
MIN_PALETTE = 250
MIN_BRIGHT = 400
# A bootloader menu covers a few percent of the screen; a live desktop covers
# much more. Without this, the GRUB menu's branding alone passed as "live".
MIN_COVER = 0.25
PALETTE = {
    "cyan": (0x4D, 0xE6, 0xE0),
    "gold": (0xD9, 0xB6, 0x73),
    "ice": (0xA4, 0xF7, 0xFF),
}
OVMF_CANDIDATES = (
    (
        Path("/usr/share/OVMF/OVMF_CODE_4M.fd"),
        Path("/usr/share/OVMF/OVMF_VARS_4M.fd"),
    ),
    (
        Path("/usr/share/OVMF/OVMF_CODE.fd"),
        Path("/usr/share/OVMF/OVMF_VARS.fd"),
    ),
    (
        Path("/usr/share/edk2/ovmf/OVMF_CODE.fd"),
        Path("/usr/share/edk2/ovmf/OVMF_VARS.fd"),
    ),
    (
        Path("/usr/share/qemu/OVMF_CODE.fd"),
        Path("/usr/share/qemu/OVMF_VARS.fd"),
    ),
)
SERIAL_OK = "STITCHREAPEROS-SMOKE: install-ok"
SERIAL_FAIL = "STITCHREAPEROS-SMOKE: install-fail"
SERIAL_FIRSTBOOT = "STITCHREAPEROS-SMOKE: firstboot-ok"
SERIAL_FIRSTBOOT_FAIL = "STITCHREAPEROS-SMOKE: firstboot-fail"


class Blocked(RuntimeError):
    """A prerequisite is missing; nothing should be booted."""


class SmokeFailed(RuntimeError):
    """QEMU ran, but a phase did not produce the required evidence."""


@dataclass(frozen=True)
class Cell:
    edition: str
    firmware: str
    iso: Path
    out: Path
    disk: Path
    ovmf_vars: Path | None


@dataclass
class Options:
    out: Path
    qemu: str
    ovmf_code: Path | None
    ovmf_vars: Path | None
    memory: int
    smp: int
    disk_size: str
    timeout: float
    install_timeout: float
    firstboot_timeout: float
    poll: float
    no_kvm: bool


def version() -> str:
    return VERSION_FILE.read_text(encoding="utf-8").strip()


def iso_name(edition: str) -> str:
    return f"stitchreaperos-linux-{edition}-{version()}-amd64.iso"


def resolve_qemu(explicit: str | None) -> str:
    if explicit:
        path = Path(explicit)
        if not path.is_file():
            raise Blocked(f"QEMU not found: {path}")
        return str(path.resolve())
    qemu = shutil.which("qemu-system-x86_64")
    if not qemu:
        raise Blocked("qemu-system-x86_64 not found; install qemu-system-x86")
    return qemu


def resolve_ovmf(code: str | None, variables: str | None) -> tuple[Path, Path]:
    if code or variables:
        if not code or not variables:
            raise Blocked("both --ovmf-code and --ovmf-vars are required")
        code_path, vars_path = Path(code), Path(variables)
        if not code_path.is_file():
            raise Blocked(f"OVMF code not found: {code_path}")
        if not vars_path.is_file():
            raise Blocked(f"OVMF vars not found: {vars_path}")
        return code_path, vars_path
    for code_path, vars_path in OVMF_CANDIDATES:
        if code_path.is_file() and vars_path.is_file():
            return code_path, vars_path
    raise Blocked(
        "OVMF firmware not found; install ovmf or pass --ovmf-code/--ovmf-vars"
    )


def parse_size(value: str) -> int:
    suffixes = {"K": 1024, "M": 1024**2, "G": 1024**3, "T": 1024**4}
    text = value.strip().upper()
    if not text:
        raise ValueError("empty size")
    if text[-1] in suffixes:
        number, multiplier = text[:-1], suffixes[text[-1]]
    else:
        number, multiplier = text, 1
    if not number.isdigit() or int(number) <= 0:
        raise ValueError(f"invalid size: {value}")
    return int(number) * multiplier


def has_kvm() -> bool:
    return os.access("/dev/kvm", os.R_OK | os.W_OK)


def qemu_command(cell: Cell, phase: str, options: Options) -> list[str]:
    if phase not in ("live", "install", "firstboot"):
        raise ValueError(f"unknown phase: {phase}")
    out = cell.out / phase
    out.mkdir(parents=True, exist_ok=True)
    command = [
        options.qemu,
        "-name",
        f"stitchreaperos-{cell.edition}-{cell.firmware}-{phase}",
        "-m",
        str(options.memory),
        "-smp",
        str(options.smp),
        "-no-reboot",
        "-rtc",
        "base=utc",
        "-display",
        "none",
        "-vga",
        "std",
        "-nic",
        "none",
        "-boot",
        "c" if phase == "firstboot" else "d",
        "-drive",
        f"file={cell.disk},format=raw,if=virtio,cache=unsafe",
        "-serial",
        f"file:{out / 'serial.log'}",
        "-qmp",
        f"unix:{out / 'qmp.sock'},server=on,wait=off",
        "-pidfile",
        str(out / "qemu.pid"),
    ]
    if phase != "firstboot":
        command += ["-drive", f"file={cell.iso},media=cdrom,readonly=on"]
    if phase == "install":
        command += [
            "-fw_cfg",
            "name=opt/stitchreaperos/smoke,string=install:/dev/vda",
        ]
    if phase == "firstboot":
        command += ["-fw_cfg", "name=opt/stitchreaperos/smoke,string=firstboot"]
    if cell.firmware == "uefi":
        command += [
            "-machine",
            "q35",
            "-drive",
            f"if=pflash,format=raw,readonly=on,file={options.ovmf_code}",
            "-drive",
            f"if=pflash,format=raw,file={cell.ovmf_vars or ''}",
        ]
    else:
        command += ["-machine", "pc"]
    if not options.no_kvm and has_kvm():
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
        return struct.pack(">I", len(payload)) + body + struct.pack(
            ">I", zlib.crc32(body) & 0xFFFFFFFF
        )

    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(raw), 6))
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png)


def tail(path: Path, lines: int = 20) -> str:
    try:
        text = path.read_text(encoding="utf-8", errors="replace").strip().splitlines()
    except OSError:
        return "(no log)"
    return "\n".join(text[-lines:]) or "(empty)"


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
        self._read()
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

    def press_return(self) -> None:
        # HMP ``sendkey`` is the path the workspace boot probe proved; QMP
        # ``send-key`` stays as a fallback.
        try:
            self.command(
                "human-monitor-command",
                {"command-line": "sendkey ret"},
            )
            return
        except (OSError, SmokeFailed):
            pass
        try:
            self.command(
                "send-key",
                {"keys": [{"type": "qcode", "data": "ret"}]},
            )
        except (OSError, SmokeFailed):
            pass

    def close(self) -> None:
        try:
            self.file.close()
            self.socket.close()
        except OSError:
            pass


def start_vm(command: list[str], out: Path) -> tuple[subprocess.Popen, Qmp, object]:
    log = (out / "qemu.log").open("wb")
    process = subprocess.Popen(command, stdout=log, stderr=subprocess.STDOUT)
    try:
        qmp = Qmp(out / "qmp.sock")
    except Exception:
        process.terminate()
        process.wait(timeout=10)
        log.close()
        raise
    return process, qmp, log


def stop_vm(process: subprocess.Popen | None, qmp: Qmp | None, log: object | None) -> None:
    if qmp is not None:
        qmp.close()
    if process is not None and process.poll() is None:
        process.terminate()
        try:
            process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=5)
    if log is not None:
        log.close()


def capture_frame(
    qmp: Qmp,
    out: Path,
    png_name: str,
    timeout: float,
    poll: float,
    press_boot: bool = False,
) -> dict[str, int]:
    deadline = time.monotonic() + timeout
    frame_path = out / "frame.ppm"
    last_stats: dict[str, int] | None = None
    cover = 0.0
    while time.monotonic() < deadline:
        if press_boot:
            qmp.press_return()
        frame_path.unlink(missing_ok=True)
        qmp.command("screendump", {"filename": str(frame_path)})
        wait_for_file(frame_path, 10)
        width, height, pixels = read_ppm(frame_path)
        last_stats = image_stats(pixels)
        cover = last_stats["nonblack"] / (width * height)
        if (
            last_stats["palette"] >= MIN_PALETTE
            and last_stats["bright"] >= MIN_BRIGHT
            and cover >= MIN_COVER
        ):
            write_png(out / png_name, width, height, pixels)
            frame_path.unlink(missing_ok=True)
            return last_stats
        time.sleep(poll)
    raise SmokeFailed(
        f"no branded frame after {timeout:.0f}s: {last_stats or 'no frames'}, "
        f"{cover:.0%} covered (needs {MIN_COVER:.0%}); serial: {out / 'serial.log'}"
    )


def wait_marker(
    serial: Path,
    good: str,
    bad: str | None,
    timeout: float,
    process: subprocess.Popen,
    qmp: Qmp | None = None,
) -> None:
    deadline = time.monotonic() + timeout
    next_key = time.monotonic() + 3
    while time.monotonic() < deadline:
        text = serial.read_text(encoding="utf-8", errors="replace") if serial.is_file() else ""
        if good in text:
            return
        if bad and bad in text:
            raise SmokeFailed(f"guest reported {bad}; serial:\n{tail(serial)}")
        if process.poll() is not None:
            raise SmokeFailed(
                f"QEMU exited with {process.returncode} before {good}; serial:\n{tail(serial)}"
            )
        if qmp is not None and time.monotonic() >= next_key:
            qmp.press_return()
            next_key = time.monotonic() + 3
        time.sleep(0.5)
    raise SmokeFailed(f"timed out after {timeout:.0f}s waiting for {good}; serial:\n{tail(serial)}")


def prepare_cell(cell: Cell, options: Options) -> None:
    if cell.out.exists():
        shutil.rmtree(cell.out)
    cell.out.mkdir(parents=True)
    size = parse_size(options.disk_size)
    with cell.disk.open("wb") as handle:
        handle.truncate(size)
    if cell.firmware == "uefi":
        if options.ovmf_vars is None:
            raise Blocked("UEFI smoke cell has no OVMF vars template")
        shutil.copy2(options.ovmf_vars, cell.out / "ovmf-vars.fd")


def run_cell(cell: Cell, options: Options) -> dict:
    phases: dict[str, dict] = {}
    result = {
        "edition": cell.edition,
        "firmware": cell.firmware,
        "iso": str(cell.iso),
        "iso_bytes": cell.iso.stat().st_size,
        "disk": str(cell.disk),
        "status": "failed",
        "phases": phases,
    }
    try:
        prepare_cell(cell, options)
        if cell.firmware == "uefi":
            cell = Cell(
                cell.edition,
                cell.firmware,
                cell.iso,
                cell.out,
                cell.disk,
                cell.out / "ovmf-vars.fd",
            )

        # Phase 1: the live image must reach a branded desktop with no help.
        live_out = cell.out / "live"
        live = qemu_command(cell, "live", options)
        process, qmp, log = start_vm(live, live_out)
        try:
            stats = capture_frame(
                qmp,
                live_out,
                "live.png",
                options.timeout,
                options.poll,
                press_boot=True,
            )
            phases["live"] = {
                "status": "ok",
                "screenshot": str(live_out / "live.png"),
                "frame": stats,
            }
        finally:
            stop_vm(process, qmp, log)

        # Phase 2: boot with the fw_cfg marker; the guest service runs Calamares
        # against the blank virtio disk with -nic none enforcing offline mode.
        install_out = cell.out / "install"
        install = qemu_command(cell, "install", options)
        process, qmp, log = start_vm(install, install_out)
        try:
            wait_marker(
                install_out / "serial.log",
                SERIAL_OK,
                SERIAL_FAIL,
                options.install_timeout,
                process,
                qmp,
            )
            phases["install"] = {
                "status": "ok",
                "serial": str(install_out / "serial.log"),
                "marker": SERIAL_OK,
            }
        finally:
            stop_vm(process, qmp, log)

        # Phase 3: boot the installed disk only. The same gated service emits a
        # first-boot marker; the screenshot proves the installed desktop painted.
        firstboot_out = cell.out / "firstboot"
        firstboot = qemu_command(cell, "firstboot", options)
        process, qmp, log = start_vm(firstboot, firstboot_out)
        try:
            wait_marker(
                firstboot_out / "serial.log",
                SERIAL_FIRSTBOOT,
                SERIAL_FIRSTBOOT_FAIL,
                options.firstboot_timeout,
                process,
            )
            stats = capture_frame(
                qmp,
                firstboot_out,
                "firstboot.png",
                options.firstboot_timeout,
                options.poll,
                press_boot=True,
            )
            phases["firstboot"] = {
                "status": "ok",
                "screenshot": str(firstboot_out / "firstboot.png"),
                "frame": stats,
                "serial": str(firstboot_out / "serial.log"),
            }
        finally:
            stop_vm(process, qmp, log)

        result["status"] = "ok"
    except Exception as error:  # noqa: BLE001 - report the whole matrix
        result["error"] = str(error)
        result["status"] = "failed"
    result["recorded"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
    cell.out.mkdir(parents=True, exist_ok=True)
    (cell.out / "attempt.json").write_text(
        json.dumps(result, indent=2) + "\n", encoding="utf-8"
    )
    return result


def build_cells(
    editions: tuple[str, ...],
    firmware: tuple[str, ...],
    iso_dir: Path,
    out: Path,
) -> list[Cell]:
    cells = []
    for edition in editions:
        iso = iso_dir / iso_name(edition)
        if not iso.is_file():
            raise Blocked(
                f"ISO not found for {edition}: {iso}; build it with "
                f"`make iso-{edition}` on a root-capable host"
            )
        for item in firmware:
            cell_out = out / edition / item
            cells.append(
                Cell(
                    edition=edition,
                    firmware=item,
                    iso=iso,
                    out=cell_out,
                    disk=cell_out / "disk.raw",
                    ovmf_vars=None,
                )
            )
    return cells


def print_plan(editions: tuple[str, ...], firmware: tuple[str, ...]) -> None:
    for edition in editions:
        for item in firmware:
            print(f"{edition}/{item}: live -> offline install -> first boot")
            print(f"  iso: {DIST / iso_name(edition)}")


def cell_specs(
    editions: tuple[str, ...], firmware: tuple[str, ...]
) -> list[tuple[str, str]]:
    return [(edition, item) for edition in editions for item in firmware]


def probe_host(args: argparse.Namespace, isos: dict[str, Path]) -> dict:
    """Record what this host offers before any boot is attempted."""
    candidate = args.qemu or shutil.which("qemu-system-x86_64")
    probe: dict[str, object] = {
        "date": time.strftime("%Y-%m-%d"),
        "kvm": has_kvm(),
        "display": os.environ.get("DISPLAY", ""),
        "qemu": candidate,
        "ovmf": None,
        "isos": {},
    }
    if candidate:
        try:
            run = subprocess.run(
                [candidate, "--version"], capture_output=True, text=True, timeout=10
            )
            lines = (run.stdout or run.stderr).strip().splitlines()
            probe["qemu_version"] = lines[0] if lines else None
            probe["qemu_version_exit"] = run.returncode
        except (OSError, subprocess.SubprocessError) as error:
            probe["qemu_error"] = str(error)
    for code_path, vars_path in OVMF_CANDIDATES:
        if code_path.is_file() and vars_path.is_file():
            probe["ovmf"] = [str(code_path), str(vars_path)]
            break
    if args.ovmf_code and args.ovmf_vars:
        probe["ovmf"] = [args.ovmf_code, args.ovmf_vars]
    entries: dict[str, dict] = {}
    for name, iso in isos.items():
        entries[name] = {
            "path": str(iso),
            "exists": iso.is_file(),
            "bytes": iso.stat().st_size if iso.is_file() else 0,
        }
    probe["isos"] = entries
    return probe


def record_attempts(
    specs: list[tuple[str, str]],
    out_root: Path,
    status: str,
    reason: str,
    probes: dict,
) -> None:
    """Write a cell record for every requested cell, even when QEMU never ran."""
    out_root.mkdir(parents=True, exist_ok=True)
    for edition, firmware in specs:
        cell_out = out_root / edition / firmware
        cell_out.mkdir(parents=True, exist_ok=True)
        record = {
            "edition": edition,
            "firmware": firmware,
            "status": status,
            "error": reason,
            "recorded": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "phases": {},
            "probes": probes,
        }
        (cell_out / "attempt.json").write_text(
            json.dumps(record, indent=2) + "\n", encoding="utf-8"
        )


def write_report(out_root: Path, report: dict) -> Path:
    out_root.mkdir(parents=True, exist_ok=True)
    path = out_root / "smoke.json"
    path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    return path


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument("--edition", choices=(*EDITIONS, "all"), default="all")
    parser.add_argument("--firmware", choices=(*FIRMWARE, "all"), default="all")
    parser.add_argument("--iso-dir", default=str(DIST), help="directory containing built ISOs")
    parser.add_argument("--out", default=str(DEFAULT_OUT), help="smoke output root")
    parser.add_argument("--qemu", help="qemu-system-x86_64 binary")
    parser.add_argument("--ovmf-code", help="UEFI code firmware")
    parser.add_argument("--ovmf-vars", help="UEFI vars template")
    parser.add_argument("--memory", type=int, default=3072)
    parser.add_argument("--smp", type=int, default=2)
    parser.add_argument("--disk-size", default="12G")
    parser.add_argument("--timeout", type=float, default=300.0, help="live/first-boot frame timeout")
    parser.add_argument("--install-timeout", type=float, default=1800.0)
    parser.add_argument("--firstboot-timeout", type=float, default=300.0)
    parser.add_argument("--poll", type=float, default=1.0)
    parser.add_argument("--no-kvm", action="store_true", help="force TCG even if /dev/kvm exists")
    parser.add_argument("--plan", action="store_true", help="print the matrix and exit")
    parser.add_argument("--dry-run", action="store_true", help="validate inputs and print commands")
    args = parser.parse_args(argv)

    editions = EDITIONS if args.edition == "all" else (args.edition,)
    firmware = FIRMWARE if args.firmware == "all" else (args.firmware,)
    if args.plan:
        print_plan(editions, firmware)
        return 0

    out_root = Path(args.out).resolve()
    iso_dir = Path(args.iso_dir).resolve()
    specs = cell_specs(editions, firmware)
    isos = {
        f"{edition}/{item}": iso_dir / iso_name(edition)
        for edition, item in specs
    }
    probes = probe_host(args, isos)

    try:
        cells = build_cells(editions, firmware, iso_dir, out_root)
        qemu = resolve_qemu(args.qemu)
        ovmf_code: Path | None = None
        ovmf_vars: Path | None = None
        if "uefi" in firmware:
            ovmf_code, ovmf_vars = resolve_ovmf(args.ovmf_code, args.ovmf_vars)
        options = Options(
            out=Path(args.out).resolve(),
            qemu=qemu,
            ovmf_code=ovmf_code,
            ovmf_vars=ovmf_vars,
            memory=args.memory,
            smp=args.smp,
            disk_size=args.disk_size,
            timeout=args.timeout,
            install_timeout=args.install_timeout,
            firstboot_timeout=args.firstboot_timeout,
            poll=args.poll,
            no_kvm=args.no_kvm,
        )
        if args.dry_run:
            for cell in cells:
                if cell.firmware == "uefi":
                    cell = Cell(
                        cell.edition,
                        cell.firmware,
                        cell.iso,
                        cell.out,
                        cell.disk,
                        cell.out / "ovmf-vars.fd",
                    )
                for phase in ("live", "install", "firstboot"):
                    print(f"# {cell.edition}/{cell.firmware}/{phase}")
                    print(" ".join(qemu_command(cell, phase, options)))
                print(f"# iso {cell.iso} ({cell.iso.stat().st_size} bytes)")
            return 0

        out_root.mkdir(parents=True, exist_ok=True)
        results: list[dict] = []
        for cell in cells:
            print(f"smoke {cell.edition}/{cell.firmware} ...", flush=True)
            result = run_cell(cell, options)
            results.append(result)
            print(f"  {result['status']}", flush=True)
        report = {
            "status": "ok" if all(item["status"] == "ok" for item in results) else "failed",
            "qemu": qemu,
            "accel": "kvm" if has_kvm() and not args.no_kvm else "tcg",
            "iso_dir": str(iso_dir),
            "cells": results,
            "probes": probes,
            "limitations": "QEMU smoke only; no physical hardware, Secure Boot, or audio coverage.",
        }
        report_path = write_report(out_root, report)
        print(f"report {report_path}")
        return 0 if report["status"] == "ok" else 1
    except Blocked as error:
        record_attempts(specs, out_root, "blocked", str(error), probes)
        write_report(
            out_root,
            {
                "status": "blocked",
                "error": str(error),
                "date": probes["date"],
                "probes": probes,
                "cells": [
                    {
                        "edition": edition,
                        "firmware": item,
                        "status": "blocked",
                        "error": str(error),
                    }
                    for edition, item in specs
                ],
                "limitations": "No QEMU boot was attempted; a named prerequisite is missing.",
            },
        )
        print(f"BLOCKED: {error}", file=sys.stderr)
        return 2
    except (OSError, ValueError, SmokeFailed) as error:
        record_attempts(specs, out_root, "failed", str(error), probes)
        write_report(
            out_root,
            {
                "status": "failed",
                "error": str(error),
                "date": probes["date"],
                "probes": probes,
                "cells": [
                    {
                        "edition": edition,
                        "firmware": item,
                        "status": "failed",
                        "error": str(error),
                    }
                    for edition, item in specs
                ],
            },
        )
        print(f"FAILED: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
