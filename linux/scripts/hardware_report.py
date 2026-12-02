#!/usr/bin/env python3
"""Collect a hardware/boot report without root or a graphical session."""

from __future__ import annotations

import argparse
import shutil
import subprocess
import tarfile
import tempfile
from datetime import datetime, timezone
from pathlib import Path

FILES = (
    "proc/cpuinfo",
    "proc/meminfo",
    "proc/cmdline",
    "proc/version",
    "sys/class/dmi/id/sys_vendor",
    "sys/class/dmi/id/product_name",
    "sys/class/dmi/id/product_version",
    "sys/class/dmi/id/board_name",
    "sys/class/dmi/id/bios_version",
    "etc/os-release",
)
COMMANDS = (
    ("uname", ("uname", "-a")),
    ("lspci", ("lspci", "-nn")),
    ("lsusb", ("lsusb",)),
    ("lsblk", ("lsblk", "-o", "NAME,TYPE,SIZE,MODEL")),
    ("df", ("df", "-h")),
    ("failed-units", ("systemctl", "--failed", "--no-pager")),
    ("boot-errors", ("journalctl", "-b", "-p", "err", "-n", "200", "--no-pager")),
)


def _read(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8", errors="replace")
    except OSError as error:
        return f"(unavailable: {error})\n"


def collect(output: Path, *, root: Path = Path("/"), commands: bool = True) -> Path:
    """Write ``output`` as a tar.gz with files under ``stitchreaperos-hardware/``."""
    output = output.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="stitchreaperos-hardware-") as temporary:
        tree = Path(temporary) / "stitchreaperos-hardware"
        (tree / "files").mkdir(parents=True)
        (tree / "commands").mkdir()
        summary = [
            "StitchReaperOS hardware report",
            f"collected: {datetime.now(timezone.utc).isoformat(timespec='seconds')}",
            f"source root: {root}",
            "",
            "Files:",
        ]
        for relative in FILES:
            body = _read(root / relative)
            name = relative.replace("/", "_")
            (tree / "files" / name).write_text(body, encoding="utf-8")
            summary.append(f"  {relative}: {len(body)} bytes")
        summary.append("")
        summary.append("Commands:")
        if commands:
            for name, argv in COMMANDS:
                executable = shutil.which(argv[0])
                if not executable:
                    (tree / "commands" / f"{name}.txt").write_text(
                        f"(unavailable: {argv[0]} not on PATH)\n", encoding="utf-8"
                    )
                    summary.append(f"  {name}: unavailable")
                    continue
                try:
                    result = subprocess.run(
                        list(argv), capture_output=True, text=True, timeout=30, check=False
                    )
                    body = result.stdout + result.stderr
                    (tree / "commands" / f"{name}.txt").write_text(
                        body or f"(exit {result.returncode}, no output)\n", encoding="utf-8"
                    )
                    summary.append(f"  {name}: exit {result.returncode}")
                except (OSError, subprocess.SubprocessError) as error:
                    (tree / "commands" / f"{name}.txt").write_text(
                        f"(failed: {error})\n", encoding="utf-8"
                    )
                    summary.append(f"  {name}: failed")
        else:
            summary.append("  skipped by request")
        (tree / "summary.txt").write_text("\n".join(summary) + "\n", encoding="utf-8")
        with tarfile.open(output, "w:gz") as archive:
            for path in sorted(tree.rglob("*")):
                if path.is_file():
                    archive.add(path, arcname=path.relative_to(tree.parent).as_posix())
    return output


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Collect a StitchReaperOS hardware report.")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--root", type=Path, default=Path("/"))
    parser.add_argument("--no-commands", action="store_true")
    args = parser.parse_args(argv)
    try:
        output = collect(args.output, root=args.root, commands=not args.no_commands)
    except OSError as error:
        print(f"hardware report failed: {error}")
        return 1
    print(output)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
