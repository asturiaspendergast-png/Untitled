#!/usr/bin/env python3
"""Stage StitchReaperOS Linux editions without root.

A stage is a disposable live-build tree: common config + one edition + branding
+ the allow-listed StitchReaper payload. It is not an ISO and does not require
the live-build toolchain; ``build.py iso`` consumes a stage.
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

import docs_bundle
import help_pages

LINUX = Path(__file__).resolve().parent.parent
REPO = LINUX.parent
BUILD = LINUX / "build"
EDITIONS = ("gnome",)
EXCLUDES = (
    "__pycache__",
    "*.pyc",
    ".pytest_cache",
    "build",
    "dist",
    ".git",
    "node_modules",
    "tests",
)


class StageError(RuntimeError):
    """The stage is invalid and must not be treated as a buildable tree."""


def _load(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise StageError(f"cannot read {path}: {error}") from error


def migration_manifest() -> dict:
    return _load(LINUX / "migration" / "manifest.json")


def _assert_inside(root: Path, candidate: Path) -> None:
    resolved_root = root.resolve()
    resolved = candidate.resolve()
    if not resolved.is_relative_to(resolved_root):
        raise StageError(f"target escapes stage root: {candidate}")


def _ignored(source: Path) -> set[Path]:
    """Paths git ignores under ``source``.

    A stage is built from the source tree, not from whatever cache the working
    copy happens to carry. The Godot editor cache (``.godot/`` and
    ``godot_project/os/assets/``) exists only on a machine that opened the
    project, so copying it made the staged payload - and its budget - depend
    on who ran the stage. Ignored paths are therefore never staged, which
    makes a clean checkout and a used working tree produce the same tree.
    """
    try:
        listed = subprocess.run(
            ["git", "-C", str(REPO), "ls-files", "--others", "--ignored",
             "--exclude-standard", "--directory", "-z", "--",
             str(source.relative_to(REPO))],
            capture_output=True, check=True, text=True,
        )
    except (OSError, ValueError, subprocess.CalledProcessError):
        return set()
    return {(REPO / entry.rstrip("/")).resolve()
            for entry in listed.stdout.split("\0") if entry}


def _copy_tree(source: Path, target: Path) -> None:
    if not source.is_dir():
        raise StageError(f"missing source directory: {source}")
    target.parent.mkdir(parents=True, exist_ok=True)
    ignored = _ignored(source)
    patterns = shutil.ignore_patterns(*EXCLUDES)

    def ignore(directory: str, names: list[str]) -> set[str]:
        dropped = set(patterns(directory, names))
        for name in names:
            if (Path(directory) / name).resolve() in ignored:
                dropped.add(name)
        return dropped

    shutil.copytree(source, target, ignore=ignore)


def _copy_file(source: Path, target: Path) -> None:
    if not source.is_file():
        raise StageError(f"missing source file: {source}")
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(source, target)


def _copy_overlay(source: Path, root: Path) -> None:
    if not source.is_dir():
        raise StageError(f"missing overlay directory: {source}")
    shutil.copytree(source, root, dirs_exist_ok=True, symlinks=True)


def _copy_config(edition: str, target: Path) -> None:
    config = target / "config"
    (config / "package-lists").mkdir(parents=True)
    (config / "hooks" / "live").mkdir(parents=True)

    common = LINUX / "config" / "common"
    for path in sorted((common / "package-lists").glob("*.list.chroot")):
        _copy_file(path, config / "package-lists" / path.name)
    edition_lists = LINUX / "config" / "editions" / edition / "package-lists"
    for path in sorted(edition_lists.glob("*.list.chroot")):
        _copy_file(path, config / "package-lists" / path.name)
    for path in sorted((common / "hooks").glob("*.hook.chroot")):
        _copy_file(path, config / "hooks" / "live" / path.name)
    for path in sorted((common / "hooks").glob("*.binary")):
        _copy_file(path, config / "hooks" / "live" / path.name)
    (config / "edition").write_text(f"{edition}\n", encoding="utf-8")


def _copy_payload(includes: Path) -> None:
    payload = includes / "opt" / "stitchreaperos"
    payload.mkdir(parents=True, exist_ok=True)
    manifest = migration_manifest()
    for entry in manifest.get("entries", []):
        source = REPO / entry["source"]
        destination = payload / entry["target"]
        _assert_inside(payload, destination)
        _copy_tree(source, destination)

    _copy_file(LINUX / "VERSION", payload / "LINUX_VERSION")
    _copy_file(LINUX / "migration" / "manifest.json", payload / "MIGRATION.json")
    _copy_file(LINUX / "scripts" / "status.py", payload / "status.py")
    (payload / "status.py").chmod(0o755)
    _copy_file(LINUX / "scripts" / "doctor.py", payload / "doctor.py")
    (payload / "doctor.py").chmod(0o755)
    _copy_file(LINUX / "scripts" / "hardware_report.py", payload / "hardware_report.py")
    (payload / "hardware_report.py").chmod(0o755)

    for relative in (
        "usr/local/bin/stitchrip",
        "usr/local/bin/vera-bishop",
        "usr/local/bin/stitchreaperos",
        "usr/local/bin/stitchreaperos-open",
        "usr/local/bin/stitchreaperos-installer",
        "usr/local/bin/stitchreaperos-help",
        "usr/local/bin/stitchreaperos-welcome",
        "usr/local/bin/stitchreaperos-hardware-report",
    ):
        path = includes / relative
        if path.is_file():
            path.chmod(0o755)


def _copy_help(includes: Path) -> None:
    help_root = includes / "usr" / "share" / "stitchreaperos" / "help"
    help_pages.render(help_root)
    docs_bundle.render(help_root / "docs")
    help_pages.write_desktop_entries(includes / "usr" / "share" / "applications")


def _copy_branding(includes: Path) -> None:
    branding = LINUX / "branding"
    etc = includes / "etc"
    for name in ("os-release", "lsb-release", "issue", "hostname", "hosts"):
        _copy_file(branding / name, etc / name)

    backgrounds = includes / "usr/share/backgrounds/stitchreaperos"
    for name in ("logo.png", "wallpaper.png"):
        _copy_file(branding / name, backgrounds / name)

    plymouth = includes / "usr/share/plymouth/themes/stitchreaperos"
    for name in ("stitchreaperos.plymouth", "stitchreaperos.script"):
        _copy_file(branding / "plymouth" / name, plymouth / name)
    for name in ("logo.png", "wallpaper.png"):
        _copy_file(branding / name, plymouth / name)

    calamares = includes / "etc/calamares/branding/stitchreaperos"
    for path in sorted((branding / "calamares/branding/stitchreaperos").iterdir()):
        if path.is_file():
            _copy_file(path, calamares / path.name)
    for name in ("logo.png", "welcome.png"):
        _copy_file(branding / name, calamares / name)


def _verify_stage(target: Path) -> None:
    includes = target / "config" / "includes.chroot"
    required = (
        "etc/os-release",
        "etc/hostname",
        "etc/locale.gen",
        "etc/locale.conf",
        "etc/default/locale",
        "etc/timezone",
        "etc/default/keyboard",
        "etc/vconsole.conf",
        "etc/calamares/branding/stitchreaperos/branding.desc",
        "usr/share/backgrounds/stitchreaperos/wallpaper.png",
        "usr/share/plymouth/themes/stitchreaperos/stitchreaperos.script",
        "usr/share/applications/stitchreaperos-shell.desktop",
        "usr/share/applications/stitchreaperos-help.desktop",
        "usr/share/stitchreaperos/help/index.html",
        "usr/share/stitchreaperos/help/welcome.html",
        "usr/share/stitchreaperos/help/docs/index.html",
        "usr/local/bin/stitchreaperos-help",
        "usr/local/bin/stitchreaperos-welcome",
        "etc/xdg/autostart/stitchreaperos-welcome.desktop",
        "usr/share/calamares/helpers/calamares-bootloader-config",
        "usr/lib/systemd/user/stitchreaperos-host.service",
        "usr/lib/systemd/system/stitchreaperos-smoke.service",
        "usr/local/lib/stitchreaperos/smoke-install",
        "usr/local/lib/stitchreaperos/smoke-install-ui",
        "etc/xdg/autostart/stitchreaperos-smoke.desktop",
        "usr/share/stitchreaperos-smoke/calamares/modules/partition.conf",
        "usr/share/stitchreaperos-smoke/calamares/modules/users.conf",
        "opt/stitchreaperos/desktop/host.py",
        "opt/stitchreaperos/status.py",
        "opt/stitchreaperos/doctor.py",
        "opt/stitchreaperos/hardware_report.py",
        "usr/local/bin/stitchreaperos-hardware-report",
        "usr/local/bin/stitchreaperos",
        "opt/stitchreaperos/desktop/gem.html",
        "opt/stitchreaperos/qaz_academy/site/index.html",
        "opt/stitchreaperos/qaz_academy/data/academy.json",
        "opt/stitchreaperos/vera_bishop/VERSION",
        "opt/stitchreaperos/stitchreaperos/__init__.py",
    )
    missing = [path for path in required if not (includes / path).exists()]
    if missing:
        raise StageError(f"stage missing required files: {', '.join(missing)}")
    if not (includes / "etc/localtime").is_symlink():
        raise StageError("stage etc/localtime is not a symlink to the zone file")

    os_release = (includes / "etc/os-release").read_text(encoding="utf-8")
    if "ID=stitchreaperos" not in os_release:
        raise StageError("stage os-release is not StitchReaperOS")
    if "ID_LIKE=debian" not in os_release:
        raise StageError("stage os-release lost Debian compatibility")

    payload = includes / "opt" / "stitchreaperos"
    command = [sys.executable, str(payload / "desktop" / "host.py"), "--check"]
    env = os.environ.copy()
    env["PYTHONPATH"] = str(payload)
    try:
        result = subprocess.run(
            command,
            cwd=payload,
            env=env,
            check=True,
            capture_output=True,
            text=True,
        )
        state = json.loads(result.stdout)
    except (OSError, subprocess.CalledProcessError, ValueError) as error:
        detail = getattr(error, "stderr", "") or str(error)
        raise StageError(f"staged host check failed: {detail}") from error
    if not state.get("catalog", {}).get("available"):
        raise StageError("staged host cannot see the QAZ catalog")


def stage(edition: str, *, build_root: Path | None = None) -> Path:
    """Stage one edition under ``build_root`` (``linux/build`` by default).

    ``build_root`` is a test seam: callers that need a disposable stage can use
    a temporary directory without deleting a stage another host is serving.
    """
    if edition not in EDITIONS:
        raise StageError(f"unknown edition: {edition}")
    root = (build_root or BUILD).resolve()
    root.mkdir(parents=True, exist_ok=True)
    target = (root / edition).resolve()
    if not target.is_relative_to(root):
        raise StageError(f"stage target escapes build root: {target}")
    if target.exists():
        shutil.rmtree(target)
    target.mkdir(parents=True)

    _copy_file(LINUX / "config" / "auto" / "config", target / "auto" / "config")
    (target / "auto" / "config").chmod(0o755)
    _copy_config(edition, target)

    includes = target / "config" / "includes.chroot"
    includes.mkdir(parents=True)
    _copy_overlay(LINUX / "overlay", includes)
    _copy_overlay(LINUX / "config" / "editions" / edition / "overlay", includes)
    # live-build copies this tree before it installs any package, so an edition
    # can ship apt configuration (e.g. a backports pin) that its install needs.
    before = LINUX / "config" / "editions" / edition / "includes.chroot_before_packages"
    if before.is_dir():
        _copy_overlay(before, target / "config" / "includes.chroot_before_packages")
    _copy_help(includes)
    _copy_branding(includes)
    _copy_payload(includes)
    _verify_stage(target)
    return target


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Stage StitchReaperOS Linux editions.")
    parser.add_argument("--edition", choices=(*EDITIONS, "all"), default="all")
    args = parser.parse_args(argv)

    editions = EDITIONS if args.edition == "all" else (args.edition,)
    try:
        for edition in editions:
            target = stage(edition)
            print(f"staged {edition}: {target}")
    except StageError as error:
        print(f"stage failed: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
