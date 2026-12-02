#!/usr/bin/env python3
"""Check that every shipped lesson sample has a declared font provider.

The record in ``config/font-coverage.json`` is the declaration: which corpus is
sampled, which Unicode blocks each script needs, which shipped packages provide
them, and which locale relies on which scripts. This checker validates that
declaration against the real common package lists and the real lesson corpus,
and fails with the file, line and codepoint when a character has no provider.
"""

from __future__ import annotations

import argparse
import collections
import json
import re
import sys
import unicodedata
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
REPO = LINUX.parent
CONFIG = LINUX / "config"
RECORD = CONFIG / "font-coverage.json"
DEFAULTS = CONFIG / "locale-defaults.json"
PACKAGE_RE = re.compile(r"^[a-z0-9][a-z0-9+.-]*$")
SCRIPT_RE = re.compile(r"^[a-z0-9][a-z0-9-]*$")
CODEPOINT_RE = re.compile(r"^U\+([0-9A-Fa-f]{4,6})$")


class CoverageError(RuntimeError):
    """The record or an input cannot be read, so the gate cannot run."""


def _load_json(path: Path) -> dict:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise CoverageError(f"cannot read {path}: {error}") from error


def _codepoint(value: object, where: str) -> int:
    match = CODEPOINT_RE.fullmatch(value) if isinstance(value, str) else None
    if not match:
        raise CoverageError(f"{where}: invalid codepoint {value!r}; use U+XXXX")
    codepoint = int(match.group(1), 16)
    if codepoint > 0x10FFFF:
        raise CoverageError(f"{where}: codepoint {value} is outside Unicode")
    return codepoint


def load_record(path: Path = RECORD) -> dict:
    """Validate the shape of the coverage record and return it."""
    data = _load_json(path)
    if data.get("schema") != 1:
        raise CoverageError(f"{path}: schema must be 1")

    corpus = data.get("corpus")
    if not isinstance(corpus, list) or not corpus:
        raise CoverageError(f"{path}: corpus must be a non-empty list")
    for entry in corpus:
        if not isinstance(entry, str) or not entry:
            raise CoverageError(f"{path}: corpus entry is not a path")
        if Path(entry).is_absolute() or ".." in Path(entry).parts:
            raise CoverageError(f"{path}: corpus entry escapes the repository: {entry}")

    scripts = data.get("scripts")
    if not isinstance(scripts, list) or not scripts:
        raise CoverageError(f"{path}: scripts must be a non-empty list")
    names: set[str] = set()
    blocks: list[tuple[int, int, str]] = []
    for script in scripts:
        if not isinstance(script, dict):
            raise CoverageError(f"{path}: script is not an object")
        name = script.get("name")
        if not isinstance(name, str) or not SCRIPT_RE.fullmatch(name):
            raise CoverageError(f"{path}: invalid script name {name!r}")
        if name in names:
            raise CoverageError(f"{path}: duplicate script {name}")
        names.add(name)

        ranges = script.get("blocks")
        if not isinstance(ranges, list) or not ranges:
            raise CoverageError(f"{path}: {name} has no blocks")
        normalized: list[list[int]] = []
        for pair in ranges:
            if not isinstance(pair, list) or len(pair) != 2:
                raise CoverageError(f"{path}: {name} block is not a pair")
            start = _codepoint(pair[0], f"{path}: {name}")
            end = _codepoint(pair[1], f"{path}: {name}")
            if start > end:
                raise CoverageError(f"{path}: {name} block starts after it ends")
            normalized.append([start, end])
            blocks.append((start, end, name))
        script["blocks"] = normalized

        providers = script.get("providers")
        if not isinstance(providers, list) or not providers:
            raise CoverageError(f"{path}: {name} has no providers")
        for package in providers:
            if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
                raise CoverageError(f"{path}: {name} has an invalid provider {package!r}")

        sample = script.get("sample")
        if not isinstance(sample, str) or not sample.strip():
            raise CoverageError(f"{path}: {name} has no sample")

    blocks.sort()
    for previous, current in zip(blocks, blocks[1:]):
        if current[0] <= previous[1]:
            raise CoverageError(
                f"{path}: blocks overlap: {previous[2]} {previous[0]:04X}-"
                f"{previous[1]:04X} and {current[2]} {current[0]:04X}-{current[1]:04X}"
            )

    locales = data.get("locales")
    if not isinstance(locales, list) or not locales:
        raise CoverageError(f"{path}: locales must be a non-empty list")
    for entry in locales:
        if not isinstance(entry, dict):
            raise CoverageError(f"{path}: locale entry is not an object")
        locale = entry.get("locale")
        if not isinstance(locale, str) or not locale:
            raise CoverageError(f"{path}: locale entry has no locale")
        used = entry.get("scripts")
        if not isinstance(used, list) or not used:
            raise CoverageError(f"{path}: {locale} has no scripts")
        for name in used:
            if name not in names:
                raise CoverageError(f"{path}: {locale} names unknown script {name!r}")

    not_required = data.get("not_required", [])
    if not isinstance(not_required, list):
        raise CoverageError(f"{path}: not_required must be a list")
    seen: set[str] = set()
    for row in not_required:
        if not isinstance(row, dict):
            raise CoverageError(f"{path}: not_required row is not an object")
        package = row.get("package")
        if not isinstance(package, str) or not PACKAGE_RE.fullmatch(package):
            raise CoverageError(f"{path}: invalid not_required package {package!r}")
        if package in seen:
            raise CoverageError(f"{path}: duplicate not_required package {package}")
        if not isinstance(row.get("reason"), str) or not row["reason"].strip():
            raise CoverageError(f"{path}: {package} has no reason")
        seen.add(package)
    for script in scripts:
        for package in script["providers"]:
            if package in seen:
                raise CoverageError(
                    f"{path}: {package} is both a provider and not_required"
                )
    return data


