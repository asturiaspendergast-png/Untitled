#!/usr/bin/env python3
"""Prove the staged payload ships coherent locale, timezone and keyboard defaults.

Every value is declared twice: once in ``config/locale-defaults.json`` (the
decision) and once in the files the image actually carries. The check fails when
a file is missing, when the carriers disagree with each other or the decision,
when the locale is malformed or its codeset is not generated, when the zone is
not a real IANA zone with a zone file, or when the keymap is unnamed.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import zoneinfo
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
DEFAULTS = LINUX / "config" / "locale-defaults.json"
SUPPORTED_LOCALES = Path("/usr/share/i18n/SUPPORTED")
LOCALE_RE = re.compile(
    r"^(?P<language>[a-z]{2,3})(?:_(?P<territory>[A-Z]{2}))?"
    r"(?:\.(?P<codeset>[A-Za-z0-9_-]+))?(?:@(?P<modifier>[a-z]+))?$"
)
NAME_RE = re.compile(r"^[a-z0-9]+$")
CODESETS = ("UTF-8", "ISO-8859-1", "ISO-8859-15", "ISO-8859-2", "KOI8-R")

CARRIERS = (
    ("etc/locale.gen", "locale.gen"),
    ("etc/default/locale", "default/locale"),
    ("etc/locale.conf", "locale.conf"),
    ("etc/timezone", "timezone"),
    ("etc/localtime", "localtime"),
    ("etc/default/keyboard", "default/keyboard"),
    ("etc/vconsole.conf", "vconsole.conf"),
)


def shell_values(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, raw = line.partition("=")
        values[key.strip()] = raw.strip().strip('"').strip("'")
    return values


def generated_locales(path: Path) -> list[tuple[str, str]]:
    rows: list[tuple[str, str]] = []
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        fields = line.split()
        if len(fields) >= 2:
            rows.append((fields[0], fields[1]))
    return rows


def zone_file(zone: str) -> Path | None:
    for root in zoneinfo.TZPATH:
        candidate = Path(root) / zone
        if candidate.is_file():
            return candidate
    return None


def _decision(defaults_path: Path) -> tuple[dict, list[str]]:
    errors: list[str] = []
    try:
        decision = json.loads(defaults_path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        return {}, [f"{defaults_path}: {error}"]
    if decision.get("schema") != 1:
        errors.append(f"{defaults_path}: schema must be 1")
    for name in ("locale", "timezone", "keymap", "keyboard_model"):
        value = decision.get(name)
        if not isinstance(value, str) or not value.strip():
            errors.append(f"{defaults_path}: {name} must be a non-empty string")
    for name in ("reason", "provenance"):
        value = decision.get(name)
        if not isinstance(value, str) or not value.strip():
            errors.append(f"{defaults_path}: {name} must record why this default was chosen")
    return decision, errors


def validate(stage: Path, defaults_path: Path = DEFAULTS) -> list[str]:
    errors: list[str] = []
    if not stage.is_dir():
        return [f"{stage}: no staged payload directory"]
    decision, decision_errors = _decision(defaults_path)
    errors.extend(decision_errors)
    etc = stage / "etc"

    for relative, _ in CARRIERS:
        path = stage / relative
        if relative.endswith("localtime"):
            if not path.is_symlink():
                errors.append(f"{path}: must be a symlink to the zone file")
        elif not path.is_file():
            errors.append(f"{path}: missing {relative}")
    if errors and not decision:
        return errors

    locale = decision.get("locale", "")
    zone = decision.get("timezone", "")
    keymap = decision.get("keymap", "")
    model = decision.get("keyboard_model", "")

    match = LOCALE_RE.fullmatch(locale) if isinstance(locale, str) else None
    codeset = match.group("codeset") if match else None
    if not match:
        errors.append(f"{defaults_path}: locale {locale!r} is not a well-formed POSIX locale")
    elif not codeset:
        errors.append(f"{defaults_path}: locale {locale!r} declares no codeset")
    elif codeset not in CODESETS:
        errors.append(
            f"{defaults_path}: locale codeset {codeset!r} is not one of {', '.join(CODESETS)}"
        )

    gen_path = etc / "locale.gen"
    if gen_path.is_file():
        rows = generated_locales(gen_path)
        matches = [row for row in rows if row[0] == locale]
        if not matches:
            errors.append(f"{gen_path}: no uncommented entry generates {locale}")
        if len(matches) > 1:
            errors.append(f"{gen_path}: {locale} is generated more than once")
        for name, charset in matches:
            if codeset and charset != codeset:
                errors.append(
                    f"{gen_path}: {name} is generated with {charset}, not the declared {codeset}"
                )

    for relative in ("etc/default/locale", "etc/locale.conf"):
        path = stage / relative
        if not path.is_file():
            continue
        values = shell_values(path)
        lang = values.get("LANG")
        if not lang:
            errors.append(f"{path}: LANG is not set")
        elif lang != locale:
            errors.append(f"{path}: LANG={lang} does not match the decision {locale}")
        override = values.get("LC_ALL")
        if override and override != locale:
            errors.append(f"{path}: LC_ALL={override} overrides the decision {locale}")

    if SUPPORTED_LOCALES.is_file() and match and codeset:
        rows = SUPPORTED_LOCALES.read_text(encoding="utf-8", errors="replace").splitlines()
        if f"{locale} {codeset}" not in {line.strip() for line in rows}:
            errors.append(
                f"{SUPPORTED_LOCALES}: {locale} {codeset} is not an upstream glibc locale"
            )

    tz_path = etc / "timezone"
    if tz_path.is_file():
        declared = tz_path.read_text(encoding="utf-8").strip()
        if not declared:
            errors.append(f"{tz_path}: no time zone declared")
        elif declared != zone:
            errors.append(f"{tz_path}: {declared} does not match the decision {zone}")

    link = etc / "localtime"
    if link.is_symlink():
        target = os.readlink(link)
        expected = f"/usr/share/zoneinfo/{zone}"
        if target != expected:
            errors.append(f"{link}: points at {target}, not {expected}")

    if isinstance(zone, str) and zone:
        if zone.startswith("/") or ".." in zone.split("/"):
            errors.append(f"{defaults_path}: time zone {zone!r} is not a relative zone name")
        elif not any(Path(root).is_dir() for root in zoneinfo.TZPATH):
            errors.append("no tz database on this host; install tzdata to verify the zone")
        else:
            try:
                zoneinfo.ZoneInfo(zone)
            except (zoneinfo.ZoneInfoNotFoundError, ValueError):
                errors.append(f"{defaults_path}: unknown time zone {zone!r}")
            else:
                if zone_file(zone) is None:
                    errors.append(f"no zone file for {zone} under {zoneinfo.TZPATH}")

    if isinstance(keymap, str) and not NAME_RE.fullmatch(keymap):
        errors.append(f"{defaults_path}: keymap {keymap!r} is not a single layout name")
    if isinstance(model, str) and not NAME_RE.fullmatch(model):
        errors.append(f"{defaults_path}: keyboard model {model!r} is not a model name")

    keyboard = stage / "etc/default/keyboard"
    if keyboard.is_file():
        values = shell_values(keyboard)
        layout = values.get("XKBLAYOUT")
        if not layout:
            errors.append(f"{keyboard}: XKBLAYOUT is not set")
        elif layout != keymap:
            errors.append(f"{keyboard}: XKBLAYOUT={layout} does not match the decision {keymap}")
        declared_model = values.get("XKBMODEL")
        if not declared_model:
            errors.append(f"{keyboard}: XKBMODEL is not set")
        elif declared_model != model:
            errors.append(
                f"{keyboard}: XKBMODEL={declared_model} does not match the decision {model}"
            )
        if values.get("XKBVARIANT"):
            errors.append(f"{keyboard}: XKBVARIANT={values['XKBVARIANT']} is not in the decision")

    vconsole = stage / "etc/vconsole.conf"
    if vconsole.is_file():
        values = shell_values(vconsole)
        console = values.get("KEYMAP")
        if not console:
            errors.append(f"{vconsole}: KEYMAP is not set")
        elif console != keymap:
            errors.append(f"{vconsole}: KEYMAP={console} does not match the decision {keymap}")

    return errors


def report(stage: Path) -> int:
    """Print the values the staged files actually carry."""
    print("locale defaults (staged):")
    for relative, label in CARRIERS:
        path = stage / relative
        if relative.endswith("localtime") and path.is_symlink():
            print(f"  {label:<18}-> {os.readlink(path)}")
        elif path.is_file():
            text = " ".join(
                line.strip()
                for line in path.read_text(encoding="utf-8").splitlines()
                if line.strip() and not line.strip().startswith("#")
            )
            print(f"  {label:<18}{text}")
        else:
            print(f"  {label:<18}MISSING")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--stage",
        default="build/gnome/config/includes.chroot",
        help="staged includes.chroot directory (default: GNOME stage)",
    )
    parser.add_argument(
        "--defaults",
        default=str(DEFAULTS),
        help="decision JSON (default: config/locale-defaults.json)",
    )
    parser.add_argument("--report", action="store_true", help="print the staged values")
    arguments = parser.parse_args()

    stage = Path(arguments.stage).resolve()
    if not (stage / "etc").is_dir():
        print(f"locale defaults: no staged payload at {stage}; run make stage-gnome", file=sys.stderr)
        return 2
    if arguments.report:
        return report(stage)

    errors = validate(stage, Path(arguments.defaults))
    if errors:
        print(f"locale defaults FAIL ({len(errors)} problem(s))", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1

    decision = json.loads(Path(arguments.defaults).read_text(encoding="utf-8"))
    print(
        f"locale defaults: ok ({decision['locale']}; {decision['timezone']} -> "
        f"/usr/share/zoneinfo/{decision['timezone']}; {decision['keymap']} on "
        f"{decision['keyboard_model']}; {len(CARRIERS)} files agree)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
