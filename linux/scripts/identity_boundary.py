#!/usr/bin/env python3
"""Prove the live user boundary and the installed-autologin boundary (OS-L-016).

This is a source-config inspection, not an ISO or installed-system test. It
reads the live-build boot parameters, the shipped display-manager and Calamares
configuration, and the Hyprland live-only SDDM component. It proves the source
tree does not declare an installed-system autologin and that the live account is
``stitch``.

Failure modes:

* the live or failsafe boot entry is missing, duplicated, or names another user
  or hostname;
* an installed GDM, SDDM or LightDM configuration enables automatic or timed
  login;
* a production Calamares users module sets ``doAutologin: true``;
* the Hyprland live-only SDDM component is missing, not executable, selects a
  different session, does not resolve the live account by uid, or is copied
  outside ``lib/live/config``;
* the test-only smoke account is moved into the production Calamares path.

It needs no root, display, installer, ISO or network.

    make identity-boundary
    python3 scripts/identity_boundary.py --linux-root .
"""

from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path

LIVE_USER = "stitch"
LIVE_HOST = "stitchreaperos"
BOOT_FLAGS = ("--bootappend-live", "--bootappend-live-failsafe")
LIVE_COMPONENT = Path(
    "config/editions/hyprland/overlay/lib/live/config/0086-hyprland-sddm"
)
SMOKE_CONFIG = Path(
    "overlay/usr/share/stitchreaperos-smoke/calamares/modules/users.conf"
)
INSTALLED_DIRS = (
    Path("etc/gdm3"),
    Path("etc/gdm"),
    Path("etc/sddm"),
    Path("etc/sddm.conf.d"),
    Path("etc/lightdm"),
    Path("etc/calamares"),
)
INSTALLED_FILES = (
    Path("etc/sddm.conf"),
    Path("etc/lightdm/lightdm.conf"),
)

BOOT_RE = re.compile(
    r"--bootappend-live(-failsafe)?\s+(\"[^\"]*\"|'[^']*'|[^\s\\]+)"
)
AUTOLOGIN_RE = re.compile(
    r"^\s*(?P<key>automaticlogin(?:enable)?|timedlogin(?:enable)?|"
    r"autologin-user(?:-timeout)?|doautologin)\s*[:=]\s*(?P<value>.*?)\s*$",
    re.IGNORECASE,
)
SECTION_RE = re.compile(r"^\s*\[autologin\]\s*$", re.IGNORECASE)
FALSE_VALUES = {"", "0", "false", "no", "off"}


class IdentityBoundaryError(RuntimeError):
    """The source tree cannot prove the live and installed login boundary."""


def _overlay_roots(root: Path) -> list[Path]:
    roots = [root / "overlay"]
    editions = root / "config" / "editions"
    if editions.is_dir():
        roots.extend(sorted(path / "overlay" for path in editions.iterdir() if path.is_dir()))
    return [path for path in roots if path.is_dir()]


def _bootappends(path: Path) -> dict[str, list[str]]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        raise IdentityBoundaryError(f"cannot read {path}: {error}") from error

    # Collapse shell line continuations without changing quoted values.
    flat = re.sub(r"\\\s*\n", " ", text)
    found: dict[str, list[str]] = {flag: [] for flag in BOOT_FLAGS}
    for match in BOOT_RE.finditer(flat):
        flag = "--bootappend-live" + (match.group(1) or "")
        raw = match.group(2)
        if raw[:1] in {"\"", "'"} and raw[-1:] == raw[:1]:
            raw = raw[1:-1]
        found[flag].append(raw)
    return found


def _autologin_reason(text: str) -> str | None:
    for raw in text.splitlines():
        line = raw.strip()
        if not line or line.startswith(("#", ";")):
            continue
        if SECTION_RE.match(line):
            return "SDDM [Autologin] section"
        match = AUTOLOGIN_RE.match(line)
        if not match:
            continue
        key = match.group("key").lower()
        value = match.group("value").strip().strip("\"'")
        if key in {"automaticlogin", "timedlogin", "autologin-user"}:
            return f"{key}={value or '(empty)'}"
        if key == "autologin-user-timeout" and value not in FALSE_VALUES:
            return f"{key}={value}"
        if value.lower() not in FALSE_VALUES:
            return f"{key}={value or '(empty)'}"
    return None


def _installed_files(root: Path) -> list[Path]:
    files: list[Path] = []
    for base in _overlay_roots(root):
        for relative in INSTALLED_FILES:
            path = base / relative
            if path.is_file():
                files.append(path)
        for relative in INSTALLED_DIRS:
            directory = base / relative
            if not directory.is_dir():
                continue
            files.extend(path for path in sorted(directory.rglob("*")) if path.is_file())
    return files


