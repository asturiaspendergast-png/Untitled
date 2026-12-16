"""Load and check the app suite catalog.

``applications/suites.json`` groups every registry app into exactly one suite.
It records launch commands and app roles; it never copies source. The registry
in ``applications/registry.json`` remains the status and evidence record.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
SUITES = ROOT / "applications" / "suites.json"
REGISTRY = ROOT / "applications" / "registry.json"

QAZ_REQUIRED = ("qaz-book", "qaz-academy", "qaz-persona", "qaz-terminal", "qaz-calculator")


class CatalogError(ValueError):
    """A catalog that cannot be trusted."""


def _read(path: Path) -> dict[str, Any]:
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except OSError as error:
        raise CatalogError(f"cannot read {path.relative_to(ROOT)}: {error}") from error
    except json.JSONDecodeError as error:
        raise CatalogError(f"invalid JSON in {path.relative_to(ROOT)}: {error}") from error
    if not isinstance(data, dict):
        raise CatalogError(f"{path.relative_to(ROOT)} must hold an object")
    return data


def load_suites() -> dict[str, Any]:
    return _read(SUITES)


def load_registry() -> dict[str, Any]:
    return _read(REGISTRY)


def validate() -> list[str]:
    """Return every suite or membership defect. An empty list is a pass."""
    errors: list[str] = []
    suites = load_suites()
    registry = load_registry()

    if suites.get("schema") != 1:
        errors.append("suites.json schema must be 1")
    if not str(suites.get("rule", "")).strip():
        errors.append("suites.json needs a rule")

    registry_apps = registry.get("apps")
    if not isinstance(registry_apps, list) or not registry_apps:
        return errors + ["registry.json must hold a non-empty apps list"]
    known = {app.get("id") for app in registry_apps if isinstance(app, dict)}

    rows = suites.get("suites")
    if not isinstance(rows, list) or not rows:
        return errors + ["suites.json must hold a non-empty suites list"]

    seen_suites: set[str] = set()
    seen_apps: dict[str, str] = {}
    for suite in rows:
        if not isinstance(suite, dict):
            errors.append("every suite must be an object")
            continue
        suite_id = str(suite.get("id", "")).strip()
        if not suite_id:
            errors.append("every suite needs an id")
            continue
        if suite_id in seen_suites:
            errors.append(f"{suite_id}: duplicate suite id")
        seen_suites.add(suite_id)
        for field in ("name", "role", "note"):
            if not str(suite.get(field, "")).strip():
                errors.append(f"{suite_id}: missing {field}")
        if not isinstance(suite.get("split"), bool):
            errors.append(f"{suite_id}: split must be true or false")

        apps = suite.get("apps")
        if not isinstance(apps, list) or not apps:
            errors.append(f"{suite_id}: must hold at least one app")
            continue
        for app in apps:
            if not isinstance(app, dict):
                errors.append(f"{suite_id}: every app must be an object")
                continue
            app_id = str(app.get("id", "")).strip()
            if not app_id:
                errors.append(f"{suite_id}: every app needs an id")
                continue
            if app_id not in known:
                errors.append(f"{suite_id}/{app_id}: not in applications/registry.json")
            if app_id in seen_apps:
                errors.append(f"{app_id}: in both {seen_apps[app_id]} and {suite_id}")
            seen_apps[app_id] = suite_id
            if app.get("role") not in {"app", "shell", "system-image", "library"}:
                errors.append(f"{suite_id}/{app_id}: unknown role {app.get('role')!r}")
            launch = app.get("launch")
            if launch is not None and (
                not isinstance(launch, list) or not launch or not all(isinstance(part, str) for part in launch)
            ):
                errors.append(f"{suite_id}/{app_id}: launch must be null or a string list")
            if launch is None and not str(app.get("launch_note", "")).strip():
                errors.append(f"{suite_id}/{app_id}: a null launch needs a launch_note")

    missing = sorted(known - set(seen_apps))
    for app_id in missing:
        errors.append(f"{app_id}: registry app is not in any suite")

    by_suite = {str(row.get("id")): row for row in rows if isinstance(row, dict)}
    os_suite = by_suite.get("stitchreaper-os")
    if not os_suite:
        errors.append("stitchreaper-os suite is missing")
    elif os_suite.get("split") is not False:
        errors.append("stitchreaper-os must stay in place (split=false)")

    qaz = by_suite.get("qaz")
    if not qaz:
        errors.append("qaz suite is missing")
    else:
        qaz_ids = {str(app.get("id")) for app in qaz.get("apps", []) if isinstance(app, dict)}
        for app_id in QAZ_REQUIRED:
            if app_id not in qaz_ids:
                errors.append(f"qaz suite is missing {app_id}")
    vera = by_suite.get("vera")
    if not vera:
        errors.append("vera suite is missing")
    return errors


def suites() -> list[dict[str, Any]]:
    return list(load_suites().get("suites") or [])


def apps() -> list[dict[str, Any]]:
    """Return every suite app joined with its registry status."""
    registry = {app.get("id"): app for app in load_registry().get("apps") or [] if isinstance(app, dict)}
    rows: list[dict[str, Any]] = []
    for suite in suites():
        for app in suite.get("apps") or []:
            if not isinstance(app, dict):
                continue
            known = registry.get(app.get("id"), {})
            rows.append(
                {
                    "id": app.get("id", ""),
                    "name": known.get("name", app.get("id", "")),
                    "suite": suite.get("id", ""),
                    "suite_name": suite.get("name", ""),
                    "role": app.get("role", ""),
                    "summary": app.get("summary", ""),
                    "launch": app.get("launch"),
                    "launch_note": app.get("launch_note", ""),
                    "tier": known.get("tier", ""),
                    "version": known.get("version", ""),
                    "canonical_path": known.get("canonical_path", ""),
                }
            )
    return rows


def find(app_id: str) -> dict[str, Any]:
    for row in apps():
        if row["id"] == app_id:
            return row
    raise CatalogError(f"unknown app: {app_id}")


def command_for(app_id: str) -> list[str]:
    """Resolve an app's declared launch command without a shell."""
    row = find(app_id)
    launch = row.get("launch")
    if not launch:
        raise CatalogError(f"{app_id} has no launch command: {row.get('launch_note', '')}")
    resolved = [sys.executable if part == "@python" else part for part in launch]
    return resolved


def main(argv: list[str] | None = None) -> int:
    """Print the suite map, or check it with ``--check``."""
    args = list(sys.argv[1:] if argv is None else argv)
    if args and args[0] == "--check":
        errors = validate()
        if errors:
            for error in errors:
                print(f"FAIL {error}")
            return 1
        print(f"OK suites={len(suites())} apps={len(apps())} catalog={SUITES.relative_to(ROOT)}")
        return 0
    for suite in suites():
        print(f"{suite.get('name')} ({suite.get('id')}) — {suite.get('role')}")
        for app in suite.get("apps") or []:
            print(f"  {app.get('id'):<20} {app.get('role'):<12} {app.get('summary')}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
