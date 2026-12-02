#!/usr/bin/env python3
"""Build the staged StitchReaperOS payload as an installable .deb.

The package contains the staged payload under ``/opt/stitchreaperos`` and a
minimal Debian control file. Building and extracting the package is
unprivileged; installing it into a running system is a separate root-gated
step.

    python3 scripts/payload_deb.py --edition gnome
    python3 scripts/payload_deb.py --stage-root build/gnome --output /tmp/payload.deb
"""

from __future__ import annotations

import argparse
import io
import os
import shutil
import subprocess
import sys
import tarfile
import tempfile
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
VERSION_FILE = LINUX / "VERSION"
DIST = LINUX / "dist"
INCLUDES_PATH = Path("config") / "includes.chroot"
PAYLOAD_PATH = Path("opt") / "stitchreaperos"
UNIT_PATH = Path("usr") / "lib" / "systemd" / "user" / "stitchreaperos-host.service"
HELP_PATH = Path("usr") / "share" / "stitchreaperos" / "help"
AUTOSTART_PATH = Path("etc") / "xdg" / "autostart" / "stitchreaperos-welcome.desktop"
APPLICATIONS_PATH = Path("usr") / "share" / "applications"
LOCAL_BIN_PATH = Path("usr") / "local" / "bin"
PRIMARY_LAUNCHERS = (
    "stitchreaperos-shell.desktop",
    "stitchreaperos-terminal.desktop",
    "stitchreaperos-gem.desktop",
    "stitchreaperos-academy.desktop",
    "stitchreaperos-vera.desktop",
    "stitchreaperos-files.desktop",
    "stitchreaperos-notes.desktop",
    "stitchreaperos-settings.desktop",
    "stitchreaperos-browser.desktop",
)
IGNORE = shutil.ignore_patterns("__pycache__", "*.pyc", ".pytest_cache")
EPOCH = 1_704_067_200  # 2024-01-01 UTC; deterministic package mtimes.


class PayloadDebError(RuntimeError):
    """The payload package could not be built or verified."""


def is_owned(relative: str) -> bool:
    """Whether a package path belongs to the StitchReaper payload install.

    The package deliberately does not own the base OS: ``etc/os-release``,
    desktop packages and the installer stay with the image.
    """
    if relative.startswith("./"):
        relative = relative[2:]
    payload = PAYLOAD_PATH.as_posix()
    if relative == payload or relative.startswith(payload + "/"):
        return True
    if relative in {
        (LOCAL_BIN_PATH / "stitchrip").as_posix(),
        (LOCAL_BIN_PATH / "vera-bishop").as_posix(),
    }:
        return True
    if relative.startswith((LOCAL_BIN_PATH / "stitchreaperos").as_posix()):
        return True
    if (
        relative.startswith((APPLICATIONS_PATH / "stitchreaperos-").as_posix())
        and relative.endswith(".desktop")
    ):
        return True
    if relative == UNIT_PATH.as_posix():
        return True
    if relative == AUTOSTART_PATH.as_posix():
        return True
    help_path = HELP_PATH.as_posix()
    return relative == help_path or relative.startswith(help_path + "/")


def version() -> str:
    try:
        value = VERSION_FILE.read_text(encoding="utf-8").strip()
    except OSError as error:
        raise PayloadDebError(f"cannot read {VERSION_FILE}: {error}") from error
    if not value or "/" in value:
        raise PayloadDebError(f"invalid version in {VERSION_FILE}")
    return value


def _payload_from_stage(stage_root: Path) -> Path:
    payload = stage_root / "config" / "includes.chroot" / PAYLOAD_PATH
    if not payload.is_dir():
        raise PayloadDebError(f"stage has no payload at {payload}")
    return payload


def _payload_size(root: Path) -> int:
    return sum(path.stat().st_size for path in root.rglob("*") if path.is_file())


def _set_times(root: Path) -> None:
    for directory, _, files in os.walk(root, topdown=False):
        for name in files:
            os.utime(Path(directory) / name, (EPOCH, EPOCH))
        os.utime(directory, (EPOCH, EPOCH))
    os.utime(root, (EPOCH, EPOCH))


