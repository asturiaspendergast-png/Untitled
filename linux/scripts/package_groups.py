#!/usr/bin/env python3
"""Validate the shared package-list groups (OS-T-002).

Every common ``*.list.chroot`` file must be declared once in
``config/package-groups.json``, carry at least one package, contain its declared
required anchors, and contribute no package to another group. This is a
source-level review check: it does not resolve apt dependencies, install
anything, or build an image.

    make package-groups
    python3 scripts/package_groups.py
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
CONFIG = LINUX / "config"
MANIFEST = CONFIG / "package-groups.json"
COMMON = CONFIG / "common" / "package-lists"
PACKAGE_RE = re.compile(r"^[a-z0-9][a-z0-9+.-]*$")
REQUIRED_GROUPS = (
    "live-init",
    "kernel",
    "network",
    "audio",
    "runtime",
    "console-fonts",
    "installer",
    "boot",
    "desktop-portal",
)


class GroupError(RuntimeError):
    """The manifest or one of its list files cannot be read."""


def _load(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise GroupError(f"cannot read {path}: {error}") from error


def load_manifest(path: Path = MANIFEST) -> dict:
    """Validate the manifest shape and return it."""
    data = _load(path)
    if data.get("schema") != 1:
        raise GroupError(f"{path}: schema must be 1")
    groups = data.get("groups")
    if not isinstance(groups, list) or not groups:
        raise GroupError(f"{path}: groups must be a non-empty list")

    names: set[str] = set()
    files: set[str] = set()
    for group in groups:
        if not isinstance(group, dict):
            raise GroupError(f"{path}: group is not an object")
        name = group.get("name")
        filename = group.get("file")
        reason = group.get("reason")
        required = group.get("required")
        if not isinstance(name, str) or not name:
            raise GroupError(f"{path}: group has no name")
        if name in names:
            raise GroupError(f"{path}: duplicate group name {name}")
        names.add(name)
        if (
            not isinstance(filename, str)
            or not filename.endswith(".list.chroot")
            or Path(filename).name != filename
        ):
            raise GroupError(f"{path}: {name} has an invalid file name")
        if filename in files:
            raise GroupError(f"{path}: duplicate list file {filename}")
        files.add(filename)
        if not isinstance(reason, str) or not reason.strip():
            raise GroupError(f"{path}: {name} has no reason")
        if (
            not isinstance(required, list)
            or not required
            or not all(isinstance(item, str) and PACKAGE_RE.fullmatch(item) for item in required)
            or len(set(required)) != len(required)
        ):
            raise GroupError(f"{path}: {name} needs unique package anchors")
    missing = sorted(set(REQUIRED_GROUPS) - names)
    if missing:
        raise GroupError(f"{path}: missing required groups: {', '.join(missing)}")
    return data


def read_list(path: Path) -> list[str]:
    """Read one package list, rejecting malformed or duplicate entries."""
    packages: list[str] = []
    try:
        lines = path.read_text(encoding="utf-8").splitlines()
    except OSError as error:
        raise GroupError(f"cannot read {path}: {error}") from error
    for line in lines:
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        if not PACKAGE_RE.fullmatch(line):
            raise GroupError(f"{path}: invalid package {line!r}")
        if line in packages:
            raise GroupError(f"{path}: duplicate package {line}")
        packages.append(line)
    return packages


def check(manifest: Path = MANIFEST, root: Path = COMMON) -> list[str]:
    """Return every group-coverage problem without touching the tree."""
    try:
        data = load_manifest(manifest)
    except GroupError as error:
        return [str(error)]

    groups = data["groups"]
    errors: list[str] = []
    declared = {group["file"]: group for group in groups}
    if sorted(declared) != [group["file"] for group in groups]:
        errors.append(f"{manifest}: groups must be ordered by file name")

    try:
        actual = {path.name for path in root.glob("*.list.chroot")}
    except OSError as error:
        return errors + [f"cannot list {root}: {error}"]

    for filename in sorted(set(declared) - actual):
        errors.append(f"{manifest}: missing package list {filename}")
    for filename in sorted(actual - set(declared)):
        errors.append(f"{manifest}: package list is not declared: {filename}")

    locations: dict[str, str] = {}
    for group in groups:
        name = group["name"]
        path = root / group["file"]
        if not path.is_file():
            continue
        try:
            packages = read_list(path)
        except GroupError as error:
            errors.append(str(error))
            continue
        if not packages:
            errors.append(f"{path}: group has no packages")
        for anchor in group["required"]:
            if anchor not in packages:
                errors.append(f"{path}: required package is missing: {anchor}")
        for package in packages:
            if package in locations:
                errors.append(
                    f"{path}: package {package} also appears in {locations[package]}"
                )
            else:
                locations[package] = name
    return errors


def summary(manifest: Path = MANIFEST, root: Path = COMMON) -> dict:
    """Return the checked group count, package count and anchor count."""
    errors = check(manifest, root)
    if errors:
        raise GroupError("; ".join(errors))
    data = load_manifest(manifest)
    packages = 0
    anchors = 0
    for group in data["groups"]:
        packages += len(read_list(root / group["file"]))
        anchors += len(group["required"])
    return {"groups": len(data["groups"]), "packages": packages, "anchors": anchors}


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--manifest", type=Path, default=MANIFEST)
    parser.add_argument("--package-lists", type=Path, default=COMMON)
    args = parser.parse_args(argv)
    errors = check(args.manifest, args.package_lists)
    if errors:
        print(f"package groups FAIL ({len(errors)} problem(s))")
        for error in errors:
            print(f"  - {error}")
        return 1
    result = summary(args.manifest, args.package_lists)
    print(
        "package groups: ok "
        f"({result['groups']} groups; {result['packages']} packages; "
        f"{result['anchors']} required anchors; 0 duplicates)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
