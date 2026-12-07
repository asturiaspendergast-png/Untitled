#!/usr/bin/env python3
"""Check the shared keyboard surface for the GNOME edition.

OS-T-006 is no longer a claim about a screenshot: every user-facing launcher
must be visible in the application menu and carry one unambiguous accelerator.
The surface and the accelerator are required from the GNOME edition, so the
menu cannot quietly drift from the manifest.

The checker proves declarations, not key events in a live session. It needs no
root, display, package installation or network.

    make keyboard-surface
    python3 scripts/keyboard_surface.py --linux-root .
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shlex
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
APPLICATIONS = Path("usr") / "share" / "applications"
EDITIONS = ("gnome",)
MODIFIERS = {
    "SUPER": "Super",
    "META": "Super",
    "SHIFT": "Shift",
    "CTRL": "Ctrl",
    "CONTROL": "Ctrl",
    "ALT": "Alt",
    "MOD4": "Super",
}
DCONF_BINDING = re.compile(r"<([^>]+)>")
DCONF_QUOTED = re.compile(r"'([^']+)'")


class SurfaceError(RuntimeError):
    """The keyboard-surface manifest or one of its sources is invalid."""


def _load_json(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise SurfaceError(f"cannot read {path}: {error}") from error


def _sections(path: Path) -> dict[str, dict[str, str]]:
    sections: dict[str, dict[str, str]] = {}
    current: str | None = None
    try:
        lines = path.read_text(encoding="utf-8").splitlines()
    except OSError as error:
        raise SurfaceError(f"cannot read {path}: {error}") from error
    for raw in lines:
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("[") and line.endswith("]"):
            current = line[1:-1]
            sections.setdefault(current, {})
            continue
        if current is None or "=" not in line:
            continue
        key, value = line.split("=", 1)
        sections[current][key.strip()] = value.strip()
    return sections


def _desktop(path: Path) -> dict[str, str]:
    return _sections(path).get("Desktop Entry", {})


def _is_visible(fields: dict[str, str]) -> bool:
    return fields.get("NoDisplay", "").lower() != "true" and fields.get("Hidden", "").lower() != "true"


def _exec_command(value: str) -> str:
    try:
        tokens = shlex.split(value)
    except ValueError:
        return ""
    return " ".join(token for token in tokens if not token.startswith("%"))


def _edition_desktops(root: Path, edition: str) -> dict[str, Path]:
    merged: dict[str, Path] = {}
    for directory in (
        root / "overlay" / APPLICATIONS,
        root / "config" / "editions" / edition / "overlay" / APPLICATIONS,
    ):
        if not directory.is_dir():
            continue
        for path in sorted(directory.glob("*.desktop")):
            merged[path.name] = path
    return merged


def _packages(root: Path, edition: str) -> set[str]:
    packages: set[str] = set()
    for directory in (
        root / "config" / "common" / "package-lists",
        root / "config" / "editions" / edition / "package-lists",
    ):
        if not directory.is_dir():
            continue
        for path in sorted(directory.glob("*.list.chroot")):
            for line in path.read_text(encoding="utf-8").splitlines():
                line = line.split("#", 1)[0].strip()
                if line:
                    packages.add(line)
    return packages


def _canonical_parts(parts: list[str], key: str) -> str:
    modifiers = []
    for part in parts:
        normalized = MODIFIERS.get(part.upper())
        if normalized and normalized not in modifiers:
            modifiers.append(normalized)
    order = [modifier for modifier in ("Super", "Ctrl", "Alt", "Shift") if modifier in modifiers]
    key = key.strip()
    if len(key) == 1:
        key = key.upper()
    return "+".join([*order, key])


def _dconf_accelerator(value: str) -> str:
    value = value.strip().strip("'\"")
    modifiers = DCONF_BINDING.findall(value)
    key = DCONF_BINDING.sub("", value).strip()
    if not key:
        return ""
    return _canonical_parts(modifiers, key)


def _dconf_keyfile(path: Path) -> dict[str, dict[str, str]]:
    return _sections(path)


def _check_gnome(
    root: Path, config: dict, surfaces: list[dict], desktops: dict[str, Path]
) -> tuple[list[str], list[tuple[str, str, str]]]:
    errors: list[str] = []
    rows: list[tuple[str, str, str]] = []
    keyfile = root / config["keyfile"]
    profile = root / config["profile"]
    hook = root / config["hook"]
    if not keyfile.is_file():
        return [f"gnome: missing dconf keyfile {keyfile}"], rows
    if not profile.is_file():
        errors.append(f"gnome: missing dconf profile {profile}")
    else:
        profile_text = profile.read_text(encoding="utf-8")
        if "system-db:local" not in profile_text:
            errors.append(f"gnome: {profile} does not load system-db:local")
    if not hook.is_file():
        errors.append(f"gnome: missing dconf update hook {hook}")
    else:
        if not os.access(hook, os.X_OK):
            errors.append(f"gnome: {hook} is not executable")
        if "dconf update" not in hook.read_text(encoding="utf-8"):
            errors.append(f"gnome: {hook} does not run dconf update")
    sections = _dconf_keyfile(keyfile)
    media = sections.get("org/gnome/settings-daemon/plugins/media-keys", {})
    registered = set(DCONF_QUOTED.findall(media.get("custom-keybindings", "")))
    seen: dict[str, str] = {}
    for surface in surfaces:
        surface_id = surface["id"]
        group_path = (
            "/org/gnome/settings-daemon/plugins/media-keys/custom-keybindings/"
            f"stitchreaperos-{surface_id}"
        )
        group = sections.get(group_path.lstrip("/"), {})
        if not group:
            errors.append(f"gnome/{surface_id}: missing dconf group {group_path}")
            continue
        if group_path + "/" not in registered:
            errors.append(f"gnome/{surface_id}: dconf group is not registered in custom-keybindings")
        binding = _dconf_accelerator(group.get("binding", ""))
        command = group.get("command", "").strip("'\"")
        if binding != surface["accelerator"]:
            errors.append(
                f"gnome/{surface_id}: binding {binding or '(missing)'} does not match "
                f"{surface['accelerator']}"
            )
        desktop = desktops.get(surface["desktop"])
        expected = _exec_command(_desktop(desktop).get("Exec", "")) if desktop else ""
        if command != expected:
            errors.append(
                f"gnome/{surface_id}: dconf command {command or '(missing)'} does not match "
                f"{expected or '(missing)'}"
            )
        if binding in seen:
            errors.append(
                f"gnome/{surface_id}: accelerator {binding} also used by {seen[binding]}"
            )
        seen[binding] = surface_id
        rows.append(("gnome", surface_id, binding))
    return errors, rows


def check(linux_root: Path = LINUX) -> tuple[list[str], list[tuple[str, str, str]]]:
    data = _load_json(linux_root / "config" / "keyboard-surface.json")
    errors: list[str] = []
    rows: list[tuple[str, str, str]] = []
    if data.get("schema") != 1:
        errors.append("manifest: schema must be 1")
    surfaces = data.get("surfaces", [])
    editions = data.get("editions", {})
    if not surfaces:
        return [*errors, "manifest: no surfaces"], rows
    if set(editions) != set(EDITIONS):
        errors.append(
            "manifest: editions must be " + ", ".join(EDITIONS)
        )
    ids = [surface.get("id", "") for surface in surfaces]
    names = [surface.get("desktop", "") for surface in surfaces]
    accelerators = [surface.get("accelerator", "") for surface in surfaces]
    if len(ids) != len(set(ids)):
        errors.append("manifest: duplicate surface id")
    if len(names) != len(set(names)):
        errors.append("manifest: duplicate desktop filename")
    if len(accelerators) != len(set(accelerators)):
        errors.append("manifest: duplicate accelerator")
    help_surface = next((surface for surface in surfaces if surface.get("id") == "help"), None)
    if help_surface is None:
        errors.append("manifest: no help surface")
    elif help_surface.get("accelerator") != data.get("help_accelerator"):
        errors.append("manifest: help_accelerator does not match the help surface")
    for surface in surfaces:
        if not surface.get("id") or not surface.get("desktop") or not surface.get("accelerator"):
            errors.append("manifest: every surface needs id, desktop and accelerator")
        if not surface.get("desktop", "").endswith(".desktop"):
            errors.append(f"manifest: {surface.get('id')} desktop is not a .desktop file")
    for edition in EDITIONS:
        if edition not in editions:
            continue
        config = editions[edition]
        launcher = config.get("launcher", {})
        package = launcher.get("package")
        if not package:
            errors.append(f"{edition}: launcher package is not declared")
        elif package not in _packages(linux_root, edition):
            errors.append(f"{edition}: launcher package {package} is not in the package lists")
        if not launcher.get("shortcut"):
            errors.append(f"{edition}: launcher shortcut is not declared")
        desktops = _edition_desktops(linux_root, edition)
        if not desktops:
            errors.append(f"{edition}: no application entries")
            continue
        manifest_ids = set(ids)
        seen_ids: dict[str, str] = {}
        for surface in surfaces:
            path = desktops.get(surface["desktop"])
            if path is None:
                errors.append(
                    f"{edition}/{surface['id']}: missing {surface['desktop']}"
                )
                continue
            fields = _desktop(path)
            actual_id = fields.get("X-StitchReaper-Id", "")
            if actual_id != surface["id"]:
                errors.append(
                    f"{edition}/{surface['desktop']}: id {actual_id or '(missing)'} "
                    f"does not match {surface['id']}"
                )
        for name, path in sorted(desktops.items()):
            fields = _desktop(path)
            surface_id = fields.get("X-StitchReaper-Id", "")
            if surface_id in manifest_ids:
                if not _is_visible(fields):
                    errors.append(f"{edition}/{name}: keyboard surface is hidden from the menu")
                if not fields.get("Exec"):
                    errors.append(f"{edition}/{name}: keyboard surface has no Exec")
            if surface_id:
                if surface_id in seen_ids:
                    errors.append(
                        f"{edition}/{name}: duplicate id {surface_id} (also {seen_ids[surface_id]})"
                    )
                seen_ids[surface_id] = name
            if surface_id in manifest_ids or not _is_visible(fields):
                continue
            if not _is_visible(fields):
                continue
            if surface_id.startswith("help-"):
                if _exec_command(fields.get("Exec", "")) != "stitchreaperos-help":
                    errors.append(f"{edition}/{name}: generated help entry does not run the help command")
                continue
            errors.append(
                f"{edition}/{name}: visible launcher {surface_id or '(no id)'} is not in the keyboard surface"
            )
        kind = config.get("accelerators", {}).get("kind")
        if kind == "dconf":
            edition_errors, edition_rows = _check_gnome(
                linux_root, config["accelerators"], surfaces, desktops
            )
        else:
            edition_errors, edition_rows = [f"{edition}: unknown accelerator source {kind!r}"], []
        errors.extend(edition_errors)
        rows.extend(edition_rows)
        seen = {row[2] for row in edition_rows if row[2]}
        if len(seen) != len(edition_rows):
            errors.append(f"{edition}: accelerator count does not match the surface count")
    return errors, rows


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check the shared keyboard surface.")
    parser.add_argument(
        "--linux-root",
        type=Path,
        default=LINUX,
        help="Linux recipe tree (default: the directory above scripts/)",
    )
    args = parser.parse_args(argv)
    try:
        errors, rows = check(args.linux_root)
    except SurfaceError as error:
        print(f"keyboard surface: {error}", file=sys.stderr)
        return 2
    for edition in EDITIONS:
        edition_rows = [row for row in rows if row[0] == edition]
        print(f"  {edition:<9} {len(edition_rows)} surfaces")
    if errors:
        for error in errors:
            print(f"keyboard surface: {error}", file=sys.stderr)
        print(f"keyboard surface: {len(errors)} error(s)", file=sys.stderr)
        return 1
    help_accelerator = next(
        (row[2] for row in rows if row[1] == "help"), "missing"
    )
    print(
        "keyboard surface: ok "
        f"({len(EDITIONS)} editions, {len(rows)} accelerators, "
        f"help={help_accelerator})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
