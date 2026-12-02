#!/usr/bin/env python3
"""Check that branded launchers are additive and never hide upstream apps.

OS-T-010 keeps the upstream application names visible in advanced menus. The
image adds its own ``stitchreaperos-*`` launchers; it does not shadow, remove or
hide the package-owned Nautilus/Dolphin/Thunar, editor, settings or Chromium
entries. The single documented exception is the Debian Calamares shortcut,
which is replaced by the branded installer entry and is not an application
surface.

    make menu-policy
    python3 scripts/menu_policy.py --linux-root <linux tree>

Exit 0 only when the policy holds. No root, display or network is required.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from launcher_contract import parse_entry

LINUX = Path(__file__).resolve().parent.parent
EDITIONS = ("gnome", "plasma", "hyprland")
APPLICATIONS = Path("usr") / "share" / "applications"
NATIVE_SURFACES = ("files", "notes", "settings", "browser")

EXPECTED_EXEC = {
    "gnome": {
        "files": "nautilus",
        "notes": "gnome-text-editor",
        "settings": "gnome-control-center",
        "browser": "chromium",
    },
    "plasma": {
        "files": "dolphin",
        "notes": "kate",
        "settings": "systemsettings",
        "browser": "chromium",
    },
    "hyprland": {
        "files": "thunar",
        "notes": "mousepad",
        "settings": "gnome-control-center",
        "browser": "chromium",
    },
}

# Package-owned desktop ids for the applications we brand. Shipping a file with
# one of these names would replace the upstream entry instead of adding to it.
UPSTREAM_APP_IDS = frozenset(
    {
        "nautilus.desktop",
        "org.gnome.Nautilus.desktop",
        "gnome-text-editor.desktop",
        "org.gnome.TextEditor.desktop",
        "gnome-control-center.desktop",
        "org.gnome.Settings.desktop",
        "chromium.desktop",
        "chromium-browser.desktop",
        "dolphin.desktop",
        "org.kde.dolphin.desktop",
        "kate.desktop",
        "org.kde.kate.desktop",
        "systemsettings.desktop",
        "org.kde.systemsettings.desktop",
        "thunar.desktop",
        "mousepad.desktop",
    }
)

# The Debian installer shortcut is not an application surface. The overlay
# replaces it with a hidden alias that points at the branded installer.
ALLOWED_FOREIGN = {"calamares-install-debian.desktop": "stitchreaperos-installer"}
HIDING_KEYS = ("Hidden", "NoDisplay", "OnlyShowIn", "NotShowIn")


def applications(linux_root: Path, edition: str) -> dict[str, Path]:
    """Return the effective desktop files for one edition, keyed by filename."""
    merged: dict[str, Path] = {}
    for directory in (
        linux_root / "overlay" / APPLICATIONS,
        linux_root / "config" / "editions" / edition / "overlay" / APPLICATIONS,
    ):
        for path in sorted(directory.glob("*.desktop")):
            merged[path.name] = path
    return merged


def check(linux_root: Path) -> tuple[list[str], list[tuple[str, str, str]]]:
    errors: list[str] = []
    rows: list[tuple[str, str, str]] = []
    for edition in EDITIONS:
        surfaces: set[str] = set()
        for name, path in sorted(applications(linux_root, edition).items()):
            fields = parse_entry(path)
            if name in UPSTREAM_APP_IDS:
                errors.append(
                    f"{edition}/{name}: shadows an upstream application entry "
                    "(ship an additive stitchreaperos-* launcher instead)"
                )
                continue
            if name in ALLOWED_FOREIGN:
                expected = ALLOWED_FOREIGN[name]
                binary = Path(fields.get("Exec", "").split()[0]).name if fields.get("Exec") else ""
                if binary != expected:
                    errors.append(
                        f"{edition}/{name}: installer alias must exec {expected}, not "
                        f"{binary or '(missing)'}"
                    )
                continue
            if not name.startswith("stitchreaperos-"):
                errors.append(
                    f"{edition}/{name}: unbranded desktop entry can shadow an "
                    "upstream application"
                )
                continue
            surface = fields.get("X-StitchReaper-Id", "")
            for key in HIDING_KEYS:
                if key in fields:
                    errors.append(
                        f"{edition}/{name}: {key}={fields[key]} removes an entry from "
                        "advanced menus"
                    )
            if surface in NATIVE_SURFACES:
                expected = EXPECTED_EXEC[edition][surface]
                binary = (
                    Path(fields.get("Exec", "").split()[0]).name if fields.get("Exec") else ""
                )
                if binary != expected:
                    errors.append(
                        f"{edition}/{name}: {surface} exec {binary or '(missing)'} "
                        f"does not match {expected}"
                    )
                surfaces.add(surface)
                rows.append((edition, surface, binary))
        missing = [surface for surface in NATIVE_SURFACES if surface not in surfaces]
        if missing:
            errors.append(
                f"{edition}: missing native launcher(s): {', '.join(missing)}"
            )
    return errors, sorted(rows)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check additive upstream menu policy.")
    parser.add_argument(
        "--linux-root",
        type=Path,
        default=LINUX,
        help="Linux recipe tree (default: the directory above scripts/)",
    )
    args = parser.parse_args(argv)

    errors, rows = check(args.linux_root)
    for edition in EDITIONS:
        binaries = {
            surface: binary for row_edition, surface, binary in rows if row_edition == edition
        }
        print(f"  {edition:<9} " + " ".join(f"{k}={v}" for k, v in binaries.items()))
    if errors:
        for error in errors:
            print(f"menu policy: {error}", file=sys.stderr)
        print(f"menu policy: {len(errors)} error(s)", file=sys.stderr)
        return 1
    branded = sum(
        1
        for edition in EDITIONS
        for name in applications(args.linux_root, edition)
        if name.startswith("stitchreaperos-")
    )
    print(
        "menu policy: ok "
        f"({len(EDITIONS)} editions, {branded} branded launchers, "
        f"{len(rows)} native surfaces, 0 upstream app shims)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
