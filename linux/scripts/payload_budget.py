#!/usr/bin/env python3
"""Check the staged payload against the size budget.

The budget is a decision record: every top-level entry under
``/opt/stitchreaperos`` needs one row with a byte cap and a reason, so a new
component cannot join the image without a recorded size decision. The total cap
is the binding limit; a single component over its own cap also fails.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
BUDGET = LINUX / "config" / "payload-budget.json"
PAYLOAD = Path("opt") / "stitchreaperos"


def measure(payload: Path) -> dict[str, int]:
    """Apparent bytes per top-level entry; a symlink counts its target path."""
    sizes: dict[str, int] = {}
    for entry in sorted(payload.iterdir()):
        if entry.is_symlink():
            sizes[entry.name] = len(os.readlink(entry))
        elif entry.is_file():
            sizes[entry.name] = entry.lstat().st_size
        else:
            total = 0
            for directory, _, files in os.walk(entry):
                for name in files:
                    path = Path(directory) / name
                    if path.is_symlink():
                        total += len(os.readlink(path))
                    else:
                        total += path.lstat().st_size
            sizes[entry.name] = total
    return sizes


def count_files(payload: Path) -> int:
    count = 0
    for _, _, files in os.walk(payload):
        count += len(files)
    return count


def validate(payload: Path, budget_path: Path = BUDGET) -> list[str]:
    errors: list[str] = []
    if not payload.is_dir():
        return [f"{payload}: no staged payload directory"]
    try:
        data = json.loads(budget_path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        return [f"{budget_path}: {error}"]
    if data.get("schema") != 1:
        errors.append(f"{budget_path}: schema must be 1")

    total_cap = data.get("total_bytes")
    if not isinstance(total_cap, int) or total_cap <= 0:
        errors.append(f"{budget_path}: total_bytes must be a positive integer")
        total_cap = 0

    components = data.get("components")
    if not isinstance(components, list) or not components:
        return errors + [f"{budget_path}: components must be a non-empty list"]

    caps: dict[str, int] = {}
    for component in components:
        if not isinstance(component, dict):
            errors.append(f"{budget_path}: component is not an object")
            continue
        name = component.get("name")
        cap = component.get("max_bytes")
        reason = component.get("reason")
        if not isinstance(name, str) or not name:
            errors.append(f"{budget_path}: component has no name")
            continue
        if not isinstance(cap, int) or cap <= 0:
            errors.append(f"{budget_path}: {name} has no positive max_bytes")
            continue
        if not isinstance(reason, str) or not reason.strip():
            errors.append(f"{budget_path}: {name} has no reason")
        if name in caps:
            errors.append(f"{budget_path}: duplicate component {name}")
        caps[name] = cap

    measured = measure(payload)
    for name in sorted(set(measured) - set(caps)):
        errors.append(f"{payload}: payload entry has no budget row: {name}")
    for name in sorted(set(caps) - set(measured)):
        errors.append(f"{payload}: budget row has no payload entry: {name}")
    for name in sorted(set(caps) & set(measured)):
        if measured[name] > caps[name]:
            errors.append(
                f"{name}: {measured[name]:,} bytes over the {caps[name]:,} budget"
            )

    if total_cap:
        cap_sum = sum(caps.values())
        if cap_sum > total_cap:
            errors.append(
                f"{budget_path}: component caps total {cap_sum:,} bytes above the "
                f"{total_cap:,} total"
            )
        total = sum(measured.values())
        if total > total_cap:
            errors.append(
                f"payload: {total:,} bytes over the {total_cap:,} total budget"
            )
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--stage",
        default="build/gnome/config/includes.chroot",
        help="staged includes.chroot directory (default: GNOME stage)",
    )
    parser.add_argument(
        "--budget", default=str(BUDGET), help="budget JSON (default: config/payload-budget.json)"
    )
    parser.add_argument(
        "--report", action="store_true", help="print measured sizes and exit 0"
    )
    arguments = parser.parse_args()

    payload = (Path(arguments.stage) / PAYLOAD).resolve()
    if not payload.is_dir():
        print(
            f"payload budget: no staged payload at {payload}; run make stage-gnome",
            file=sys.stderr,
        )
        return 2

    if arguments.report:
        measured = measure(payload)
        for name, size in sorted(measured.items(), key=lambda item: -item[1]):
            print(f"{size:>12,}  {name}")
        print(f"{sum(measured.values()):>12,}  TOTAL  ({count_files(payload)} files)")
        return 0

    errors = validate(payload, Path(arguments.budget))
    if errors:
        print(f"payload budget FAIL ({len(errors)} problem(s))", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1

    measured = measure(payload)
    data = json.loads(Path(arguments.budget).read_text(encoding="utf-8"))
    caps = {row["name"]: row["max_bytes"] for row in data["components"]}
    largest = max(measured, key=lambda name: measured[name])
    print(
        f"payload budget: ok ({sum(measured.values()):,} bytes of "
        f"{data['total_bytes']:,}; {count_files(payload)} files; "
        f"{len(measured)} components; largest {largest} "
        f"{measured[largest]:,} / {caps[largest]:,})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
