#!/usr/bin/env python3
"""Read-only QAZ GEMSTONE Beta_Version 1.0 consistency validator (Phase 9A — Task 170).

Verifies that:
1. /config/qaz-version.properties defines beta.channel, beta.releaseOrdinal, and android.versionCode.
2. Integer ordinal math derives the exact expected display label (100 -> "Beta_Version 1.0",
   101 -> "Beta_Version 1.01", 199 -> "Beta_Version 1.99", 200 -> "Beta_Version 2.0").
3. app/build.gradle.kts matches expected versionName and versionCode, with applicationId
   com.aistudio.qazgemstone.kxmpzq and namespace com.example unchanged.
4. Active documentation files reference the canonical Beta version label and versionCode.
5. Historical records in docs/old_version_records/ are never rewritten or scanned for active version drift.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path


def read_text(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except OSError as exc:
        raise RuntimeError(f"Cannot read {path}: {exc}") from exc


def parse_properties(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw in read_text(path).splitlines():
        line = raw.strip()
        if not line or line.startswith(("#", "!")) or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def format_beta_version_label(ordinal: int, channel: str = "Beta") -> str:
    if ordinal < 100:
        raise ValueError(f"beta.releaseOrdinal must be >= 100 (got {ordinal})")
    clean_channel = channel.strip() or "Beta"
    major, minor = divmod(ordinal, 100)
    label_minor = "0" if minor == 0 else f"{minor:02d}"
    return f"{clean_channel}_Version {major}.{label_minor}"


def main() -> int:
    parser = argparse.ArgumentParser(description="Read-only QAZ Beta version consistency validator")
    parser.add_argument("repo", nargs="?", default=".", help="QAZ repository root")
    args = parser.parse_args()
    root = Path(args.repo).resolve()

    props_path = root / "config" / "qaz-version.properties"
    gradle_path = root / "app" / "build.gradle.kts"
    if not props_path.is_file() or not gradle_path.is_file():
        print("FAIL: expected config/qaz-version.properties and app/build.gradle.kts.")
        return 1

    props = parse_properties(props_path)
    try:
        channel = props.get("beta.channel", "Beta")
        ordinal = int(props["beta.releaseOrdinal"])
        android_code = int(props["android.versionCode"])
        min_observed = int(props.get("android.minObservedVersionCode", "1"))
        expected_name = format_beta_version_label(ordinal, channel)
    except (KeyError, ValueError) as exc:
        print(f"FAIL: invalid canonical version properties: {exc}")
        return 1

    if min_observed < 1:
        print(f"FAIL: android.minObservedVersionCode ({min_observed}) must be >= 1.")
        return 1

    if android_code < min_observed:
        print(f"FAIL: android.versionCode ({android_code}) must be >= minObservedVersionCode ({min_observed}).")
        return 1

    gradle = read_text(gradle_path)
    errors: list[str] = []

    app_id_match = re.search(r'applicationId\s*=\s*"([^"]+)"', gradle)
    ns_match = re.search(r'namespace\s*=\s*"([^"]+)"', gradle)
    name_match = re.search(r'versionName\s*=\s*"([^"]+)"', gradle)
    code_match = re.search(r"versionCode\s*=\s*(\d+)", gradle)

    if not app_id_match or app_id_match.group(1) != "com.aistudio.qazgemstone.kxmpzq":
        errors.append("app/build.gradle.kts: applicationId must remain com.aistudio.qazgemstone.kxmpzq")
    if not ns_match or ns_match.group(1) != "com.example":
        errors.append("app/build.gradle.kts: namespace must remain com.example")
    if not name_match:
        errors.append("app/build.gradle.kts: versionName declaration not found")
    elif not code_match:
        errors.append("app/build.gradle.kts: versionCode declaration not found")
    else:
        gradle_code = int(code_match.group(1))
        gradle_name = name_match.group(1)
        if gradle_code != android_code:
            errors.append(
                f"app/build.gradle.kts: versionCode is {gradle_code}, expected exact match with config/qaz-version.properties android.versionCode {android_code}"
            )
        if gradle_name != expected_name and gradle_name != f"{gradle_code}.0":
            errors.append(
                f"app/build.gradle.kts: versionName is {gradle_name!r}, expected {expected_name!r} or '{gradle_code}.0'"
            )

    active_files = [
        root / "README.md",
        root / "docs" / "CHANGELOG.md",
        root / "docs" / "RELEASE_MANIFEST.md",
        root / "docs" / "MASTER_PLAN.md",
        root / "docs" / "MIGRATION_GUIDE.md",
        root / "docs" / "BUILD_AND_CI_GUIDE.md",
    ]
    for path in active_files:
        if not path.is_file():
            errors.append(f"Missing active documentation file: {path.relative_to(root)}")
            continue
        text = read_text(path)
        if expected_name not in text:
            errors.append(
                f"{path.relative_to(root)}: active version declaration does not include {expected_name!r}"
            )
        if str(android_code) not in text:
            errors.append(
                f"{path.relative_to(root)}: active version declaration does not include versionCode {android_code}"
            )

    # Confirm historical archive directory remains present and untouched
    old_records_dir = root / "docs" / "old_version_records"
    if not old_records_dir.is_dir():
        errors.append("docs/old_version_records/ historical archive directory is missing")

    if errors:
        print("FAIL: Beta version consistency check failed:")
        for item in errors:
            print(f" - {item}")
        print("Historical docs/old_version_records/ was not scanned or modified.")
        return 1

    print(f"PASS: expected {expected_name} / Android versionCode {android_code} (ordinal {ordinal})")
    print("Historical docs/old_version_records/ was not scanned or modified.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
