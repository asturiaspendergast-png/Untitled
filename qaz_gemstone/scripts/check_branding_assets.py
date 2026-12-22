#!/usr/bin/env python3
"""
QAZ GEMSTONE Automated Branding & Asset Provenance Linter (Roadmap 114, 115, 116, 117, 119).
Scans UI strings, app metadata, and Kotlin string literals for blocked third-party reference
terms, verifies every distributed res/ asset has a documented entry in ASSET_PROVENANCE_REGISTER.md,
and confirms required open-source/model notices remain intact in THIRD_PARTY_NOTICES.md.
"""

from __future__ import annotations

import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent

BLOCKED_UI_STRING_PATTERNS = [
    re.compile(r'"[^"]*\bPS Vita\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bVita Holo Coin\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bVita Folder\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bVita coin\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bWinamp\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bVLC\b[^"]*"', re.IGNORECASE),
    re.compile(r'"[^"]*\bWindows-style\b[^"]*"', re.IGNORECASE),
]

# Explicit narrow allowlist for internal legacy spec identifier asserted by historical Phase 69 test
ALLOWLISTED_FILE_LINES = {
    ("app/src/main/java/com/example/qaz/model/QazNebulaGlassSpec.kt", "QAZ Nebula Glass / Vita Holo Bubble Deck"),
}

REQUIRED_NOTICES = [
    "ggml-org/llama.cpp",
    "HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
    "tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF",
    "microsoft/Phi-3-mini-4k-instruct-gguf",
    "Inter",
    "JetBrains Mono",
    "Space Grotesk",
]


def main() -> int:
    errors: list[str] = []

    term_reg = ROOT / "docs" / "QAZ_TERMINOLOGY_REGISTRY.md"
    prov_reg = ROOT / "docs" / "ASSET_PROVENANCE_REGISTER.md"
    notices = ROOT / "THIRD_PARTY_NOTICES.md"

    for req in (term_reg, prov_reg, notices):
        if not req.is_file():
            errors.append(f"Missing required provenance/terminology file: {req.relative_to(ROOT)}")

    if errors:
        for e in errors:
            print(f"[BRAND-LINT FAIL] {e}")
        return 1

    # 1. Verify required open-source & model attributions remain intact in THIRD_PARTY_NOTICES.md
    notices_text = notices.read_text(encoding="utf-8")
    for item in REQUIRED_NOTICES:
        if item not in notices_text:
            errors.append(f"THIRD_PARTY_NOTICES.md:1: Missing required attribution notice for '{item}'")

    # 2. Scan metadata.json, strings.xml, and Kotlin UI source files for blocked reference brand labels
    scan_files: list[pathlib.Path] = []
    for p in (ROOT / "metadata.json", ROOT / "app/src/main/res/values/strings.xml"):
        if p.is_file():
            scan_files.append(p)
    java_root = ROOT / "app/src/main/java"
    if java_root.is_dir():
        scan_files.extend(sorted(java_root.rglob("*.kt")))

    for path in scan_files:
        rel = path.relative_to(ROOT).as_posix()
        lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
        in_block_comment = False
        for idx, line in enumerate(lines, start=1):
            stripped = line.strip()
            if stripped.startswith("/*"):
                in_block_comment = True
            if in_block_comment:
                if "*/" in stripped:
                    in_block_comment = False
                continue
            if stripped.startswith("//") or stripped.startswith("*"):
                continue
            if any(rel == allow_rel and allow_sub in line for allow_rel, allow_sub in ALLOWLISTED_FILE_LINES):
                continue
            for pat in BLOCKED_UI_STRING_PATTERNS:
                m = pat.search(line)
                if m:
                    errors.append(f"{rel}:{idx}: Unapproved third-party brand term in string literal: {m.group(0)}")

    # 3. Verify every distributed drawable, mipmap, and font asset in app/src/main/res is registered
    prov_text = prov_reg.read_text(encoding="utf-8")
    res_root = ROOT / "app/src/main/res"
    asset_count = 0
    if res_root.is_dir():
        for folder in sorted(res_root.iterdir()):
            if not folder.is_dir():
                continue
            if not (folder.name.startswith("drawable") or folder.name.startswith("mipmap") or folder.name.startswith("font")):
                continue
            for asset in sorted(folder.iterdir()):
                if not asset.is_file():
                    continue
                asset_count += 1
                rel_res = f"{folder.name}/{asset.name}"
                if rel_res not in prov_text and asset.name not in prov_text:
                    errors.append(
                        f"app/src/main/res/{rel_res}:1: Asset missing from docs/ASSET_PROVENANCE_REGISTER.md"
                    )

    if errors:
        for e in errors:
            print(f"[BRAND-LINT FAIL] {e}")
        return 1

    print(
        f"[PASS] Branding & asset provenance lint clean ({len(scan_files)} source/metadata files scanned, "
        f"{asset_count} res/ assets verified, {len(REQUIRED_NOTICES)} third-party notices intact)."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
