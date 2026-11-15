#!/usr/bin/env python3
"""Build a bootable StitchReaperOS kiosk ISO from a Debian bookworm base.

``payload`` stages the installed root filesystem additions (reference desktop,
Drive art, catalogue, units, PAM service, GRUB menu) and verifies them by running
the installed host's own ``--check``; it needs no privileges. ``iso`` adds the
Debian base, a live-boot squashfs and a hybrid BIOS+UEFI GRUB image, and refuses
with the exact missing prerequisites instead of pretending to build. ``verify``
checks an existing image's label, boot catalogue and live files.
"""

from __future__ import annotations

import argparse
import contextlib
import hashlib
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(Path(__file__).resolve().parent))
from package import BuildError, payload_tree, version  # noqa: E402

ISO_SOURCE = ROOT / "iso"
OVERLAY = ISO_SOURCE / "overlay"
GRUB_CFG = ISO_SOURCE / "grub.cfg"
BUILD = ROOT / "build" / "iso"
PAYLOAD = BUILD / "payload"
ROOTFS = BUILD / "rootfs"
TREE = BUILD / "tree"
DIST = ROOT / "dist"

SUITE = "bookworm"
MIRROR = "http://deb.debian.org/debian"
ARCH = "amd64"
ISO_LABEL = "STITCHREAPEROS"
KIOSK_USER = "stitch"
KIOSK_GROUPS = ("video", "render", "input", "audio")

HOST_TOOLS = ("debootstrap", "mksquashfs", "xorriso", "grub-mkrescue", "mcopy")
GRUB_PLATFORMS = {
    "grub-pc-bin": Path("/usr/lib/grub/i386-pc"),
    "grub-efi-amd64-bin": Path("/usr/lib/grub/x86_64-efi"),
}
HOST_PACKAGES = (
    "debootstrap debian-archive-keyring squashfs-tools xorriso "
    "grub-pc-bin grub-efi-amd64-bin mtools"
)
KEYRING = Path("/usr/share/keyrings/debian-archive-keyring.gpg")

# cage is the kiosk compositor; Chromium shows the one window. live-boot mounts
# the squashfs read-only with a tmpfs overlay; live-config is deliberately absent
# so no default "user:live" account is created behind our back.
PACKAGES = (
    "systemd",
    "systemd-sysv",
    "dbus",
    "iproute2",
    "kbd",
    "libpam-systemd",
    "libegl-mesa0",
    "cage",
    "chromium",
    "python3",
    "linux-image-amd64",
    "initramfs-tools",
    "live-boot",
    "live-boot-initramfs-tools",
    "fonts-dejavu-core",
    "libgl1-mesa-dri",
    "firmware-linux-free",
    "firmware-misc-nonfree",
    "ca-certificates",
)

EXPECTED_PAYLOAD = (
    "opt/stitchreaperos/desktop/index.html",
    "opt/stitchreaperos/desktop/host.py",
    "opt/stitchreaperos/art/stitchreaperos/concept_board.png",
    "opt/stitchreaperos/qaz_academy/data/academy.json",
    "opt/stitchreaperos/vera_bishop/VERSION",
    "etc/systemd/system/stitchreaperos-host.service",
    "etc/systemd/system/stitchreaperos-kiosk.service",
    "etc/pam.d/cage",
    "etc/os-release",
    "boot/grub/grub.cfg",
)


def missing_tools() -> list[str]:
    missing = [name for name in HOST_TOOLS if not shutil.which(name)]
    missing += [name for name, path in GRUB_PLATFORMS.items() if not path.is_dir()]
    if not KEYRING.is_file():
        missing.append("debian-archive-keyring")
    return missing


def readiness() -> dict[str, object]:
    missing = missing_tools()
    if os.geteuid() != 0:
        missing.append("root")
    return {"missing": missing, "root": os.geteuid() == 0}


