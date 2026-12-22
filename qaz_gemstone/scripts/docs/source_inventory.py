#!/usr/bin/env python3
"""Source tree inventory, SHA-256 hashing, and Gradle identity parser (Q3.012)."""

from __future__ import annotations

import hashlib
from pathlib import Path
import re
import subprocess


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def parse_gradle_identity(app_gradle: Path) -> dict[str, str]:
    txt = app_gradle.read_text(encoding="utf-8")
    app_id = re.search(r'^\s*applicationId\s*=\s*"([^"]+)"', txt, re.M)
    ns = re.search(r'^\s*namespace\s*=\s*"([^"]+)"', txt, re.M)
    vc = re.search(r'^\s*versionCode\s*=\s*(\d+)', txt, re.M)
    vn = re.search(r'^\s*versionName\s*=\s*"([^"]+)"', txt, re.M)
    min_sdk = re.search(r'^\s*minSdk\s*=\s*(\d+)', txt, re.M)
    target_sdk = re.search(r'^\s*targetSdk\s*=\s*(\d+)', txt, re.M)
    return {
        "applicationId": app_id.group(1) if app_id else "unknown",
        "namespace": ns.group(1) if ns else "unknown",
        "versionCode": vc.group(1) if vc else "?",
        "versionName": vn.group(1) if vn else "?",
        "minSdk": min_sdk.group(1) if min_sdk else "?",
        "targetSdk": target_sdk.group(1) if target_sdk else "?",
    }


def collect_source_audit(root: Path) -> list[dict[str, str]]:
    include_roots = [
        ("app/src", "app_source"),
        ("docs", "documentation"),
        ("scripts", "tooling"),
        (".github/workflows", "ci_workflow"),
    ]
    top_files = [
        ("README.md", "documentation"),
        ("THIRD_PARTY_NOTICES.md", "legal_notices"),
        ("metadata.json", "platform_metadata"),
        ("settings.gradle.kts", "gradle_build"),
        ("build.gradle.kts", "gradle_build"),
        ("app/build.gradle.kts", "gradle_build"),
        ("app/proguard-rules.pro", "proguard"),
        ("gradle/libs.versions.toml", "version_catalog"),
        (".gitignore", "git_policy"),
    ]

    rows: list[dict[str, str]] = []
    seen: set[str] = set()

    for rel_str, cat in top_files:
        p = root / rel_str
        if p.is_file():
            seen.add(rel_str)
            rows.append({
                "path": rel_str,
                "category": cat,
                "bytes": str(p.stat().st_size),
                "sha256": sha256_file(p),
            })

    for base_rel, cat in include_roots:
        base_dir = root / base_rel
        if not base_dir.is_dir():
            continue
        for p in sorted(base_dir.rglob("*")):
            if not p.is_file() or "__pycache__" in p.parts:
                continue
            rel = p.relative_to(root).as_posix()
            if rel in seen:
                continue
            if rel.startswith("docs/old_version_records/"):
                effective_cat = "historical_archive"
            elif "/src/test/" in rel or "/src/androidTest/" in rel:
                effective_cat = "automated_tests"
            elif "/src/main/cpp/" in rel:
                effective_cat = "native_cpp_cmake"
            elif "/src/main/res/" in rel:
                effective_cat = "android_resources"
            elif "/src/main/assets/" in rel:
                effective_cat = "android_assets"
            else:
                effective_cat = cat
            seen.add(rel)
            rows.append({
                "path": rel,
                "category": effective_cat,
                "bytes": str(p.stat().st_size),
                "sha256": sha256_file(p),
            })

    rows.sort(key=lambda r: r["path"])
    return rows


def compute_tree_fingerprint(rows: list[dict[str, str]]) -> str:
    h = hashlib.sha256()
    for r in rows:
        h.update(f"{r['path']}:{r['sha256']}\n".encode("utf-8"))
    return h.hexdigest()


def detect_git_commit(root: Path) -> str:
    try:
        res = subprocess.run(
            ["git", "rev-parse", "HEAD"],
            cwd=root,
            capture_output=True,
            text=True,
            timeout=5,
        )
        if res.returncode == 0 and res.stdout.strip():
            return res.stdout.strip()
    except (OSError, subprocess.SubprocessError):
        pass
    return "NO_GIT_REPO_IN_CONTAINER"