def shipped_packages(config: Path = CONFIG, *, common_only: bool = False) -> set[str]:
    """Read the real package lists; the shared base is the default for fonts."""
    root = config / "common" / "package-lists" if common_only else config
    packages: set[str] = set()
    for path in sorted(root.rglob("*.list.chroot")):
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                packages.add(line)
    return packages


def defaults_locale(path: Path = DEFAULTS) -> str:
    data = _load_json(path)
    if data.get("schema") != 1:
        raise CoverageError(f"{path}: schema must be 1")
    locale = data.get("locale")
    if not isinstance(locale, str) or not locale:
        raise CoverageError(f"{path}: no locale")
    return locale


def corpus_files(record: dict, repo: Path = REPO) -> list[Path]:
    root = repo.resolve()
    files: list[Path] = []
    for entry in record["corpus"]:
        directory = (root / entry).resolve()
        if not directory.is_relative_to(root):
            raise CoverageError(f"corpus entry escapes the repository: {entry}")
        if not directory.is_dir():
            raise CoverageError(f"corpus directory does not exist: {directory}")
        files.extend(sorted(directory.rglob("*.md")))
    if not files:
        raise CoverageError("corpus has no markdown files")
    return files


def _script_for(codepoint: int, scripts: list[dict]) -> str | None:
    for script in scripts:
        for start, end in script["blocks"]:
            if start <= codepoint <= end:
                return script["name"]
    return None


def scan(files: list[Path], repo: Path, scripts: list[dict]) -> dict:
    """Return occurrences, per-script counts, and every uncovered character."""
    occurrences = 0
    distinct: set[str] = set()
    per_script: collections.Counter[str] = collections.Counter()
    gaps: list[dict] = []
    for path in files:
        relative = path.relative_to(repo.resolve()).as_posix()
        text = path.read_text(encoding="utf-8")
        for number, line in enumerate(text.splitlines(), 1):
            for character in line:
                codepoint = ord(character)
                if codepoint < 128:
                    continue
                occurrences += 1
                distinct.add(character)
                name = _script_for(codepoint, scripts)
                if name is not None:
                    per_script[name] += 1
                    continue
                try:
                    unicode_name = unicodedata.name(character)
                except ValueError:
                    unicode_name = "UNNAMED"
                gaps.append(
                    {
                        "character": character,
                        "codepoint": f"U+{codepoint:04X}",
                        "name": unicode_name,
                        "file": relative,
                        "line": number,
                    }
                )
    return {
        "occurrences": occurrences,
        "distinct": distinct,
        "per_script": per_script,
        "gaps": gaps,
    }


