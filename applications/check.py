#!/usr/bin/env python3
"""Validate the application migration registry.

The registry is deliberately small: a canonical source path, a status document in
the matching tier folder, verification evidence, and blockers. This checker keeps
the scaffold from becoming a place where an unsupported approval can hide.

    python3 applications/check.py
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = Path(__file__).resolve().parent / "registry.json"
TIERS = {"approved", "incomplete"}
RESULTS = {"pass", "fail", "skip"}
REQUIRED = {
    "id",
    "name",
    "tier",
    "kind",
    "canonical_path",
    "app_doc",
    "approved_surfaces",
    "verification",
    "limits",
    "blockers",
    "next",
}


def main() -> int:
    try:
        data = json.loads(REGISTRY.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        print(f"FAIL cannot read {REGISTRY}: {error}")
        return 1

    errors: list[str] = []
    apps = data.get("apps")
    if data.get("schema") != 1:
        errors.append("registry schema must be 1")
    if not isinstance(apps, list) or not apps:
        errors.append("registry must contain a non-empty apps list")
        apps = []

    seen: set[str] = set()
    approved = incomplete = 0

    for app in apps:
        if not isinstance(app, dict):
            errors.append("every app entry must be an object")
            continue
        app_id = app.get("id", "<missing-id>")
        missing = sorted(REQUIRED - app.keys())
        if missing:
            errors.append(f"{app_id}: missing keys {', '.join(missing)}")
            continue
        if app_id in seen:
            errors.append(f"{app_id}: duplicate id")
        seen.add(app_id)

        tier = app["tier"]
        if tier not in TIERS:
            errors.append(f"{app_id}: tier must be one of {sorted(TIERS)}")
            continue

        expected_doc = ROOT / "applications" / tier / app_id / "APP.md"
        declared_doc = ROOT / app["app_doc"]
        if declared_doc != expected_doc:
            errors.append(
                f"{app_id}: app_doc must be applications/{tier}/{app_id}/APP.md"
            )
        if not declared_doc.is_file():
            errors.append(f"{app_id}: missing status document {app['app_doc']}")

        canonical = ROOT / app["canonical_path"]
        if not canonical.exists():
            errors.append(f"{app_id}: canonical path does not exist: {app['canonical_path']}")

        for item in app["verification"]:
            if not isinstance(item, dict):
                errors.append(f"{app_id}: verification entries must be objects")
                continue
            if item.get("result") not in RESULTS:
                errors.append(f"{app_id}: unknown verification result {item.get('result')!r}")
            if not item.get("command") or not item.get("detail"):
                errors.append(f"{app_id}: verification needs command and detail")

        results = [item.get("result") for item in app["verification"] if isinstance(item, dict)]
        blockers = app["blockers"]

        if tier == "approved":
            approved += 1
            if blockers:
                errors.append(f"{app_id}: approved entries must not have blockers")
            if "pass" not in results:
                errors.append(f"{app_id}: approved without a passing verification")
            if "fail" in results:
                errors.append(f"{app_id}: approved despite a failing verification")
            if not app["approved_surfaces"]:
                errors.append(f"{app_id}: approved without an approved surface")
        else:
            incomplete += 1
            if not blockers:
                errors.append(f"{app_id}: incomplete entries need at least one blocker")
            if app["approved_surfaces"]:
                errors.append(f"{app_id}: incomplete entries must not claim approved surfaces")

    # The suite map groups every registry app into exactly one app suite.
    sys.path.insert(0, str(ROOT))
    from apps.catalog import validate as validate_suites

    suite_errors = validate_suites()
    for error in suite_errors:
        errors.append(f"suites: {error}")

    if errors:
        for error in errors:
            print(f"FAIL {error}")
        print(f"RESULT apps={len(apps)} approved={approved} incomplete={incomplete} errors={len(errors)}")
        return 1

    print(
        f"OK applications={len(apps)} approved={approved} incomplete={incomplete} "
        f"suites=valid registry={REGISTRY.relative_to(ROOT)}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
