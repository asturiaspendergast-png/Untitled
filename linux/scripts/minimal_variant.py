#!/usr/bin/env python3
"""Validate the low-RAM minimal-variant proposal (OS-T-027).

This is a proposal checker, not an image builder. It proves the proposed
package selection uses only known, removable packages, keeps every protected
capability, adds nothing, and states that its RAM target is unmeasured.

    make minimal-variant
    python3 scripts/minimal_variant.py --check
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

import package_removal

LINUX = Path(__file__).resolve().parent.parent
CONFIG = LINUX / "config"
PROPOSAL = CONFIG / "minimal-variant.json"
EDITIONS = ("gnome", "plasma", "hyprland")
FIRMWARE = ("bios", "uefi")


class VariantError(RuntimeError):
    """The proposal is malformed or contradicts the package policy."""


def _load(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise VariantError(f"cannot read {path}: {error}") from error


def load(path: Path = PROPOSAL) -> dict:
    data = _load(path)
    if data.get("schema") != 1:
        raise VariantError(f"{path}: schema must be 1")
    return data


def check(path: Path = PROPOSAL) -> list[str]:
    """Return every contradiction between the proposal and the package policy."""
    try:
        data = load(path)
    except VariantError as error:
        return [str(error)]

    errors: list[str] = []
    if not isinstance(data.get("name"), str) or not data["name"].strip():
        errors.append("name must be a non-empty string")
    edition = data.get("edition")
    if edition not in EDITIONS:
        errors.append(f"edition must be one of {', '.join(EDITIONS)}")

    target = data.get("target")
    if not isinstance(target, dict):
        errors.append("target must be an object")
        target = {}
    ram = target.get("ram_mb")
    if not isinstance(ram, int) or not 1024 <= ram <= 8192:
        errors.append("target.ram_mb must be an integer from 1024 to 8192")
    disk = target.get("disk_gb")
    if not isinstance(disk, int) or disk < 4:
        errors.append("target.disk_gb must be an integer of at least 4")
    if target.get("architecture") != "amd64":
        errors.append("target.architecture must be amd64")
    firmware = target.get("firmware")
    if not isinstance(firmware, list) or not firmware:
        errors.append("target.firmware must be a non-empty list")
    else:
        unknown = sorted(set(firmware) - set(FIRMWARE))
        if unknown:
            errors.append("unknown firmware: " + ", ".join(unknown))
        if len(set(firmware)) != len(firmware):
            errors.append("target.firmware contains duplicates")

    packages = data.get("packages")
    if not isinstance(packages, dict):
        errors.append("packages must be an object")
        packages = {}
    added = packages.get("added")
    removed = packages.get("removed")
    if not isinstance(added, list) or not all(isinstance(item, str) for item in added):
        errors.append("packages.added must be a list of package names")
        added = []
    if not isinstance(removed, list) or not all(isinstance(item, str) for item in removed):
        errors.append("packages.removed must be a list of package names")
        removed = []
    if added:
        errors.append("a minimal variant must not add packages: " + ", ".join(added))
    if len(set(removed)) != len(removed):
        errors.append("packages.removed contains duplicates")

    try:
        locations = package_removal.list_locations()
        protected = package_removal.load_record()
    except package_removal.RemovalError as error:
        errors.append(str(error))
        return errors

    for package in removed:
        if package not in locations:
            errors.append(f"removed package is not in any package list: {package}")
        if package in protected:
            errors.append(f"removed package is protected: {package}")
    for package in protected:
        if package in removed:
            errors.append(f"protected capability would be removed: {package}")
        if package not in locations:
            errors.append(f"protected capability is not in a package list: {package}")

    retained = data.get("retained_capabilities")
    if not isinstance(retained, list) or not all(
        isinstance(item, str) for item in retained
    ):
        errors.append("retained_capabilities must be a list of package names")
    else:
        if set(retained) != set(protected):
            errors.append(
                "retained_capabilities must list every protected package exactly"
            )
        for package in retained:
            if package not in locations:
                errors.append(f"retained capability is not in a package list: {package}")

    constraints = data.get("constraints")
    if not isinstance(constraints, list) or not constraints:
        errors.append("constraints must be a non-empty list")
    not_proven = data.get("not_proven")
    if not isinstance(not_proven, list) or not not_proven:
        errors.append("not_proven must be a non-empty list")
    else:
        text = " ".join(not_proven).lower()
        if "no image" not in text or "not a tested" not in text:
            errors.append("not_proven must state that no image exists and the target is untested")
    return errors


def report(path: Path = PROPOSAL) -> dict:
    """Return a checked summary of the proposal."""
    errors = check(path)
    if errors:
        raise VariantError("; ".join(errors))
    data = load(path)
    locations = package_removal.list_locations()
    protected = package_removal.load_record()
    removed = data["packages"]["removed"]
    return {
        "name": data["name"],
        "edition": data["edition"],
        "ram_mb": data["target"]["ram_mb"],
        "disk_gb": data["target"]["disk_gb"],
        "base_packages": len(locations),
        "removed": len(removed),
        "remaining": len(locations) - len(removed),
        "protected": len(protected),
        "added": len(data["packages"]["added"]),
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Validate the low-RAM minimal-variant proposal."
    )
    parser.add_argument("--check", action="store_true", help="validate the proposal")
    args = parser.parse_args(argv)
    if not args.check:
        parser.error("give --check")
    errors = check()
    if errors:
        print(f"minimal variant: FAIL ({len(errors)} problem(s))", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1
    result = report()
    print(
        "minimal variant: ok "
        f"({result['edition'].upper()}; {result['ram_mb']:,} MB RAM target; "
        f"{result['disk_gb']} GB disk; {result['base_packages']} base packages; "
        f"{result['removed']} removed; {result['remaining']} remaining; "
        f"{result['protected']} protected capabilities retained; "
        f"{result['added']} added; no image)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
