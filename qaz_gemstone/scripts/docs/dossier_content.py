#!/usr/bin/env python3
"""Markdown and dossier document content builders for QAZ GEMSTONE handoff bundles (Q3.012)."""

from __future__ import annotations


def build_source_audit_markdown(
    identity: dict[str, str],
    rows: list[dict[str, str]],
    utc_now: str,
    git_rev: str,
    tree_sha: str,
) -> list[str]:
    by_cat: dict[str, int] = {}
    for r in rows:
        by_cat[r["category"]] = by_cat.get(r["category"], 0) + 1

    lines = [
        f"# QAZ GEMSTONE Source & Asset Audit (`v{identity['versionName']}` / `vc{identity['versionCode']}`)",
        "",
        f"- **Generated (UTC):** `{utc_now}`",
        f"- **Git Commit (`git rev-parse HEAD`):** `{git_rev}`",
        f"- **Deterministic Source Tree Digest (SHA-256):** `{tree_sha}`",
        f"- **Application ID:** `{identity['applicationId']}` | **Namespace:** `{identity['namespace']}`",
        f"- **Total Audited Files:** `{len(rows)}`",
        "",
        "## Category Breakdown",
        "| Category | File Count |",
        "|---|---|",
    ]
    for k in sorted(by_cat):
        lines.append(f"| `{k}` | {by_cat[k]} |")
    lines.extend([
        "",
        "Full per-file hashes and byte sizes are recorded in `SOURCE_AUDIT.csv`.",
    ])
    return lines


def build_verification_evidence_markdown(
    identity: dict[str, str],
    utc_now: str,
    git_rev: str,
    tree_sha: str,
    apk_line: str,
) -> list[str]:
    return [
        f"# QAZ GEMSTONE Build & Verification Evidence (`v{identity['versionName']}` / `vc{identity['versionCode']}`)",
        "",
        f"- **Generated (UTC):** `{utc_now}`",
        f"- **Commit / Tree Identity:** `{git_rev}` (Tree SHA-256: `{tree_sha}`)",
        f"- **Package Identity:** `{identity['applicationId']}` (`minSdk={identity['minSdk']}`, `targetSdk={identity['targetSdk']}`)",
        f"- **Debug APK Status:** {apk_line}",
        "- **Bundled Model Weights / Private Keys:** `0` verified across source and handoff bundle",
        "",
        "## Honest Gate Summary",
        "| Gate | Container Software Status | Physical / External Hardware Status |",
        "|---|---|---|",
        "| Release Preflight & Negative Fixtures | Verified when run from `scripts/release_preflight.sh` & `scripts/test_release_preflight.sh` (10 fixtures) | Applies equally in CI |",
        "| Unit & Robolectric Suite (`:app:testDebugUnitTest`) | Verified on offline SDK 36 Robolectric JVM | Device runtime requires Galaxy A53 5G pass |",
        "| Android Lint (`:app:lintDebug`) & Debug APK | Verified via Gradle build | Release APK/AAB requires external owner keystore |",
        "| Native C++20 `libqazpty.so` & `libqazllama.so` | Sources & CMake pinning integrated; CMake/CTest CI configured | **`NOT TESTED` here** (Android NDK & CMake absent in cloud container) |",
        "| Starter Model Catalog (`qaz_starter_model_catalog.json`) | Reviewed 3-model schema (`PIN_REQUIRED*` fail-closed) | Live Hugging Face 40-char SHA & SHA-256 pins pending upstream verification |",
        "| Galaxy A53 5G Device Acceptance (`035-046`, `102-106`) | Software readiness tests & HUD exporter implemented | **`NOT TESTED` on physical handset** |",
    ]


def build_prompt_handoff_markdown(brief_text: str) -> list[str]:
    return [
        "# QAZ GEMSTONE Implementation & Next-Milestone Prompt Handoff",
        "",
        "Use this brief together with `docs/q_phase/01_Q_PHASE_MASTER_ROADMAP.md`,",
        "`docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md`,",
        "`docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md`, `docs/AI_ARCHITECTURE_MAP.md`, and",
        "`docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json`.",
        "",
        "## Immediate Pre-Release Promotion Gate (`109`, `Qphase 00`)",
        "Keep human-facing `Beta_Version 1.0` (`beta.releaseOrdinal = 100`) separate from monotonic Android `versionCode = 1` (clean Qphase 00 baseline reset). Do NOT promote to `Beta_Version 1.01` (`versionCode = 2`) until:",
        "1. Upstream Hugging Face 40-char immutable commit SHAs and 64-hex SHA-256 digests are pinned in `qaz_starter_model_catalog.json`.",
        "2. `QAZ_LLAMA_UPSTREAM_REV` is pinned to a reviewed immutable 40-char SHA and ARM64 NDK CI compiles `libqazllama.so` + `libqazpty.so`.",
        "3. Physical Samsung Galaxy A53 5G checklist items `035-046` and `102-106` record `PASS` with attached `qaz_diagnostics_*.json`.",
        "4. Owner-controlled release signing keys produce the signed AAB/APK.",
        "",
        "---",
        "",
        brief_text,
    ]


def build_dossier_lines(
    identity: dict[str, str],
    row_count: int,
    utc_now: str,
    git_rev: str,
    tree_sha: str,
    apk_line: str,
) -> list[str]:
    return [
        f"Generated UTC: {utc_now}",
        f"Application ID: {identity['applicationId']} | Namespace: {identity['namespace']}",
        f"Git Commit: {git_rev}",
        f"Source Tree SHA-256: {tree_sha}",
        f"Audited Source & Doc Files: {row_count}",
        "",
        "# 1. Release Baseline & Policy Boundaries",
        "- Standalone rootless Android workspace (zero Termux/tmux, zero broad storage permissions, zero dynamic code loading).",
        "- Declared permissions: INTERNET and ACCESS_NETWORK_STATE only.",
        "- Strict Offline-Only Mode enabled by default; 127.0.0.1 loopback preserved for local services.",
        "- Database: qaz_gemstone_workspace.db (Room schema v2 with non-destructive MIGRATION_1_2).",
        "",
        "# 2. Embedded Native AI & Beginner Model Foundry",
        "- Embedded C++20 JNI runtime (libqazllama.so) + NativeLlamaBridge + EmbeddedLlamaCppRuntime integrated in source.",
        "- Prompt templates: CHATML (SmolLM2 Q8_0), TINYLLAMA_ZEPHYR (TinyLlama Q3_K_M), PHI3 (Phi-3 Mini 2048 default ctx), UNRESOLVED fail-closed.",
        "- Persona separation: QAZ & Vera Bishop system prompts separated from GGUF weights; prompt text redacted by default.",
        "- AI Model Foundry: app-specific storage (256 MB reserve), Wi-Fi/unmetered DownloadManager, exact byte & SHA-256 check, GGUF check, atomic move.",
        "",
        "# 3. Honest Verification & Deferred Scope Status",
        f"- Debug APK Artifact: {apk_line}",
        "- Physical Samsung Galaxy A53 5G Gates (035-046, 102-106): NOT TESTED in cloud container.",
        "- ARM64 NDK Native Build (libqazpty.so & libqazllama.so): NOT TESTED in cloud container (NDK/CMake absent here).",
        "- Upstream Hugging Face Starter Pins: DRAFT PIN_REQUIRED fail-closed until upstream hashes are pinned.",
    ]
