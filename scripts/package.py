#!/usr/bin/env python3
"""Build installable StitchReaperOS artifacts from this checkout.

``check`` reports what this machine can actually build. ``tarball``, ``zip`` and
``deb`` produce artifacts and verify them by extracting the result and running
the packaged host's own ``--check``. ``apk`` and ``iso`` refuse with the exact
missing prerequisites instead of pretending to succeed.
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
import tarfile
import tempfile
import textwrap
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DIST = ROOT / "dist"
APP = "stitchreaperos-desktop"
CONFIG = ROOT / "desktop" / "desktop.json"


class BuildError(RuntimeError):
    pass


def version() -> str:
    try:
        return json.loads(CONFIG.read_text(encoding="utf-8")).get("version", "0.0.0")
    except (OSError, ValueError):
        return "0.0.0"


def _ignore(_directory: str, names: list[str]) -> set[str]:
    return {name for name in names if name == "__pycache__" or name.endswith(".pyc")}


def payload_tree(dest: Path) -> None:
    """Copy everything the packaged shell needs to read, and nothing else."""
    dest.mkdir(parents=True, exist_ok=True)
    for name in ("README.md", "LICENSE", "pyproject.toml"):
        source = ROOT / name
        if source.is_file():
            shutil.copy2(source, dest / name)

    shutil.copytree(ROOT / "desktop", dest / "desktop", ignore=_ignore)
    shutil.copytree(ROOT / "stitchreaperos", dest / "stitchreaperos", ignore=_ignore)

    (dest / "qaz_academy" / "data").mkdir(parents=True, exist_ok=True)
    shutil.copy2(ROOT / "qaz_academy" / "data" / "academy.json", dest / "qaz_academy" / "data" / "academy.json")
    shutil.copy2(ROOT / "qaz_academy" / "VERSION", dest / "qaz_academy" / "VERSION")

    (dest / "vera_bishop").mkdir(exist_ok=True)
    shutil.copy2(ROOT / "vera_bishop" / "VERSION", dest / "vera_bishop" / "VERSION")

    shutil.copytree(ROOT / "art" / "stitchreaperos", dest / "art" / "stitchreaperos", ignore=_ignore)

    launcher = dest / APP
    launcher.write_text(
        '#!/bin/sh\nexec python3 "$(dirname "$0")/desktop/host.py" "$@"\n', encoding="utf-8"
    )
    launcher.chmod(0o755)


def _verify_tree(tree: Path) -> dict:
    """Run the packaged host's own check from inside the extracted tree."""
    result = subprocess.run(
        [sys.executable, str(tree / "desktop" / "host.py"), "--check"],
        cwd=tree,
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise BuildError(f"packaged host failed: {result.stderr.strip() or result.stdout.strip()}")
    try:
        data = json.loads(result.stdout)
    except ValueError as error:
        raise BuildError(f"packaged host printed no JSON: {error}") from error
    if data["app"]["desktop_version"] != version():
        raise BuildError(f"version mismatch: {data['app']['desktop_version']} != {version()}")
    if not data["catalog"]["available"]:
        raise BuildError("packaged catalog is unavailable")
    print(
        "  verify  "
        f"{tree.name}: state OK · catalog "
        f"{data['catalog']['tracks']}/{data['catalog']['modules']}/{data['catalog']['lessons']} · "
        f"python {data['host']['python']}"
    )
    return data


def build_tarball() -> Path:
    DIST.mkdir(exist_ok=True)
    name = f"{APP}-{version()}"
    out = DIST / f"{name}-linux.tar.gz"
    with tempfile.TemporaryDirectory(prefix="stitch-pack-") as tmp:
        tree = Path(tmp) / name
        payload_tree(tree)
        with tarfile.open(out, "w:gz") as archive:
            archive.add(tree, arcname=name)
    with tempfile.TemporaryDirectory(prefix="stitch-verify-") as verify:
        with tarfile.open(out) as archive:
            archive.extractall(verify)
        _verify_tree(Path(verify) / name)
    return out


def build_zip() -> Path:
    DIST.mkdir(exist_ok=True)
    name = f"{APP}-{version()}"
    out = DIST / f"{name}-portable.zip"
    with tempfile.TemporaryDirectory(prefix="stitch-pack-") as tmp:
        tree = Path(tmp) / name
        payload_tree(tree)
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as archive:
            for path in sorted(tree.rglob("*")):
                if path.is_file():
                    archive.write(path, Path(name) / path.relative_to(tree))
    with tempfile.TemporaryDirectory(prefix="stitch-verify-") as verify:
        with zipfile.ZipFile(out) as archive:
            archive.extractall(verify)
        _verify_tree(Path(verify) / name)
    return out


def build_deb() -> Path:
    dpkg = shutil.which("dpkg-deb")
    if not dpkg:
        raise BuildError("dpkg-deb not found — install dpkg (Debian/Ubuntu)")

    with tempfile.TemporaryDirectory(prefix="stitch-deb-") as tmp:
        root = Path(tmp) / "root"
        payload_tree(root / "opt" / "stitchreaperos")

        control = root / "DEBIAN" / "control"
        control.parent.mkdir(parents=True)
        installed = sum(p.stat().st_size for p in (root / "opt").rglob("*") if p.is_file()) // 1024
        control.write_text(
            textwrap.dedent(
                f"""\
                Package: {APP}
                Version: {version()}+reference
                Section: x11
                Priority: optional
                Architecture: all
                Depends: python3 (>= 3.11)
                Installed-Size: {max(1, installed)}
                Maintainer: StitchReaperOS <noreply@stitchreaperos.invalid>
                Description: StitchReaperOS reference desktop
                 A dependency-free shell for reviewing the StitchReaperOS boot plate,
                 window chrome and panels. It reads the QAZ catalogue and the Vera rig
                 contract from files shipped in /opt/stitchreaperos and never executes
                 host commands.
                """
            ),
            encoding="utf-8",
        )

        launcher = root / "usr" / "bin" / APP
        launcher.parent.mkdir(parents=True)
        launcher.write_text(
            f'#!/bin/sh\nexec python3 /opt/stitchreaperos/desktop/host.py "$@"\n', encoding="utf-8"
        )
        launcher.chmod(0o755)

        entry = root / "usr" / "share" / "applications" / f"{APP}.desktop"
        entry.parent.mkdir(parents=True)
        entry.write_text(
            textwrap.dedent(
                f"""\
                [Desktop Entry]
                Type=Application
                Name=StitchReaperOS
                Comment=Reference desktop shell
                Exec={APP}
                Terminal=false
                Categories=System;Utility;
                """
            ),
            encoding="utf-8",
        )

        out = DIST / f"{APP}_{version()}_all.deb"
        command = [dpkg, "--root-owner-group", "-Zxz", "--build", str(root), str(out)]
        result = subprocess.run(command, capture_output=True, text=True)
        if result.returncode != 0 and "--root-owner-group" in command:
            command.remove("--root-owner-group")
            result = subprocess.run(command, capture_output=True, text=True)
        if result.returncode != 0:
            raise BuildError(result.stderr.strip() or result.stdout.strip() or "dpkg-deb failed")

        subprocess.run([dpkg, "-I", str(out)], check=True, capture_output=True)
        with tempfile.TemporaryDirectory(prefix="stitch-verify-") as verify:
            subprocess.run([dpkg, "-x", str(out), verify], check=True, capture_output=True)
            _verify_tree(Path(verify) / "opt" / "stitchreaperos")

    return out


def apk_missing() -> list[str]:
    missing = []
    java_home = os.environ.get("JAVA_HOME")
    if not java_home or not (Path(java_home) / "bin" / "keytool").is_file():
        missing.append("JAVA_HOME with bin/keytool (JDK 17)")
    sdk = Path(
        os.environ.get("ANDROID_SDK_ROOT")
        or os.environ.get("ANDROID_HOME")
        or Path.home() / "android-sdk"
    )
    if not (sdk / "platforms" / "android-34" / "android.jar").is_file():
        missing.append(f"Android SDK platform 34 ({sdk})")
    if not (sdk / "build-tools" / "34.0.0" / "aapt2").is_file():
        missing.append("Android build-tools 34.0.0")
    kotlinc = Path(os.environ.get("KOTLINC") or Path.home() / "tools" / "kotlinc" / "bin" / "kotlinc")
    if not kotlinc.is_file():
        missing.append("kotlinc (set KOTLINC=...)")
    return missing


def iso_missing() -> list[str]:
    missing = [
        name
        for name in ("debootstrap", "mksquashfs", "xorriso", "grub-mkrescue", "mcopy")
        if not shutil.which(name)
    ]
    for name, path in (
        ("grub-pc-bin", "/usr/lib/grub/i386-pc"),
        ("grub-efi-amd64-bin", "/usr/lib/grub/x86_64-efi"),
    ):
        if not Path(path).is_dir():
            missing.append(name)
    if not Path("/usr/share/keyrings/debian-archive-keyring.gpg").is_file():
        missing.append("debian-archive-keyring")
    if os.geteuid() != 0:
        missing.append("root")
    return missing


def cmd_check(_args: argparse.Namespace) -> int:
    rows = [
        ("linux tarball", shutil.which("tar") is not None, "tar (available)"),
        ("portable zip", True, "python3 + zipfile"),
        ("debian package", shutil.which("dpkg-deb") is not None, "dpkg-deb"),
        ("android apk", not apk_missing(), ", ".join(apk_missing()) or "JDK 17 + SDK 34 + kotlinc"),
        ("kiosk iso", not iso_missing(), ", ".join(iso_missing()) or "debootstrap + squashfs + xorriso"),
    ]
    print(f"{APP} {version()} — build readiness")
    print(f"{'target':<18} {'status':<9} requires")
    for name, ready, requires in rows:
        print(f"{name:<18} {'READY' if ready else 'BLOCKED':<9} {requires}")
    print()
    print("apk builds android_host's vera-host (a headless storage host), not this desktop.")
    print("iso recipe: scripts/build_iso.py (see docs/STITCHREAPEROS_ISO.md); `make iso-check`.")
    return 0


def cmd_apk(_args: argparse.Namespace) -> int:
    missing = apk_missing()
    if missing:
        print("BLOCKED apk — missing:", ", ".join(missing), file=sys.stderr)
        print("This target builds android_host/vera-host.apk, not the desktop.", file=sys.stderr)
        return 2
    subprocess.run(["bash", str(ROOT / "android_host" / "build.sh")], check=True)
    return 0


def cmd_iso(_args: argparse.Namespace) -> int:
    missing = iso_missing()
    if missing:
        print("BLOCKED iso — missing:", ", ".join(missing), file=sys.stderr)
        print(
            "\nThe recipe is scripts/build_iso.py: a Debian 12 live squashfs that boots\n"
            "the reference desktop under cage + Chromium on tty1. It needs root plus\n"
            "debootstrap, squashfs-tools, xorriso, grub-pc-bin, grub-efi-amd64-bin\n"
            "and mtools. Nothing is faked; see docs/STITCHREAPEROS_ISO.md.\n",
            file=sys.stderr,
        )
        return 2
    return subprocess.run(
        [sys.executable, str(ROOT / "scripts" / "build_iso.py"), "iso"], check=False
    ).returncode


def cmd_all(args: argparse.Namespace) -> int:
    for builder in (build_tarball, build_zip, build_deb):
        try:
            out = builder()
        except BuildError as error:
            print(f"FAILED {builder.__name__}: {error}", file=sys.stderr)
            return 1
        print(f"built {out.relative_to(ROOT)} ({out.stat().st_size // 1024} KiB)")
    print()
    for name, missing in (("apk", apk_missing()), ("iso", iso_missing())):
        print(f"{name}: {'READY' if not missing else 'BLOCKED — ' + ', '.join(missing)}")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    for name, function, help_text in (
        ("check", cmd_check, "report what this machine can build"),
        ("tarball", lambda _a: print(build_tarball()), "build and verify the Linux tarball"),
        ("zip", lambda _a: print(build_zip()), "build and verify the portable zip"),
        ("deb", lambda _a: print(build_deb()), "build and verify the Debian package"),
        ("apk", cmd_apk, "build android_host/vera-host.apk"),
        ("iso", cmd_iso, "report the ISO prerequisites and plan"),
        ("all", cmd_all, "tarball, zip and deb"),
    ):
        command = sub.add_parser(name, help=help_text)
        command.set_defaults(func=function)

    args = parser.parse_args(argv)
    try:
        return args.func(args)
    except BuildError as error:
        print(f"FAILED: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