def _owned_paths(stage_root: Path) -> list[Path]:
    """Every staged path the package owns, or fail before building a partial deb."""
    includes = stage_root / INCLUDES_PATH
    owned: list[Path] = []
    for relative in (PAYLOAD_PATH, UNIT_PATH, HELP_PATH, AUTOSTART_PATH):
        if not (includes / relative).exists():
            raise PayloadDebError(f"stage has no {relative.as_posix()}")
        owned.append(relative)

    for name in ("stitchrip", "vera-bishop"):
        relative = LOCAL_BIN_PATH / name
        if not (includes / relative).is_file():
            raise PayloadDebError(f"stage has no {relative.as_posix()}")
        owned.append(relative)

    wrappers = sorted(
        path.relative_to(includes)
        for path in (includes / LOCAL_BIN_PATH).glob("stitchreaperos*")
        if path.is_file()
    )
    if not wrappers:
        raise PayloadDebError("stage has no stitchreaperos wrappers")
    owned.extend(wrappers)

    launchers = sorted(
        path.relative_to(includes)
        for path in (includes / APPLICATIONS_PATH).glob("stitchreaperos-*.desktop")
        if path.is_file()
    )
    names = {path.name for path in launchers}
    missing = [name for name in PRIMARY_LAUNCHERS if name not in names]
    if missing:
        raise PayloadDebError("stage has no primary launcher: " + ", ".join(missing))
    owned.extend(launchers)
    return owned


def _copy_owned(includes: Path, root: Path, owned: list[Path]) -> None:
    for relative in owned:
        source = includes / relative
        target = root / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        if source.is_dir():
            shutil.copytree(source, target, ignore=IGNORE, symlinks=True)
        else:
            shutil.copy2(source, target)


def _owned_size(root: Path, owned: list[Path]) -> int:
    total = 0
    for relative in owned:
        path = root / relative
        if path.is_file():
            total += path.stat().st_size
        elif path.is_dir():
            total += _payload_size(path)
    return total


def _control(installed_kib: int, package_version: str) -> str:
    return (
        "Package: stitchreaperos-linux\n"
        f"Version: {package_version}\n"
        "Section: misc\n"
        "Priority: optional\n"
        "Architecture: all\n"
        "Depends: python3 (>= 3.11)\n"
        f"Installed-Size: {installed_kib}\n"
        "Maintainer: StitchReaperOS <noreply@stitchreaperos.invalid>\n"
        "Description: StitchReaperOS Linux payload\n"
        " The staged desktop host, QAZ Academy, Gem, Vera Bishop, mathematics\n"
        " engine and StitchRIP payload at /opt/stitchreaperos.\n"
    )


