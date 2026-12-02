#!/usr/bin/env python3
"""Check the Linux package ledger against every package list."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
LEDGER = LINUX / "config" / "package-ledger.json"
PACKAGE_RE = re.compile(r"^[a-z0-9][a-z0-9+.-]*$")


def listed_packages(config: Path | None = None) -> set[str]:
    packages: set[str] = set()
    root = config or (LINUX / "config")
    for path in sorted(root.rglob("*.list.chroot")):
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                packages.add(line)
    return packages


def validate(ledger: Path = LEDGER, config_root: Path | None = None) -> list[str]:
    errors: list[str] = []
    try:
        data = json.loads(ledger.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        return [f"{ledger}: {error}"]
    if data.get("schema") != 1:
        errors.append(f"{ledger}: schema must be 1")
    groups = data.get("groups")
    if not isinstance(groups, list) or not groups:
        return errors + [f"{ledger}: groups must be a non-empty list"]

    recorded: dict[str, str] = {}
    for group in groups:
        if not isinstance(group, dict):
            errors.append(f"{ledger}: group is not an object")
            continue
        name = group.get("name")
        reason = group.get("reason")
        exit_test = group.get("exit")
        packages = group.get("packages")
        if not isinstance(name, str) or not name:
            errors.append(f"{ledger}: group has no name")
        if not isinstance(reason, str) or not reason.strip():
            errors.append(f"{ledger}: {name} has no reason")
        if not isinstance(exit_test, str) or not exit_test.strip():
            errors.append(f"{ledger}: {name} has no exit test")
        if not isinstance(packages, list):
            errors.append(f"{ledger}: {name} has no package list")
            continue
        for package in packages:
            if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
                errors.append(f"{ledger}: invalid package {package!r}")
                continue
            if package in recorded:
                errors.append(f"{ledger}: duplicate package {package}")
            recorded[package] = name

    actual = listed_packages(config_root)
    for package in sorted(actual - set(recorded)):
        errors.append(f"{ledger}: package list has no ledger row: {package}")
    for package in sorted(set(recorded) - actual):
        errors.append(f"{ledger}: ledger package not in a package list: {package}")
    return errors


def main() -> int:
    errors = validate()
    if errors:
        print(f"package ledger FAIL ({len(errors)} problem(s))")
        for error in errors:
            print(f"  - {error}")
        return 1
    print(f"package ledger OK: {len(listed_packages())} packages in {len(json.loads(LEDGER.read_text(encoding='utf-8'))['groups'])} groups")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
