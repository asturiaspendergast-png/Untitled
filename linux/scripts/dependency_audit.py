#!/usr/bin/env python3
"""Audit the payload .deb dependencies against the shared image base.

Every package named in the .deb's ``Pre-Depends`` or ``Depends`` must resolve
from ``config/common/package-lists`` — the packages present on all three
editions. A dependency that exists only in an edition list is rejected, because
the payload package must install on GNOME, Plasma and Hyprland alike.

    make payload-deps
    python3 scripts/dependency_audit.py --deb dist/stitchreaperos-linux_0.1.0_all.deb

No root, network or installed system is required. This checks package metadata;
it does not install the package or prove apt resolution.
"""

from __future__ import annotations

import argparse
import re
import shutil
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
DIST = LINUX / "dist"
COMMON_LISTS = LINUX / "config" / "common" / "package-lists"
VERSION_FILE = LINUX / "VERSION"
FIELDS = ("Pre-Depends", "Depends")
NAME_RE = re.compile(r"^([a-z0-9][a-z0-9+.-]*)")


class AuditError(RuntimeError):
    """The package or its metadata could not be read."""


@dataclass(frozen=True)
class Group:
    raw: str
    alternatives: tuple[str, ...]


@dataclass(frozen=True)
class Audit:
    base: set[str]
    declared: list[tuple[str, str]]
    resolved: list[tuple[str, str]]
    violations: list[tuple[str, str]]


def package_name(alternative: str) -> str | None:
    """Return the package name from one dependency alternative."""
    text = re.sub(r"<[^>]*>", "", alternative)
    text = re.sub(r"\[[^\]]*\]", "", text).strip()
    match = NAME_RE.match(text)
    return match.group(1) if match else None


def parse_depends(raw: str) -> list[Group]:
    """Split a dependency field into groups of alternatives."""
    groups: list[Group] = []
    for chunk in raw.split(","):
        chunk = chunk.strip()
        if not chunk or chunk == "(none)":
            continue
        names = tuple(
            name
            for alternative in chunk.split("|")
            if (name := package_name(alternative))
        )
        groups.append(Group(chunk, names))
    return groups


def base_packages(directory: Path = COMMON_LISTS) -> set[str]:
    """Every package named in the shared common lists."""
    packages: set[str] = set()
    paths = sorted(directory.glob("*.list.chroot"))
    if not paths:
        raise AuditError(f"no package lists under {directory}")
    for path in paths:
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            packages.add(line.split()[0].split(":")[0])
    return packages


def field(deb: Path, name: str) -> str:
    dpkg = shutil.which("dpkg-deb")
    if not dpkg:
        raise AuditError("dpkg-deb not found; install dpkg")
    if not deb.is_file():
        raise AuditError(f"package not found: {deb}")
    result = subprocess.run(
        [dpkg, "-f", str(deb), name],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise AuditError(result.stderr.strip() or f"cannot read {name} from {deb}")
    return result.stdout.strip()


def audit(deb: Path, package_lists: Path = COMMON_LISTS) -> Audit:
    base = base_packages(package_lists)
    declared: list[tuple[str, str]] = []
    resolved: list[tuple[str, str]] = []
    violations: list[tuple[str, str]] = []
    for field_name in FIELDS:
        raw = field(deb, field_name)
        if not raw:
            continue
        declared.append((field_name, raw))
        for group in parse_depends(raw):
            match = next(
                (name for name in group.alternatives if name in base),
                None,
            )
            if match:
                resolved.append((group.raw, match))
            else:
                violations.append((field_name, group.raw))
    return Audit(base, declared, resolved, violations)


def default_deb() -> Path:
    try:
        version = VERSION_FILE.read_text(encoding="utf-8").strip()
    except OSError as error:
        raise AuditError(f"cannot read {VERSION_FILE}: {error}") from error
    return DIST / f"stitchreaperos-linux_{version}_all.deb"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Audit payload .deb dependencies.")
    parser.add_argument("--deb", type=Path, default=None, help="payload .deb")
    parser.add_argument(
        "--package-lists",
        type=Path,
        default=COMMON_LISTS,
        help="shared common package-list directory",
    )
    args = parser.parse_args(argv)
    deb = (args.deb or default_deb()).resolve()
    try:
        result = audit(deb, args.package_lists)
    except AuditError as error:
        print(f"dependency audit: {error}", file=sys.stderr)
        return 1

    print(f"dependency audit — {deb}")
    if result.declared:
        for field_name, raw in result.declared:
            print(f"  {field_name}: {raw}")
    else:
        print("  Pre-Depends: (none)")
        print("  Depends: (none)")
    for raw, match in result.resolved:
        print(f"  ok: {raw} -> {match}")
    for field_name, raw in result.violations:
        print(
            f"  FAIL: {field_name} {raw!r} has no package in the shared base",
            file=sys.stderr,
        )
    print(f"  base: {len(result.base)} packages from {args.package_lists.name}")
    if result.violations:
        print(
            f"dependency audit: {len(result.violations)} violation(s)",
            file=sys.stderr,
        )
        return 1
    print("dependency audit: ok")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