def _run(command: list[str]) -> None:
    print("+ " + " ".join(command), flush=True)
    try:
        subprocess.run(command, check=True)
    except FileNotFoundError as error:
        raise BuildError(f"{command[0]} not found") from error
    except subprocess.CalledProcessError as error:
        raise BuildError(f"command failed with {error.returncode}: {' '.join(command)}") from error


def build_payload(dest: Path | None = None) -> Path:
    """Stage everything the live root needs on top of the Debian base."""
    build_root = BUILD.resolve()
    target = (dest or PAYLOAD).resolve()
    if target == build_root or not target.is_relative_to(build_root):
        raise BuildError(f"refusing to write a payload outside {build_root}")
    if target.exists():
        shutil.rmtree(target)
    target.mkdir(parents=True)

    payload_tree(target / "opt" / "stitchreaperos")
    shutil.copytree(OVERLAY, target, dirs_exist_ok=True)
    grub = target / "boot" / "grub" / "grub.cfg"
    grub.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(GRUB_CFG, grub)

    _verify_payload(target)
    size = sum(path.stat().st_size for path in target.rglob("*") if path.is_file())
    print(
        f"payload {target.relative_to(ROOT)}: {size / 1024 / 1024:.1f} MiB · "
        f"{len(EXPECTED_PAYLOAD)} checked paths"
    )
    return target


