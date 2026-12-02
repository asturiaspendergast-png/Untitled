#!/usr/bin/env python3
"""Audit licence declaration coverage for the shared package lists.

``config/licence-audit.json`` declares one row per shipped common package: a
licence expression or the explicit ``UNRESOLVED`` gap, a category, and where the
licence text lives. This checker validates that record against the real lists.
It does not read licence texts, resolve compatibility, install anything, or
build an image.
"""

from __future__ import annotations

import argparse
import collections
import json
import re
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
REPO = LINUX.parent
CONFIG = LINUX / "config"
RECORD = CONFIG / "licence-audit.json"
PACKAGE_RE = re.compile(r"^[a-z0-9][a-z0-9+.-]*$")
OWN_CATEGORIES = ("own-proprietary", "own-vendored")


class AuditError(RuntimeError):
    """The record cannot be read or is structurally malformed."""


def _load_json(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise AuditError(f"cannot read {path}: {error}") from error


def _nonempty_string(value: object) -> bool:
    return isinstance(value, str) and bool(value.strip())


def load_record(path: Path = RECORD) -> dict:
    """Validate the record's structure; content coverage is checked by ``check``."""
    data = _load_json(path)
    if data.get("schema") != 1:
        raise AuditError(f"{path}: schema must be 1")

    allowed = data.get("allowed_categories")
    if (
        not isinstance(allowed, list)
        or not allowed
        or not all(_nonempty_string(entry) for entry in allowed)
        or len(set(allowed)) != len(allowed)
    ):
        raise AuditError(f"{path}: allowed_categories must be unique non-empty strings")

    review = data.get("review_categories")
    if not isinstance(review, list) or not all(entry in allowed for entry in review):
        raise AuditError(f"{path}: review_categories must be a subset of allowed_categories")

    sources = data.get("allowed_sources")
    if (
        not isinstance(sources, list)
        or not sources
        or not all(_nonempty_string(prefix) for prefix in sources)
    ):
        raise AuditError(f"{path}: allowed_sources must be non-empty prefixes")

    packages = data.get("packages")
    if not isinstance(packages, list) or not packages:
        raise AuditError(f"{path}: packages must be a non-empty list")
    for row in packages:
        if not isinstance(row, dict):
            raise AuditError(f"{path}: package row is not an object")
        package = row.get("package")
        if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
            raise AuditError(f"{path}: invalid package row {package!r}")

    own = data.get("own")
    if not isinstance(own, list) or not own:
        raise AuditError(f"{path}: own must be a non-empty list")
    for row in own:
        if not isinstance(row, dict):
            raise AuditError(f"{path}: own row is not an object")
        for key in ("component", "path", "licence", "category", "text_source"):
            if not _nonempty_string(row.get(key)):
                raise AuditError(
                    f"{path}: own component {row.get('component')!r} has no {key}"
                )
    return data


def shipped_packages(config: Path = CONFIG) -> set[str]:
    """Read every entry in the shared common package lists."""
    packages: set[str] = set()
    for path in sorted((config / "common" / "package-lists").rglob("*.list.chroot")):
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                packages.add(line)
    return packages


def _source_error(
    label: str, source: object, allowed: list[str], repo: Path
) -> str | None:
    if not isinstance(source, str) or not source.strip():
        return (
            f"{label}: text_source is missing or blank; record where the licence "
            f"text lives with one of {', '.join(allowed)}"
        )
    prefix = next((item for item in allowed if source.startswith(item)), None)
    if prefix is None:
        return (
            f"{label}: text_source {source!r} has no allowed prefix "
            f"({', '.join(allowed)}); record where the licence text lives"
        )
    remainder = source[len(prefix) :].strip()
    if not remainder:
        return f"{label}: text_source {source!r} has no path after {prefix}"
    path = remainder.split("#", 1)[0]
    if prefix == "repo:" and not (repo / path).exists():
        return (
            f"{label}: text_source path does not exist in the repository: {path}"
        )
    return None


def check(
    record_path: Path = RECORD,
    config: Path = CONFIG,
    repo: Path = REPO,
) -> dict:
    """Validate declaration coverage against the real common package lists."""
    record = load_record(record_path)
    allowed = record["allowed_categories"]
    review_categories = set(record["review_categories"])
    allowed_sources = record["allowed_sources"]
    rows = record["packages"]
    own = record["own"]

    errors: list[str] = []
    shipped = shipped_packages(config)
    seen: dict[str, dict] = {}

    for row in rows:
        package = row["package"]
        if package in seen:
            errors.append(
                f"{package}: duplicate declaration; keep exactly one row per "
                "shipped package"
            )
        seen[package] = row

        licence = row.get("licence")
        if not _nonempty_string(licence):
            errors.append(
                f"{package}: licence is missing or blank; write the licence "
                "expression or the explicit UNRESOLVED gap"
            )
        category = row.get("category")
        if category not in allowed:
            errors.append(
                f"{package}: category {category!r} is not allowed; use one of "
                f"{', '.join(allowed)}"
            )
        source_problem = _source_error(package, row.get("text_source"), allowed_sources, repo)
        if source_problem:
            errors.append(source_problem)

        basis = row.get("basis")
        if basis not in ("repo", "image", "gap"):
            errors.append(
                f"{package}: basis {basis!r} must be 'repo', 'image' or 'gap'"
            )
        elif basis == "gap":
            if licence != "UNRESOLVED":
                errors.append(
                    f"{package}: basis gap requires licence UNRESOLVED, found "
                    f"{licence!r}; cite the licence or keep the gap"
                )
            if not _nonempty_string(row.get("reason")):
                errors.append(
                    f"{package}: gap has no reason; state why the licence is not "
                    "in the tree"
                )
        elif basis in ("repo", "image"):
            if licence == "UNRESOLVED":
                errors.append(
                    f"{package}: basis {basis} requires a licence, not UNRESOLVED"
                )
            if category == "unresolved":
                errors.append(
                    f"{package}: basis {basis} cannot use the unresolved category"
                )
            if basis == "image" and not str(row.get("text_source", "")).startswith(
                "image:"
            ):
                errors.append(
                    f"{package}: basis image requires an image: text_source"
                )

    for package in sorted(shipped - set(seen)):
        errors.append(
            f"{package}: shipped in config/common/package-lists but has no "
            "licence row; add one to config/licence-audit.json"
        )
    for package in sorted(set(seen) - shipped):
        errors.append(
            f"{package}: declared but not shipped in config/common/package-lists; "
            "remove the row or restore the package"
        )

    for row in own:
        component = row["component"]
        if row["category"] not in OWN_CATEGORIES:
            errors.append(
                f"{component}: own category {row['category']!r} is not one of "
                f"{', '.join(OWN_CATEGORIES)}"
            )
        if not _nonempty_string(row["licence"]):
            errors.append(f"{component}: own licence is missing or blank")
        if row["category"] == "own-proprietary" and row["licence"] != "LicenseRef-Proprietary":
            errors.append(
                f"{component}: own-proprietary must carry LicenseRef-Proprietary, "
                f"found {row['licence']!r}"
            )
        if not (repo / row["path"]).exists():
            errors.append(
                f"{component}: evidence path does not exist: {row['path']}"
            )
        source_problem = _source_error(
            component, row["text_source"], allowed_sources, repo
        )
        if source_problem:
            errors.append(source_problem)

    resolved_repo = sum(1 for row in rows if row.get("basis") == "repo")
    resolved_image = sum(1 for row in rows if row.get("basis") == "image")
    gaps = sum(1 for row in rows if row.get("basis") == "gap")
    categories = collections.Counter(
        row["category"] for row in rows if isinstance(row.get("category"), str)
    )
    review_rows = sum(
        1 for row in rows if row.get("category") in review_categories
    ) + sum(1 for row in own if row["category"] in review_categories)
    return {
        "errors": errors,
        "packages": len(shipped),
        "declarations": len(rows),
        "resolved_repo": resolved_repo,
        "resolved_image": resolved_image,
        "gaps": gaps,
        "categories": dict(categories),
        "own": len(own),
        "review": review_rows,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Audit licence declaration coverage for the shared package lists."
    )
    parser.add_argument("--record", type=Path, default=RECORD)
    parser.add_argument("--config", type=Path, default=CONFIG)
    parser.add_argument("--repo", type=Path, default=REPO)
    parser.add_argument(
        "--report", action="store_true", help="print the measured coverage report"
    )
    args = parser.parse_args(argv)

    try:
        result = check(args.record, args.config, args.repo)
    except AuditError as error:
        print(f"licence audit: cannot audit ({error})", file=sys.stderr)
        return 2

    if result["errors"]:
        print(f"licence audit FAIL ({len(result['errors'])} problem(s))")
        for error in result["errors"][:40]:
            print(f"  - {error}")
        if len(result["errors"]) > 40:
            print(f"  ... and {len(result['errors']) - 40} more")
        return 1

    categories = ", ".join(
        f"{name} {count}" for name, count in sorted(result["categories"].items())
    )
    print(
        "licence audit: ok "
        f"({result['packages']} shipped packages; {result['declarations']} "
        f"declarations; {result['resolved_repo']} resolved from in-tree evidence; "
        f"{result['resolved_image']} resolved from image metadata; "
        f"{result['gaps']} explicit gaps; categories {categories}; "
        f"{result['own']} own components; {result['review']} review rows)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
