#!/usr/bin/env python3
"""Validate the `stitchreaperos recover` design (OS-T-016).

This checks a design document's machine-readable policy. It does not install,
restore, stop a service or create a command.

    make recovery-design
    python3 scripts/recovery_design.py --check
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
POLICY = LINUX / "config" / "recovery-policy.json"
REQUIRED_EXCLUSIONS = (
    "operating-system",
    "bootloader",
    "disk-encryption",
    "user accounts",
)
REQUIRED_FLOW = ("stop", "status", "doctor", "rollback")


class RecoveryDesignError(RuntimeError):
    """The recovery design is malformed or overclaims what it covers."""


def _load(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise RecoveryDesignError(f"cannot read {path}: {error}") from error


def load(path: Path = POLICY) -> dict:
    data = _load(path)
    if data.get("schema") != 1:
        raise RecoveryDesignError(f"{path}: schema must be 1")
    return data


def _strings(value) -> bool:
    return isinstance(value, list) and bool(value) and all(
        isinstance(item, str) and item.strip() for item in value
    )


def check(path: Path = POLICY) -> list[str]:
    """Return every contradiction or missing design section."""
    try:
        data = load(path)
    except RecoveryDesignError as error:
        return [str(error)]

    errors: list[str] = []
    if data.get("command") != "stitchreaperos recover":
        errors.append("command must be stitchreaperos recover")
    if data.get("status") != "design-only":
        errors.append("status must be design-only; no recover command is shipped")

    inputs = data.get("inputs")
    if not isinstance(inputs, dict):
        errors.append("inputs must be an object")
        inputs = {}
    for field, required in (("required", True), ("optional", False)):
        values = inputs.get(field)
        if not isinstance(values, list):
            errors.append(f"inputs.{field} must be a list")
            continue
        if required and not values:
            errors.append("inputs.required must be a non-empty list")
        for index, value in enumerate(values):
            if not isinstance(value, str) or not value.strip():
                errors.append(
                    f"inputs.{field}[{index}] must be a non-empty string"
                )
            elif "://" in value.lower() or value.lower().startswith("www."):
                errors.append(f"inputs.{field}[{index}] must be local, not a URL")
    if inputs.get("network") is not False:
        errors.append("inputs.network must be false; recovery accepts no network inputs")

    restores = data.get("restores")
    if not isinstance(restores, list) or not restores:
        errors.append("restores must be a non-empty list")
        restores = []
    seen: set[str] = set()
    for index, row in enumerate(restores):
        if not isinstance(row, dict):
            errors.append(f"restores[{index}] must be an object")
            continue
        for key in ("item", "source", "verification", "method"):
            value = row.get(key)
            if not isinstance(value, str) or not value.strip():
                errors.append(f"restores[{index}] has no {key}")
        item = row.get("item")
        if isinstance(item, str):
            if item in seen:
                errors.append(f"duplicate restored item: {item}")
            seen.add(item)
        for key in ("source", "verification", "method"):
            value = row.get(key)
            if isinstance(value, str) and "http" in value.lower():
                errors.append(f"restores[{index}].{key} must be local, not a URL")

    exclusions = data.get("does_not_restore")
    if not _strings(exclusions):
        errors.append("does_not_restore must be a non-empty list")
        exclusions = []
    text = " ".join(exclusions).lower()
    for required in REQUIRED_EXCLUSIONS:
        if required not in text:
            errors.append(f"does_not_restore must name {required}")

    flow = data.get("flow")
    if not _strings(flow) or len(flow) < 5:
        errors.append("flow must list at least five ordered steps")
        flow = []
    flow_text = " ".join(flow).lower()
    for required in REQUIRED_FLOW:
        if required not in flow_text:
            errors.append(f"flow must include {required}")

    failures = data.get("failure_cases")
    if not _strings(failures) or len(failures) < 3:
        errors.append("failure_cases must list at least three cases")

    not_implemented = data.get("not_implemented")
    if not _strings(not_implemented):
        errors.append("not_implemented must be a non-empty list")
        not_implemented = []
    not_text = " ".join(not_implemented).lower()
    if "recover command" not in not_text:
        errors.append("not_implemented must state that no recover command is shipped")
    if "recovery has been run" not in not_text:
        errors.append("not_implemented must state that no recovery has been run")
    return errors


def report(path: Path = POLICY) -> dict:
    """Return a checked summary of the design."""
    errors = check(path)
    if errors:
        raise RecoveryDesignError("; ".join(errors))
    data = load(path)
    return {
        "restores": len(data["restores"]),
        "exclusions": len(data["does_not_restore"]),
        "flow": len(data["flow"]),
        "failures": len(data["failure_cases"]),
        "not_implemented": len(data["not_implemented"]),
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Validate the stitchreaperos recover design (not the command)."
    )
    parser.add_argument("--check", action="store_true", help="validate the design")
    args = parser.parse_args(argv)
    if not args.check:
        parser.error("give --check")
    errors = check()
    if errors:
        print(f"recovery design: FAIL ({len(errors)} problem(s))", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1
    result = report()
    print(
        "recovery design: ok "
        f"({result['restores']} restored groups; {result['exclusions']} exclusions; "
        f"{result['flow']} flow steps; {result['failures']} failure cases; "
        f"{result['not_implemented']} unimplemented items; design only, no command)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
