#!/usr/bin/env python3
"""
QAZ GEMSTONE Remaster v2.0 — Phase 5 (RV2.05):
Deterministic Manifest-Driven Rehydration Tool for `persona/vera_bishop`.

Rules (Remaster Spec §6.1 & §17.5):
  - Manifest is the single source of truth (never guess module names from filename prefixes).
  - Never mutate the source assets directory in place.
  - Preserve original SHA-256 source hashes into a versioned rehydration receipt.
  - Explicitly report missing entries, duplicate collisions, hash mismatches, and unreferenced files.
  - Verify restored package imports via importlib without fabricating missing external assets.
"""

from __future__ import annotations

import argparse
import hashlib
import importlib
import json
import shutil
import sys
import tempfile
from pathlib import Path
from typing import Any


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def rehydrate_from_manifest(
    manifest_path: Path,
    source_dir: Path,
    output_dir: Path,
) -> dict[str, Any]:
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    modules: list[dict[str, Any]] = manifest.get("modules", [])

    output_dir.mkdir(parents=True, exist_ok=True)
    source_files = {p.name: p for p in source_dir.iterdir() if p.is_file()}

    seen_targets: set[str] = set()
    used_sources: set[str] = set()
    rehydrated: list[dict[str, Any]] = []
    missing: list[dict[str, Any]] = []
    duplicate_collisions: list[dict[str, Any]] = []
    hash_mismatches: list[dict[str, Any]] = []

    for entry in modules:
        dotted = entry["dotted_module"]
        source_name = entry["source_asset"]
        expected_sha = entry.get("sha256")

        if dotted in seen_targets:
            duplicate_collisions.append({"dotted_module": dotted, "source_asset": source_name})
            continue
        seen_targets.add(dotted)

        src = source_files.get(source_name)
        if src is None:
            missing.append({"dotted_module": dotted, "source_asset": source_name})
            continue

        used_sources.add(source_name)
        actual_sha = sha256_file(src)
        if expected_sha and actual_sha != expected_sha:
            hash_mismatches.append(
                {
                    "dotted_module": dotted,
                    "source_asset": source_name,
                    "expected_sha256": expected_sha,
                    "actual_sha256": actual_sha,
                }
            )
            continue

        rel_parts = dotted.split(".")
        target_py = output_dir.joinpath(*rel_parts).with_suffix(".py")
        target_py.parent.mkdir(parents=True, exist_ok=True)

        # Ensure every ancestor package inside output_dir has an __init__.py
        cursor = output_dir
        for pkg in rel_parts[:-1]:
            cursor = cursor / pkg
            cursor.mkdir(parents=True, exist_ok=True)
            init_file = cursor / "__init__.py"
            if not init_file.exists():
                init_file.write_text("# Auto-generated package marker by QAZ rehydrate_vera_bishop.py\n", encoding="utf-8")

        shutil.copy2(src, target_py)
        rehydrated.append(
            {
                "dotted_module": dotted,
                "source_asset": source_name,
                "restored_path": str(target_py.relative_to(output_dir).as_posix()),
                "sha256": actual_sha,
            }
        )

    unreferenced = sorted(name for name in source_files if name not in used_sources)

    # Verify importability of every rehydrated module in an isolated sys.path scope
    import_results: dict[str, str] = {}
    sys.path.insert(0, str(output_dir))
    try:
        for item in rehydrated:
            mod_name = item["dotted_module"]
            try:
                importlib.invalidate_caches()
                importlib.import_module(mod_name)
                import_results[mod_name] = "OK"
            except Exception as exc:  # pragma: no cover
                import_results[mod_name] = f"ERROR: {exc}"
    finally:
        if sys.path and sys.path[0] == str(output_dir):
            sys.path.pop(0)

    receipt = {
        "schema": "qaz-vera-rehydration-receipt-v1",
        "manifest_driven_only": True,
        "source_archive_mutated": False,
        "declared_modules": len(modules),
        "rehydrated_count": len(rehydrated),
        "missing_count": len(missing),
        "duplicate_collisions_count": len(duplicate_collisions),
        "hash_mismatches_count": len(hash_mismatches),
        "unreferenced_files_count": len(unreferenced),
        "rehydrated": rehydrated,
        "missing": missing,
        "duplicate_collisions": duplicate_collisions,
        "hash_mismatches": hash_mismatches,
        "unreferenced": unreferenced,
        "import_results": import_results,
    }
    (output_dir / "rehydration_receipt.json").write_text(json.dumps(receipt, indent=2), encoding="utf-8")
    return receipt


def run_self_test() -> int:
    with tempfile.TemporaryDirectory(prefix="qaz_vera_rehydrate_test_") as tmp:
        root = Path(tmp)
        src = root / "hashed_archive"
        out = root / "restored_tree"
        src.mkdir()

        rig_file = src / "rig_a36875e9.py"
        rig_file.write_text("BONE_COUNT = 39\n", encoding="utf-8")
        face_file = src / "face_f2520031.py"
        face_file.write_text("FACS_ACTION_UNITS = 17\nFACIAL_CHANNELS = 7\n", encoding="utf-8")
        orphan_file = src / "orphan_unreferenced_0001.py"
        orphan_file.write_text("ORPHAN = True\n", encoding="utf-8")

        manifest_data = {
            "schema": "qaz-vera-manifest-v1",
            "modules": [
                {
                    "dotted_module": "vera_fixture.limbs.rig",
                    "source_asset": "rig_a36875e9.py",
                    "sha256": sha256_file(rig_file),
                },
                {
                    "dotted_module": "vera_fixture.branches.expression.face",
                    "source_asset": "face_f2520031.py",
                    "sha256": sha256_file(face_file),
                },
                {
                    "dotted_module": "vera_fixture.limbs.rig",
                    "source_asset": "rig_duplicate.py",
                },
                {
                    "dotted_module": "vera_fixture.root.missing_upstream",
                    "source_asset": "missing_99999999.py",
                },
            ],
        }
        manifest_path = root / "manifest.json"
        manifest_path.write_text(json.dumps(manifest_data, indent=2), encoding="utf-8")

        receipt = rehydrate_from_manifest(manifest_path, src, out)
        ok = (
            receipt["rehydrated_count"] == 2
            and receipt["missing_count"] == 1
            and receipt["duplicate_collisions_count"] == 1
            and receipt["unreferenced_files_count"] == 1
            and receipt["hash_mismatches_count"] == 0
            and receipt["import_results"].get("vera_fixture.limbs.rig") == "OK"
            and receipt["import_results"].get("vera_fixture.branches.expression.face") == "OK"
            and rig_file.exists()
        )
        print(json.dumps({"self_test_passed": ok, "receipt": receipt}, indent=2))
        return 0 if ok else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Manifest-driven Vera Bishop package rehydration tool")
    parser.add_argument("--self-test", action="store_true", help="Run hermetic manifest rehydration self-test")
    parser.add_argument("--manifest", type=Path, help="Path to authoritative manifest JSON")
    parser.add_argument("--source-dir", type=Path, help="Read-only flat/hashed assets directory")
    parser.add_argument("--output-dir", type=Path, help="Destination package tree directory")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()
    if not (args.manifest and args.source_dir and args.output_dir):
        parser.error("Provide --self-test or all of --manifest, --source-dir, and --output-dir.")
    receipt = rehydrate_from_manifest(args.manifest, args.source_dir, args.output_dir)
    print(json.dumps(receipt, indent=2))
    return 0 if receipt["hash_mismatches_count"] == 0 else 2


if __name__ == "__main__":
    raise SystemExit(main())
