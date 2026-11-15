#!/usr/bin/env python3
"""Build StitchReaperOS Linux ISOs from staged live-build trees.

``check`` reports exactly what is missing and exits 2 when the host cannot build.
``iso`` stages an edition, runs lb config/lb build, and copies the image plus a
SHA-256 sidecar into linux/dist/. ``verify`` checks an existing image and sidecar.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

from stage import BUILD, EDITIONS, LINUX, StageError, stage

DIST = LINUX / "dist"
TOOLS = ("lb", "debootstrap", "mksquashfs", "xorriso", "grub-mkrescue", "mcopy")


class BuildError(RuntimeError):
    """The image cannot be built or verified."""


def missing_prerequisites() -> list[str]:
    missing = [tool for tool in TOOLS if not shutil.which(tool)]
    if os.geteuid() != 0:
        missing.append("root")
    return missing


def check() -> int:
    missing = missing_prerequisites()
    payload = {
        "root": os.geteuid() == 0,
        "missing": missing,
        "ready": not missing,
    }
    print(json.dumps(payload, indent=2))
    return 0 if not missing else 2


def _run(command: list[str], cwd: Path) -> None:
    print("+ " + " ".join(command), flush=True)
    try:
        subprocess.run(command, cwd=cwd, check=True)
    except FileNotFoundError as error:
        raise BuildError(f"{command[0]} not found") from error
    except subprocess.CalledProcessError as error:
        raise BuildError(f"command failed with {error.returncode}: {' '.join(command)}") from error


def _sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _find_iso(build_root: Path) -> Path:
    candidates = sorted(build_root.rglob("*.iso"), key=lambda path: path.stat().st_mtime, reverse=True)
    if not candidates:
        raise BuildError(f"lb build finished but no ISO was found under {build_root}")
    return candidates[0]


def build_iso(edition: str) -> Path:
    missing = missing_prerequisites()
    if missing:
        raise BuildError("missing prerequisites: " + ", ".join(missing))

    root = stage(edition)
    _run(["lb", "config"], cwd=root)
    _run(["lb", "build"], cwd=root)

    image = _find_iso(root)
    version = (LINUX / "VERSION").read_text(encoding="utf-8").strip()
    DIST.mkdir(parents=True, exist_ok=True)
    output = DIST / f"stitchreaperos-linux-{edition}-{version}-amd64.iso"
    shutil.copy2(image, output)
    digest = _sha256(output)
    output.with_suffix(output.suffix + ".sha256").write_text(f"{digest}  {output.name}\n", encoding="utf-8")
    print(f"built {output}")
    print(f"sha256 {digest}")
    return output


def verify(edition: str) -> int:
    version = (LINUX / "VERSION").read_text(encoding="utf-8").strip()
    image = DIST / f"stitchreaperos-linux-{edition}-{version}-amd64.iso"
    sidecar = image.with_suffix(image.suffix + ".sha256")
    if not image.is_file():
        print(f"missing image: {image}", file=sys.stderr)
        return 1
    if not sidecar.is_file():
        print(f"missing checksum: {sidecar}", file=sys.stderr)
        return 1
    expected = sidecar.read_text(encoding="utf-8").split()[0]
    actual = _sha256(image)
    if actual != expected:
        print(f"checksum mismatch: expected {expected}, got {actual}", file=sys.stderr)
        return 1
    if shutil.which("xorriso"):
        result = subprocess.run(
            ["xorriso", "-indev", str(image), "-pvd_info"],
            capture_output=True,
            text=True,
        )
        if result.returncode != 0:
            print(result.stderr or result.stdout, file=sys.stderr)
            return 1
        if "STITCHREAPEROS" not in result.stdout.upper():
            print("ISO volume label does not contain STITCHREAPEROS", file=sys.stderr)
            return 1
    print(f"verified {image} ({actual})")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build or verify StitchReaperOS Linux images.")
    parser.add_argument("action", choices=("check", "iso", "verify"))
    parser.add_argument("--edition", choices=EDITIONS, default="gnome")
    args = parser.parse_args(argv)

    try:
        if args.action == "check":
            return check()
        if args.action == "iso":
            build_iso(args.edition)
            return 0
        return verify(args.edition)
    except (BuildError, StageError) as error:
        print(f"build failed: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
