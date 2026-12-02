#!/usr/bin/env python3
"""Plan, simulate and apply a package removal, then re-run the ledger gate.

The procedure is documented in ``docs/07_PACKAGE_REMOVAL.md``. A removal is
complete only when the package-list line and the ledger row are both gone and
``make package-ledger`` still passes. This tool refuses a package the image
cannot lose, proves the complete and incomplete cases, and can apply the two
edits atomically with a rollback if the gate fails.
"""

from __future__ import annotations

import argparse
import json
import re
import shutil
import sys
import tempfile
from pathlib import Path

import package_ledger

LINUX = Path(__file__).resolve().parent.parent
CONFIG = LINUX / "config"
LEDGER = CONFIG / "package-ledger.json"
RECORD = CONFIG / "package-removal.json"
PACKAGE_RE = re.compile(r"^[a-z0-9][a-z0-9+.-]*$")


class RemovalError(RuntimeError):
    """The removal is refused or leaves the ledger gate failing."""


def _load_json(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise RemovalError(f"cannot read {path}: {error}") from error


def load_record(path: Path = RECORD) -> dict[str, dict]:
    """Return the protected packages keyed by package name."""
    data = _load_json(path)
    if data.get("schema") != 1:
        raise RemovalError(f"{path}: schema must be 1")
    rows = data.get("protected")
    if not isinstance(rows, list) or not rows:
        raise RemovalError(f"{path}: protected must be a non-empty list")
    protected: dict[str, dict] = {}
    for row in rows:
        if not isinstance(row, dict):
            raise RemovalError(f"{path}: protected row is not an object")
        package = row.get("package")
        if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
            raise RemovalError(f"{path}: invalid protected package {package!r}")
        if package in protected:
            raise RemovalError(f"{path}: duplicate protected package {package}")
        for key in ("capability", "evidence"):
            value = row.get(key)
            if not isinstance(value, str) or not value.strip():
                raise RemovalError(f"{path}: {package} has no {key}")
        if not (LINUX / row["evidence"]).exists():
            raise RemovalError(
                f"{path}: {package} evidence does not exist: {row['evidence']}"
            )
        protected[package] = row
    return protected


def list_locations(config: Path = CONFIG) -> dict[str, list[Path]]:
    """Map every package-list entry to the list files that carry it."""
    locations: dict[str, list[Path]] = {}
    for path in sorted(config.rglob("*.list.chroot")):
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                locations.setdefault(line, []).append(path)
    return locations


def ledger_groups(ledger: Path = LEDGER) -> dict[str, str]:
    """Map every ledger package to its group name."""
    data = _load_json(ledger)
    groups: dict[str, str] = {}
    for group in data.get("groups", []):
        for package in group.get("packages", []):
            groups[package] = group.get("name")
    return groups


def plan(
    package: str,
    *,
    config: Path = CONFIG,
    ledger: Path = LEDGER,
    record: Path = RECORD,
) -> dict:
    """Return what a complete removal would edit, or refuse with a reason."""
    if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
        raise RemovalError(f"invalid package name: {package!r}")
    protected = load_record(record)
    locations = list_locations(config)
    groups = ledger_groups(ledger)
    if package not in locations and package not in groups:
        raise RemovalError(f"{package} is not in any package list or the ledger")
    if package in protected:
        row = protected[package]
        raise RemovalError(
            f"{package} is protected: {row['capability']} (evidence: {row['evidence']})"
        )
    if not locations.get(package):
        raise RemovalError(f"{package} has a ledger row but no package-list line")
    if package not in groups:
        raise RemovalError(f"{package} is listed but has no ledger row")
    return {
        "package": package,
        "lists": [path.relative_to(config).as_posix() for path in locations[package]],
        "group": groups[package],
    }


def _remove_list_line(text: str, package: str) -> str:
    lines = text.splitlines(keepends=True)
    kept = [line for line in lines if line.strip() != package]
    if len(kept) == len(lines):
        raise RemovalError(f"{package} not found in the package list")
    return "".join(kept)


def _matching_bracket(text: str, opening: int) -> int:
    depth = 0
    for index in range(opening, len(text)):
        if text[index] == "[":
            depth += 1
        elif text[index] == "]":
            depth -= 1
            if depth == 0:
                return index
    raise RemovalError("unbalanced ledger package array")


def _remove_ledger_entry(text: str, group: str, package: str) -> str:
    marker = f'"name": "{group}"'
    start = text.find(marker)
    if start < 0:
        raise RemovalError(f"ledger group not found: {group}")
    key = '"packages"'
    key_start = text.find(key, start)
    if key_start < 0:
        raise RemovalError(f"ledger group has no packages array: {group}")
    opening = text.find("[", key_start)
    closing = _matching_bracket(text, opening)
    inner = text[opening + 1 : closing]
    token = json.dumps(package)
    if token not in inner:
        raise RemovalError(f"{package} is not in ledger group {group}")
    updated = re.sub(r"[ \t]*" + re.escape(token) + r"\s*,", "", inner, count=1)
    if updated == inner:
        updated = re.sub(r",\s*" + re.escape(token), "", inner, count=1)
    if updated == inner:
        updated = inner.replace(token, "", 1)
    return text[: opening + 1] + updated + text[closing:]


def _write_removal(
    package: str,
    *,
    config: Path,
    ledger: Path,
    record: Path,
) -> dict:
    """Edit the list lines and the ledger row together, rolling back on failure."""
    if ledger.parent != config:
        raise RemovalError("the ledger must live inside the config directory")
    planned = plan(package, config=config, ledger=ledger, record=record)
    originals: dict[Path, str] = {}
    changed: list[Path] = []

    for relative in planned["lists"]:
        path = config / relative
        original = path.read_text(encoding="utf-8")
        originals[path] = original
        path.write_text(_remove_list_line(original, package), encoding="utf-8")
        changed.append(path)

    original_ledger = ledger.read_text(encoding="utf-8")
    originals[ledger] = original_ledger
    updated_ledger = _remove_ledger_entry(original_ledger, planned["group"], package)
    try:
        json.loads(updated_ledger)
    except ValueError as error:
        for path, text in originals.items():
            path.write_text(text, encoding="utf-8")
        raise RemovalError(f"ledger edit would not parse: {error}") from error
    ledger.write_text(updated_ledger, encoding="utf-8")
    changed.append(ledger)

    errors = package_ledger.validate(ledger, config_root=config)
    if errors:
        for path, text in originals.items():
            path.write_text(text, encoding="utf-8")
        raise RemovalError(
            "removal left the ledger gate failing: " + "; ".join(errors)
        )
    return {"package": package, "group": planned["group"], "changed": changed}


def simulate(
    package: str,
    *,
    config: Path = CONFIG,
    ledger: Path = LEDGER,
    record: Path = RECORD,
) -> dict:
    """Prove a complete removal on a disposable copy of the config tree."""
    if ledger.parent != config:
        raise RemovalError("the ledger must live inside the config directory")
    with tempfile.TemporaryDirectory() as temporary:
        copy = Path(temporary) / "config"
        shutil.copytree(config, copy, ignore=shutil.ignore_patterns("__pycache__"))
        planned = plan(
            package,
            config=copy,
            ledger=copy / ledger.name,
            record=copy / record.name,
        )
        _write_removal(
            package,
            config=copy,
            ledger=copy / ledger.name,
            record=copy / record.name,
        )
        return {
            "package": package,
            "group": planned["group"],
            "lists": planned["lists"],
            "errors": [],
        }


def apply(
    package: str,
    *,
    config: Path = CONFIG,
    ledger: Path = LEDGER,
    record: Path = RECORD,
) -> dict:
    """Remove the package from the real lists and ledger after the gate passes."""
    return _write_removal(package, config=config, ledger=ledger, record=record)


def self_check(
    *,
    config: Path = CONFIG,
    ledger: Path = LEDGER,
    record: Path = RECORD,
) -> dict:
    """Prove every listed package is protected or fully removable."""
    try:
        protected = load_record(record)
    except RemovalError as error:
        return {"packages": 0, "protected": 0, "removable": 0, "failures": [str(error)]}

    locations = list_locations(config)
    groups = ledger_groups(ledger)
    failures: list[str] = []

    for package in sorted(protected):
        if package not in locations:
            failures.append(f"protected package is not in any package list: {package}")
        if package not in groups:
            failures.append(f"protected package has no ledger row: {package}")

    removable = 0
    for package in sorted(locations):
        if package in protected:
            continue
        if package not in groups:
            failures.append(f"{package}: no ledger row")
            continue
        try:
            simulate(package, config=config, ledger=ledger, record=record)
        except RemovalError as error:
            failures.append(f"{package}: {error}")
            continue
        removable += 1

    for package in sorted(set(groups) - set(locations)):
        failures.append(f"ledger package not in a package list: {package}")

    return {
        "packages": len(locations),
        "protected": len(protected),
        "removable": removable,
        "failures": failures,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Plan, prove or apply a package removal against the ledger gate."
    )
    parser.add_argument("--package", help="package to inspect, simulate or remove")
    parser.add_argument(
        "--apply",
        action="store_true",
        help="edit the real package lists and ledger (default: dry run)",
    )
    parser.add_argument(
        "--self-check",
        action="store_true",
        help="prove every package is protected or fully removable",
    )
    args = parser.parse_args(argv)

    try:
        if args.self_check:
            result = self_check()
            if result["failures"]:
                print(f"package removal FAIL ({len(result['failures'])} problem(s))")
                for failure in result["failures"]:
                    print(f"  - {failure}")
                return 1
            print(
                "package removal: ok "
                f"({result['packages']} packages; {result['protected']} protected; "
                f"{result['removable']} removable simulations passed; "
                "ledger gate re-validated after each)"
            )
            return 0
        if not args.package:
            parser.error("give --package NAME or --self-check")
        if args.apply:
            result = apply(args.package)
            print(
                f"removed {args.package} from {len(result['changed'])} file(s) "
                f"in ledger group {result['group']}; ledger gate: ok"
            )
            return 0
        result = plan(args.package)
        print(f"package: {result['package']}")
        print(f"lists: {', '.join(result['lists'])}")
        print(f"ledger group: {result['group']}")
        print("protected: no")
        print(
            "next: remove the list line and the ledger row together, then run "
            "make package-ledger and make stage-gnome; --apply does both edits "
            "and rolls back if the gate fails"
        )
        return 0
    except RemovalError as error:
        print(f"package removal refused: {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
