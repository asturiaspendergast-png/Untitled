#!/usr/bin/env python3
"""Build StitchReaperOS Linux ISOs from staged live-build trees.

``check`` reports exactly what is missing and exits 2 when the host cannot build.
``iso`` stages an edition, runs lb config/lb build, and copies the image plus a
SHA-256 sidecar into linux/dist/. ``verify`` checks an existing image and
sidecar, then requires ``xorriso`` to read the ISO volume label; a missing image,
missing sidecar, absent ``xorriso``, checksum mismatch or foreign label exits 1.
``check`` reports the pinned Debian 13.8 host as a ``missing`` entry and exits 2
while the host is blocked.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import platform
import shutil
import subprocess
import sys
from pathlib import Path

from stage import BUILD, EDITIONS, LINUX, StageError, stage

DIST = LINUX / "dist"
TOOLS = ("lb", "debootstrap", "mksquashfs", "xorriso", "grub-mkrescue", "mcopy")
OS_RELEASE = Path("/etc/os-release")
DEBIAN_VERSION = Path("/etc/debian_version")
HOST_RELEASE = "13.8"
HOST_SUITE = "trixie"
HOST_ARCHES = ("amd64", "x86_64")


class BuildError(RuntimeError):
    """The image cannot be built or verified."""


def _release_values(path: Path) -> dict[str, str]:
    """Read an os-release file without root or a shell."""
    try:
        lines = path.read_text(encoding="utf-8").splitlines()
    except OSError:
        return {}
    values: dict[str, str] = {}
    for line in lines:
        text = line.strip()
        if not text or text.startswith("#") or "=" not in text:
            continue
        key, value = text.split("=", 1)
        values[key] = value.strip().strip('"').strip("'")
    return values


def host_problems(
    os_release: Path = OS_RELEASE,
    debian_version: Path = DEBIAN_VERSION,
    machine: str | None = None,
) -> list[str]:
    """Name why this host is not the pinned Debian 13.8 trixie amd64 host."""
    values = _release_values(os_release)
    try:
        point = debian_version.read_text(encoding="utf-8").strip()
    except OSError:
        point = ""
    arch = machine or platform.machine()
    name = values.get("PRETTY_NAME") or values.get("NAME") or "unknown host"
    valid = (
        values.get("ID") == "debian"
        and values.get("VERSION_ID") == "13"
        and values.get("VERSION_CODENAME") == HOST_SUITE
        and point == HOST_RELEASE
        and arch in HOST_ARCHES
    )
    if valid:
        return []
    return [
        "Debian 13.8 trixie amd64 host "
        f"(found {name} ({arch}), /etc/debian_version={point or 'missing'})"
    ]


def iso_volume(edition: str) -> str:
    """The live-build ISO volume label for one edition."""
    return f"STITCHREAPEROS_{edition.upper()}"


def missing_prerequisites(
    *,
    os_release: Path = OS_RELEASE,
    debian_version: Path = DEBIAN_VERSION,
    machine: str | None = None,
) -> list[str]:
    missing = [tool for tool in TOOLS if not shutil.which(tool)]
    missing.extend(host_problems(os_release, debian_version, machine))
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
    if not shutil.which("xorriso"):
        print("xorriso not found; cannot verify the ISO volume label", file=sys.stderr)
        return 1
    result = subprocess.run(
        ["xorriso", "-indev", str(image), "-pvd_info"],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        print(result.stderr or result.stdout, file=sys.stderr)
        return 1
    label = iso_volume(edition)
    if label not in result.stdout.upper():
        print(f"ISO volume label does not contain {label}", file=sys.stderr)
        return 1
    print(f"verified {image} ({actual})")
    return 0


def main(argv: list[str] | None = None) -> int:
    # The cloud build guest runs as root with umask 0077, so debootstrap creates
    # `/`, `/etc` and `/usr` as 0700 in the squashfs and no live user can log in.
    # 0022 makes every staged directory and file world-readable.
    os.umask(0o022)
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