def build(
    edition: str = "gnome",
    *,
    stage_root: Path | None = None,
    output: Path | None = None,
) -> Path:
    """Build a payload .deb and return its path.

    ``stage_root`` is a test seam: pass ``build/gnome`` to package an existing
    stage. When omitted, a temporary stage is created and removed.
    """
    dpkg = shutil.which("dpkg-deb")
    if not dpkg:
        raise PayloadDebError("dpkg-deb not found; install dpkg")

    package_version = version()
    output = (output or DIST / f"stitchreaperos-linux_{package_version}_all.deb").resolve()
    output.parent.mkdir(parents=True, exist_ok=True)

    temporary: tempfile.TemporaryDirectory[str] | None = None
    if stage_root is None:
        temporary = tempfile.TemporaryDirectory(prefix="stitch-stage-")
        from stage import stage  # sibling script, imported only when needed

        stage_root = stage(edition, build_root=Path(temporary.name))

    try:
        _payload_from_stage(stage_root)
        with tempfile.TemporaryDirectory(prefix="stitch-deb-") as work:
            root = Path(work) / "root"
            includes = stage_root / INCLUDES_PATH
            owned = _owned_paths(stage_root)
            _copy_owned(includes, root, owned)

            control = root / "DEBIAN" / "control"
            control.parent.mkdir()
            installed_kib = max(1, (_owned_size(root, owned) + 1023) // 1024)
            control.write_text(_control(installed_kib, package_version), encoding="utf-8")
            _set_times(root)

            command = [
                dpkg,
                "--root-owner-group",
                "-Zxz",
                "--build",
                str(root),
                str(output),
            ]
            env = os.environ.copy()
            env.update(
                {
                    "LC_ALL": "C",
                    "TZ": "UTC",
                    "SOURCE_DATE_EPOCH": str(EPOCH),
                }
            )
            result = subprocess.run(command, capture_output=True, text=True, env=env)
            if result.returncode != 0:
                detail = result.stderr.strip() or result.stdout.strip() or "dpkg-deb failed"
                raise PayloadDebError(detail)

        info = subprocess.run(
            [dpkg, "--info", str(output)],
            capture_output=True,
            text=True,
        )
        if info.returncode != 0:
            raise PayloadDebError(info.stderr.strip() or "dpkg-deb --info failed")
        _verify_package(output)
        return output
    except OSError as error:
        raise PayloadDebError(str(error)) from error
    finally:
        if temporary is not None:
            temporary.cleanup()


def package_files(deb: Path) -> list[str]:
    """Every file path in the package's data archive, without extracting it."""
    dpkg = shutil.which("dpkg-deb")
    if not dpkg:
        raise PayloadDebError("dpkg-deb not found; install dpkg")
    result = subprocess.run(
        [dpkg, "--fsys-tarfile", str(deb)],
        capture_output=True,
    )
    if result.returncode != 0:
        detail = result.stderr.decode("utf-8", "replace").strip()
        raise PayloadDebError(detail or "dpkg-deb --fsys-tarfile failed")
    try:
        with tarfile.open(fileobj=io.BytesIO(result.stdout), mode="r:") as archive:
            names = []
            for member in archive.getmembers():
                name = member.name
                if name.startswith("./"):
                    name = name[2:]
                if not name or name == "." or member.isdir():
                    continue
                names.append(name.rstrip("/"))
    except tarfile.TarError as error:
        raise PayloadDebError(f"cannot read package archive: {error}") from error
    return sorted(set(names))


def _verify_package(deb: Path) -> None:
    """Fail if the package owns foreign files or misses a required surface."""
    files = package_files(deb)
    unexpected = [name for name in files if not is_owned(name)]
    if unexpected:
        raise PayloadDebError(
            "package owns paths outside the payload contract: " + ", ".join(unexpected)
        )
    required = {
        (PAYLOAD_PATH / "status.py").as_posix(),
        UNIT_PATH.as_posix(),
        (HELP_PATH / "index.html").as_posix(),
        (LOCAL_BIN_PATH / "stitchrip").as_posix(),
        (LOCAL_BIN_PATH / "vera-bishop").as_posix(),
    }
    missing = sorted(required - set(files))
    if missing:
        raise PayloadDebError("package misses required files: " + ", ".join(missing))
    launchers = {
        Path(name).name
        for name in files
        if name.startswith((APPLICATIONS_PATH / "stitchreaperos-").as_posix())
        and name.endswith(".desktop")
    }
    missing = [name for name in PRIMARY_LAUNCHERS if name not in launchers]
    if missing:
        raise PayloadDebError("package misses primary launchers: " + ", ".join(missing))


def remove_owned(root: Path, files: list[str]) -> None:
    """Remove a package's files from an extracted root, then its empty dirs."""
    for relative in sorted(files, key=lambda name: name.count("/"), reverse=True):
        path = root / relative
        if path.is_symlink() or path.is_file():
            path.unlink()
        elif path.is_dir():
            shutil.rmtree(path)

    directories: set[str] = set()
    for relative in files:
        parts = Path(relative).parts
        for index in range(1, len(parts)):
            candidate = "/".join(parts[:index])
            if is_owned(candidate):
                directories.add(candidate)
    for relative in sorted(directories, key=lambda name: name.count("/"), reverse=True):
        path = root / relative
        if path.is_dir():
            try:
                path.rmdir()
            except OSError:
                pass


def owned_leftovers(root: Path) -> list[str]:
    """Every remaining path that matches the payload's ownership contract."""
    return sorted(
        path.relative_to(root).as_posix()
        for path in root.rglob("*")
        if is_owned(path.relative_to(root).as_posix())
    )


def uninstall_check(deb: Path) -> dict[str, int]:
    """Install into a disposable root, remove the package file list, prove clean."""
    files = package_files(deb)
    unexpected = [name for name in files if not is_owned(name)]
    if unexpected:
        raise PayloadDebError(
            "package owns paths outside the payload contract: " + ", ".join(unexpected)
        )
    with tempfile.TemporaryDirectory(prefix="stitch-uninstall-") as work:
        root = Path(work) / "root"
        extract(deb, root)
        remove_owned(root, files)
        leftovers = owned_leftovers(root)
        if leftovers:
            raise PayloadDebError(
                "uninstall left files behind: " + ", ".join(leftovers)
            )

    payload_files = sum(
        1
        for name in files
        if name == PAYLOAD_PATH.as_posix()
        or name.startswith(PAYLOAD_PATH.as_posix() + "/")
    )
    units = sum(1 for name in files if name == UNIT_PATH.as_posix())
    launchers = sum(
        1
        for name in files
        if name.startswith((APPLICATIONS_PATH / "stitchreaperos-").as_posix())
        and name.endswith(".desktop")
    )
    wrappers = sum(
        1
        for name in files
        if name.startswith((LOCAL_BIN_PATH / "stitchreaperos").as_posix())
        or name
        in {
            (LOCAL_BIN_PATH / "stitchrip").as_posix(),
            (LOCAL_BIN_PATH / "vera-bishop").as_posix(),
        }
    )
    help_pages = sum(
        1
        for name in files
        if name.startswith(HELP_PATH.as_posix() + "/")
    )
    return {
        "files": len(files),
        "payload_files": payload_files,
        "units": units,
        "launchers": launchers,
        "wrappers": wrappers,
        "help_pages": help_pages,
    }


def extract(deb: Path, destination: Path) -> Path:
    """Extract a package without root and return its payload directory."""
    dpkg = shutil.which("dpkg-deb")
    if not dpkg:
        raise PayloadDebError("dpkg-deb not found; install dpkg")
    destination.mkdir(parents=True, exist_ok=True)
    result = subprocess.run(
        [dpkg, "-x", str(deb), str(destination)],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise PayloadDebError(result.stderr.strip() or "dpkg-deb -x failed")
    payload = destination / PAYLOAD_PATH
    if not payload.is_dir():
        raise PayloadDebError(f"package has no {PAYLOAD_PATH.as_posix()}")
    return payload


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build the StitchReaperOS payload .deb.")
    parser.add_argument("--edition", default="gnome", choices=("gnome", "plasma", "hyprland"))
    parser.add_argument("--stage-root", type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument(
        "--uninstall-check",
        action="store_true",
        help="extract the package, remove its file list, and require no leftovers",
    )
    parser.add_argument("--package", type=Path, help="package for --uninstall-check")
    args = parser.parse_args(argv)
    try:
        if args.uninstall_check:
            deb = args.package or DIST / f"stitchreaperos-linux_{version()}_all.deb"
            result = uninstall_check(deb)
            print(
                "payload uninstall: ok "
                f"({result['files']} files; payload={result['payload_files']}; "
                f"units={result['units']}; launchers={result['launchers']}; "
                f"wrappers={result['wrappers']}; help={result['help_pages']}; "
                "leftovers=0)"
            )
            return 0
        output = build(args.edition, stage_root=args.stage_root, output=args.output)
    except PayloadDebError as error:
        print(f"payload .deb failed: {error}", file=sys.stderr)
        return 1
    print(output)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
