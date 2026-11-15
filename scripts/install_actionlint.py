#!/usr/bin/env python3
"""Install the pinned actionlint binary used by ``make workflows-check``."""

from __future__ import annotations

import argparse
import hashlib
import os
import platform
import shutil
import sys
import tarfile
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

VERSION = "1.7.7"
ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / "build" / "ci" / "actionlint"
RELEASE_BASE = f"https://github.com/rhysd/actionlint/releases/download/v{VERSION}"
CHUNK_SIZE = 1024 * 1024

# Official v1.7.7 checksums from actionlint_1.7.7_checksums.txt.
PLATFORM_ALIASES = {"amd64": "x86_64", "aarch64": "arm64"}
PLATFORMS: dict[tuple[str, str], tuple[str, str]] = {
    ("linux", "x86_64"): (
        "linux_amd64",
        "023070a287cd8cccd71515fedc843f1985bf96c436b7effaecce67290e7e0757",
    ),
    ("linux", "arm64"): (
        "linux_arm64",
        "401942f9c24ed71e4fe71b76c7d638f66d8633575c4016efd2977ce7c28317d0",
    ),
    ("darwin", "x86_64"): (
        "darwin_amd64",
        "28e5de5a05fc558474f638323d736d822fff183d2d492f0aecb2b73cc44584f5",
    ),
    ("darwin", "arm64"): (
        "darwin_arm64",
        "2693315b9093aeacb4ebd91a993fea54fc215057bf0da2659056b4bc033873db",
    ),
}


class InstallError(RuntimeError):
    pass


def platform_asset(
    system: str | None = None,
    machine: str | None = None,
) -> tuple[str, str]:
    system = (system or sys.platform).lower()
    machine = (machine or platform.machine()).lower()
    machine = PLATFORM_ALIASES.get(machine, machine)
    try:
        return PLATFORMS[(system, machine)]
    except KeyError:
        raise InstallError(
            f"pinned actionlint {VERSION} is not published for {system}/{machine}; "
            "supported: Linux and macOS on x86_64 or arm64"
        ) from None


def download(url: str, destination: Path) -> None:
    request = urllib.request.Request(
        url,
        headers={"User-Agent": f"stitchreaperos-actionlint/{VERSION}"},
    )
    with urllib.request.urlopen(request, timeout=120) as response:
        with destination.open("wb") as output:
            shutil.copyfileobj(response, output, length=CHUNK_SIZE)


def verify(path: Path, expected: str) -> None:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(CHUNK_SIZE), b""):
            digest.update(chunk)
    actual = digest.hexdigest()
    if actual != expected:
        raise InstallError(
            f"checksum mismatch for {path.name}: expected {expected}, got {actual}"
        )


def extract(path: Path, destination: Path) -> None:
    with tarfile.open(path, "r:gz") as archive:
        members = [member for member in archive.getmembers() if member.name == "actionlint"]
        if len(members) != 1 or not members[0].isfile():
            raise InstallError(f"{path.name} does not contain a regular actionlint file")
        source = archive.extractfile(members[0])
        if source is None:
            raise InstallError(f"could not read actionlint from {path.name}")
        with source, destination.open("wb") as output:
            shutil.copyfileobj(source, output, length=CHUNK_SIZE)
    destination.chmod(0o755)


def install(target: Path, force: bool) -> None:
    if target.is_file() and os.access(target, os.X_OK) and not force:
        print(f"actionlint already installed at {target}")
        return
    platform_tag, checksum = platform_asset()
    archive_name = f"actionlint_{VERSION}_{platform_tag}.tar.gz"
    url = f"{RELEASE_BASE}/{archive_name}"
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="actionlint-", dir=target.parent) as temporary:
        archive = Path(temporary) / archive_name
        binary = Path(temporary) / "actionlint"
        print(f"downloading actionlint {VERSION} for {platform_tag}...")
        download(url, archive)
        verify(archive, checksum)
        extract(archive, binary)
        os.replace(binary, target)
    print(f"installed actionlint {VERSION} at {target}")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--force",
        action="store_true",
        help="replace an existing binary with the pinned release",
    )
    args = parser.parse_args(argv)
    try:
        install(TARGET, args.force)
    except (InstallError, OSError, tarfile.TarError, urllib.error.URLError) as error:
        print(f"install_actionlint: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