def check(root: Path = Path(".")) -> tuple[list[str], dict[str, object]]:
    root = root.resolve()
    errors: list[str] = []
    report: dict[str, object] = {
        "live_user": LIVE_USER,
        "boot_entries": 0,
        "installed_configs": 0,
        "installed_autologins": 0,
        "live_component": False,
        "smoke_test_only": False,
    }

    auto_config = root / "config" / "auto" / "config"
    try:
        boot = _bootappends(auto_config)
    except IdentityBoundaryError as error:
        errors.append(str(error))
        boot = {flag: [] for flag in BOOT_FLAGS}

    for flag in BOOT_FLAGS:
        values = boot[flag]
        if len(values) != 1:
            errors.append(f"{auto_config.name}: {flag} must appear exactly once")
            continue
        tokens = values[0].split()
        if f"username={LIVE_USER}" not in tokens:
            errors.append(f"{auto_config.name}: {flag} must set username={LIVE_USER}")
        if f"hostname={LIVE_HOST}" not in tokens:
            errors.append(f"{auto_config.name}: {flag} must set hostname={LIVE_HOST}")
        if any("autologin" in token.lower() for token in tokens):
            errors.append(f"{auto_config.name}: {flag} must not bake in autologin")
        report["boot_entries"] = int(report["boot_entries"]) + 1

    installed = _installed_files(root)
    report["installed_configs"] = len(installed)
    for path in installed:
        try:
            reason = _autologin_reason(path.read_text(encoding="utf-8"))
        except OSError as error:
            errors.append(f"{path.relative_to(root)}: cannot read: {error}")
            continue
        if reason:
            errors.append(f"{path.relative_to(root)}: installed autologin declaration ({reason})")
            report["installed_autologins"] = int(report["installed_autologins"]) + 1

    component = root / LIVE_COMPONENT
    if not component.is_file():
        errors.append(f"{LIVE_COMPONENT}: live-only Hyprland SDDM component is missing")
    else:
        try:
            text = component.read_text(encoding="utf-8")
        except OSError as error:
            errors.append(f"{LIVE_COMPONENT}: cannot read: {error}")
        else:
            # live-config's LIVE_USERNAME stays at its built-in "user" default
            # after user-setup creates the real account, so the component must
            # resolve that account by uid and write it as User=.
            for token in (
                ". /lib/live/config.sh",
                "getent passwd",
                "User=${username}",
                "Session=hyprland.desktop",
            ):
                if token not in text:
                    errors.append(f"{LIVE_COMPONENT}: missing {token!r}")
            if not os.access(component, os.X_OK):
                errors.append(f"{LIVE_COMPONENT}: live-only component is not executable")
            report["live_component"] = True

        for base in _overlay_roots(root):
            for candidate in base.rglob(component.name):
                if candidate == component:
                    continue
                if "lib/live/config" not in candidate.parts:
                    relative = candidate.relative_to(root)
                    errors.append(
                        f"{relative}: live-only SDDM component copied outside lib/live/config"
                    )

    smoke = root / SMOKE_CONFIG
    if not smoke.is_file():
        errors.append(f"{SMOKE_CONFIG}: test-only smoke users module is missing")
    else:
        try:
            smoke_text = smoke.read_text(encoding="utf-8")
        except OSError as error:
            errors.append(f"{SMOKE_CONFIG}: cannot read: {error}")
        else:
            if "doAutologin: true" not in smoke_text:
                errors.append(f"{SMOKE_CONFIG}: smoke autologin is no longer explicit")
            if "stitchsmoke" not in smoke_text:
                errors.append(f"{SMOKE_CONFIG}: smoke account must stay stitchsmoke")
            report["smoke_test_only"] = True

    return errors, report


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check the live-user and installed-autologin boundary.")
    parser.add_argument(
        "--linux-root",
        type=Path,
        default=Path("."),
        help="Linux source root (default: current directory)",
    )
    args = parser.parse_args(argv)
    errors, report = check(args.linux_root)
    if errors:
        for error in errors:
            print(f"identity boundary: {error}", file=sys.stderr)
        print(f"identity boundary: {len(errors)} error(s)", file=sys.stderr)
        return 1
    print(
        "identity boundary: ok "
        f"(live user {report['live_user']}; {report['boot_entries']} live boot entries; "
        f"{report['installed_autologins']} installed autologins; "
        f"live-only Hyprland component={'yes' if report['live_component'] else 'no'}; "
        f"smoke autologin test-only={'yes' if report['smoke_test_only'] else 'no'})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