def check(
    record_path: Path = RECORD,
    config: Path = CONFIG,
    repo: Path = REPO,
    defaults: Path = DEFAULTS,
) -> dict:
    """Validate the declaration against the real lists, locale default and corpus."""
    record = load_record(record_path)
    scripts = record["scripts"]
    names = {script["name"] for script in scripts}
    errors: list[str] = []

    common = shipped_packages(config, common_only=True)
    for script in scripts:
        if not any(package in common for package in script["providers"]):
            errors.append(
                f"{script['name']}: no declared provider is in the shared common "
                f"package lists (declared: {', '.join(script['providers'])})"
            )

    fonts = sorted(package for package in common if package.startswith("fonts-"))
    declared = {package for script in scripts for package in script["providers"]}
    not_required = {row["package"]: row for row in record.get("not_required", [])}
    for package in fonts:
        if package not in declared and package not in not_required:
            errors.append(
                f"{package} is shipped in the common base but is neither a script "
                "provider nor in not_required"
            )
    for package, row in sorted(not_required.items()):
        if package not in fonts:
            errors.append(
                f"not_required package {package} is not shipped in the common base "
                f"({row['reason']})"
            )

    default_locale = defaults_locale(defaults)
    locale_scripts = {entry["locale"]: entry["scripts"] for entry in record["locales"]}
    if default_locale not in locale_scripts:
        errors.append(
            f"locale defaults carry {default_locale} but the font record declares "
            f"{', '.join(sorted(locale_scripts))}; add a locale mapping or fix the default"
        )
    for locale, used in sorted(locale_scripts.items()):
        for name in used:
            if name not in names:
                errors.append(f"{locale}: unknown script {name}")

    files = corpus_files(record, repo)
    result = scan(files, repo, scripts)
    for gap in result["gaps"]:
        errors.append(
            f"{gap['file']}:{gap['line']}: {gap['codepoint']} {gap['name']} has no "
            "declared font block; add a block with a shipped provider or remove the "
            "character"
        )
    for script in scripts:
        if result["per_script"].get(script["name"], 0) == 0:
            errors.append(
                f"{script['name']}: declared script has no characters in the corpus; "
                "remove it or add a covered sample"
            )
        for character in script["sample"]:
            codepoint = ord(character)
            if codepoint < 128:
                continue
            if _script_for(codepoint, [script]) is None:
                errors.append(
                    f"{script['name']}: sample character U+{codepoint:04X} is outside "
                    "its own blocks"
                )

    return {
        "errors": errors,
        "files": len(files),
        "occurrences": result["occurrences"],
        "distinct": len(result["distinct"]),
        "scripts": len(scripts),
        "providers": sorted(declared),
        "fonts": fonts,
        "per_script": dict(result["per_script"]),
        "default_locale": default_locale,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Check lesson-sample font coverage against the shipped package lists."
    )
    parser.add_argument("--record", type=Path, default=RECORD)
    parser.add_argument("--config", type=Path, default=CONFIG)
    parser.add_argument("--repo", type=Path, default=REPO)
    parser.add_argument("--defaults", type=Path, default=DEFAULTS)
    parser.add_argument(
        "--report", action="store_true", help="print the measured coverage report"
    )
    args = parser.parse_args(argv)

    try:
        result = check(args.record, args.config, args.repo, args.defaults)
    except CoverageError as error:
        print(f"font coverage: cannot check ({error})", file=sys.stderr)
        return 2

    if result["errors"]:
        print(f"font coverage FAIL ({len(result['errors'])} problem(s))")
        for error in result["errors"][:40]:
            print(f"  - {error}")
        if len(result["errors"]) > 40:
            print(f"  ... and {len(result['errors']) - 40} more")
        return 1

    per_script = ", ".join(
        f"{name} {count}" for name, count in sorted(result["per_script"].items())
    )
    print(
        "font coverage: ok "
        f"({result['files']} lesson files; {result['distinct']} distinct non-ASCII "
        f"characters; {result['occurrences']} occurrences; {result['scripts']} scripts "
        f"[{per_script}]; {len(result['providers'])} providers; "
        f"default locale {result['default_locale']})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