def _verify_payload(target: Path) -> None:
    missing = [name for name in EXPECTED_PAYLOAD if not (target / name).is_file()]
    if missing:
        raise BuildError("payload is missing: " + ", ".join(missing))

    app = target / "opt" / "stitchreaperos"
    result = subprocess.run(
        [sys.executable, str(app / "desktop" / "host.py"), "--check"],
        cwd=app,
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise BuildError("installed host failed: " + (result.stderr.strip() or result.stdout.strip()))
    try:
        data = json.loads(result.stdout)
    except ValueError as error:
        raise BuildError(f"installed host printed no JSON: {error}") from error
    if data["app"]["desktop_version"] != version():
        raise BuildError(
            f"installed version {data['app']['desktop_version']} != desktop.json {version()}"
        )
    if not data["catalog"]["available"]:
        raise BuildError("installed catalogue is unavailable")

    catalog = data["catalog"]
    vera = data["vera"]
    print(
        f"  verify  {target.name}: state OK · catalog "
        f"{catalog['tracks']}/{catalog['modules']}/{catalog['lessons']} · "
        f"vera {vera['runtime_bones']}/{vera['detail_bones']} bones"
    )


@contextlib.contextmanager
def _mounted(rootfs: Path):
    mounts = (
        (rootfs / "proc", ("-t", "proc", "proc")),
        (rootfs / "sys", ("--bind", "/sys")),
        (rootfs / "dev", ("--bind", "/dev")),
    )
    mounted: list[Path] = []
    for target, args in mounts:
        target.mkdir(parents=True, exist_ok=True)
        _run(["mount", *args, str(target)])
        mounted.append(target)
    try:
        yield
    finally:
        for target in reversed(mounted):
            subprocess.run(["umount", "-l", str(target)], check=False, capture_output=True)


def _configure_image(rootfs: Path) -> None:
    _run(
        [
            "chroot", str(rootfs), "useradd", "--create-home", "--user-group",
            "--shell", "/bin/bash", KIOSK_USER,
        ]
    )
    groups = {
        line.split(":", 1)[0]
        for line in (rootfs / "etc" / "group").read_text(encoding="utf-8").splitlines()
        if ":" in line
    }
    for group in KIOSK_GROUPS:
        if group in groups:
            _run(["chroot", str(rootfs), "usermod", "-aG", group, KIOSK_USER])
    # Locked by design: pam_permit gives the kiosk its session, not a password.
    _run(["chroot", str(rootfs), "passwd", "-l", KIOSK_USER])

    wants = rootfs / "etc" / "systemd" / "system" / "graphical.target.wants"
    wants.mkdir(parents=True, exist_ok=True)
    for unit in ("stitchreaperos-host.service", "stitchreaperos-kiosk.service"):
        link = wants / unit
        if link.is_symlink() or link.exists():
            link.unlink()
        link.symlink_to(f"/etc/systemd/system/{unit}")

    default = rootfs / "etc" / "systemd" / "system" / "default.target"
    if default.is_symlink() or default.exists():
        default.unlink()
    default.symlink_to("/lib/systemd/system/graphical.target")


def _prepare_rootfs(payload: Path) -> None:
    if ROOTFS.exists():
        shutil.rmtree(ROOTFS)
    ROOTFS.parent.mkdir(parents=True, exist_ok=True)
    command = [
        "debootstrap",
        f"--arch={ARCH}",
        "--variant=minbase",
        "--components=main,non-free-firmware",
        f"--include={','.join(PACKAGES)}",
    ]
    if KEYRING.is_file():
        command.append(f"--keyring={KEYRING}")
    command += [SUITE, str(ROOTFS), MIRROR]
    _run(command)
    shutil.copytree(payload, ROOTFS, dirs_exist_ok=True)
    _configure_image(ROOTFS)
    with _mounted(ROOTFS):
        _run(["chroot", str(ROOTFS), "update-initramfs", "-u", "-k", "all"])
        _run(["chroot", str(ROOTFS), "apt-get", "clean"])
    shutil.rmtree(ROOTFS / "var" / "lib" / "apt" / "lists", ignore_errors=True)


def _assemble_iso() -> Path:
    if TREE.exists():
        shutil.rmtree(TREE)
    (TREE / "live").mkdir(parents=True)
    (TREE / "boot" / "grub").mkdir(parents=True)
    shutil.copy2(GRUB_CFG, TREE / "boot" / "grub" / "grub.cfg")

    kernels = sorted((ROOTFS / "boot").glob("vmlinuz-*"))
    inits = sorted((ROOTFS / "boot").glob("initrd.img-*"))
    if not kernels or not inits:
        raise BuildError("no kernel or initrd in the root filesystem")
    shutil.copy2(kernels[-1], TREE / "live" / "vmlinuz")
    shutil.copy2(inits[-1], TREE / "live" / "initrd.img")

    _run(
        [
            "mksquashfs", str(ROOTFS), str(TREE / "live" / "filesystem.squashfs"),
            "-comp", "zstd", "-noappend",
        ]
    )

    DIST.mkdir(exist_ok=True)
    out = DIST / f"stitchreaperos-live-{version()}-{ARCH}.iso"
    _run(["grub-mkrescue", "-o", str(out), str(TREE), "--", "-volid", ISO_LABEL])
    return out


def verify_iso(path: Path) -> None:
    if not path.is_file():
        raise BuildError(f"no image at {path}")
    shown = path.relative_to(ROOT) if path.is_relative_to(ROOT) else path
    print(f"verify {shown}: {path.stat().st_size / 1024 / 1024:.0f} MiB")

    file_out = subprocess.run(["file", "-b", str(path)], capture_output=True, text=True)
    if "ISO 9660" not in file_out.stdout:
        raise BuildError("not an ISO 9660 image: " + file_out.stdout.strip())

    torito = subprocess.run(
        ["xorriso", "-indev", str(path), "-report_el_torito", "plain"],
        capture_output=True,
        text=True,
    )
    if torito.returncode != 0:
        raise BuildError(torito.stderr.strip() or "xorriso could not read the image")
    for platform in ("BIOS", "UEFI"):
        if platform not in torito.stdout:
            raise BuildError(f"boot catalogue has no {platform} entry")

    listing = subprocess.run(
        ["xorriso", "-indev", str(path), "-find", "/live", "-type", "f", "-exec", "lsdl"],
        capture_output=True,
        text=True,
    )
    for name in ("vmlinuz", "initrd.img", "filesystem.squashfs"):
        if name not in listing.stdout:
            raise BuildError(f"/live/{name} missing from the image")

    pvd = subprocess.run(
        ["xorriso", "-indev", str(path), "-pvd_info"], capture_output=True, text=True
    )
    if ISO_LABEL not in pvd.stdout:
        raise BuildError(f"volume id {ISO_LABEL} not found in the primary volume descriptor")

    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    sums = path.with_name(path.name + ".sha256")
    sums.write_text(f"{digest.hexdigest()}  {path.name}\n", encoding="utf-8")
    print(f"  sha256 {digest.hexdigest()}")
    print(
        f"  roots  BIOS + UEFI · /live/vmlinuz, /live/initrd.img, "
        f"/live/filesystem.squashfs · label {ISO_LABEL}"
    )


def cmd_check(_args: argparse.Namespace) -> int:
    print("StitchReaperOS kiosk ISO — build readiness")
    print(f"  base      Debian 12 ({SUITE}) {ARCH}, live-boot squashfs, label {ISO_LABEL}")
    print("  session   cage (Wayland kiosk) + Chromium --app on 127.0.0.1:8788")
    print("  image     hybrid BIOS+UEFI via grub-mkrescue")
    for name in HOST_TOOLS:
        print(f"  [{'ok' if shutil.which(name) else 'missing'}] {name}")
    for name, path in GRUB_PLATFORMS.items():
        print(f"  [{'ok' if path.is_dir() else 'missing'}] {name} ({path})")
    print(f"  [{'ok' if KEYRING.is_file() else 'missing'}] debian-archive-keyring ({KEYRING})")
    print(f"  [{'ok' if os.geteuid() == 0 else 'missing'}] root")

    missing = readiness()["missing"]
    if missing:
        print()
        print("BLOCKED — missing: " + ", ".join(missing), file=sys.stderr)
        print(f"on Debian/Ubuntu: sudo apt-get install -y {HOST_PACKAGES}", file=sys.stderr)
        print("payload staging needs no root: python3 scripts/build_iso.py payload", file=sys.stderr)
        return 2
    print()
    print("READY — run: python3 scripts/build_iso.py iso")
    return 0


def cmd_payload(_args: argparse.Namespace) -> int:
    build_payload()
    return 0


def cmd_iso(_args: argparse.Namespace) -> int:
    missing = readiness()["missing"]
    if missing:
        print("BLOCKED iso — missing: " + ", ".join(missing), file=sys.stderr)
        print(f"on Debian/Ubuntu: sudo apt-get install -y {HOST_PACKAGES}", file=sys.stderr)
        return 2

    payload = build_payload()
    print("building the Debian base; this downloads several hundred MiB and takes a while", flush=True)
    _prepare_rootfs(payload)
    out = _assemble_iso()
    verify_iso(out)
    print(f"built {out.relative_to(ROOT)} ({out.stat().st_size / 1024 / 1024:.0f} MiB)")
    return 0


def cmd_verify(args: argparse.Namespace) -> int:
    missing = [name for name in ("file", "xorriso") if not shutil.which(name)]
    if missing:
        print("BLOCKED verify — missing: " + ", ".join(missing), file=sys.stderr)
        return 2
    if args.image:
        path = Path(args.image)
    else:
        candidates = sorted(DIST.glob("stitchreaperos-live-*.iso"))
        if not candidates:
            print(
                f"no image in {DIST.relative_to(ROOT)}; build one with: "
                "python3 scripts/build_iso.py iso",
                file=sys.stderr,
            )
            return 2
        path = candidates[-1]
    verify_iso(path)
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("check", help="report ISO prerequisites (exit 2 when blocked)")
    sub.add_parser("payload", help="stage and verify the image payload, no root needed")
    sub.add_parser("iso", help="build the hybrid ISO (root + build tools)")
    verify = sub.add_parser("verify", help="inspect a built image")
    verify.add_argument("image", nargs="?", help="defaults to the newest dist/stitchreaperos-live-*.iso")
    commands = {
        "check": cmd_check,
        "payload": cmd_payload,
        "iso": cmd_iso,
        "verify": cmd_verify,
    }
    args = parser.parse_args(argv)
    try:
        return commands[args.command](args)
    except BuildError as error:
        print(f"FAILED: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
