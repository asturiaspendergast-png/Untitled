#!/usr/bin/env python3
"""Verify the imported Vera skeletal mesh in Unreal Engine 5.

Phase 1, step P1.2. Run inside the editor:

    UnrealEditor ue5/StitchReaperOS.uproject \
      -run=pythonscript \
      -script="ue5/tools/ue_verify_vera_import.py"

It checks what the engine can prove, not what the design hopes:

  * the mesh and skeleton assets exist and are the right types;
  * the skeleton has the 49 contract bones, with no duplicates or extras;
  * every bone's parent matches the source GLB hierarchy, including the
    Shoulder -> Clavicle reparent;
  * the mesh carries no clothing asset and no cloth section;
  * every material slot resolves to a material;
  * LOD count, section count and material slot count are recorded.

Sections and material slots are recorded, not budgeted, in Phase 1: the detail
asset is still 514 parts with 33 materials. The <=12 sections / <=8 materials
merge is Phase 2, so this script warns instead of failing on them.

Exit codes: 0 verified, 1 verification failed, 2 the editor or the GLB is
unavailable.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from pathlib import Path
from typing import Any, Iterable

ROOT = Path(__file__).resolve().parents[2]
TOOLS = Path(__file__).resolve().parent
if str(TOOLS) not in sys.path:
    sys.path.insert(0, str(TOOLS))

try:
    import unreal  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - only runs outside Unreal
    unreal = None

import vera_import_contract as contract  # noqa: E402

DEFAULT_MESH = "/Game/Vera/Characters/SKM_Vera_D49"
DEFAULT_SOURCE = ROOT / "ue5" / "SourceAssets" / "Vera" / "vera_sorceress_detail49.glb"
DEFAULT_REPORT = ROOT / "ue5" / "build" / "vera_import_verify.json"

#: Phase 2 targets. Recorded here so the report states what is still owed.
PHASE2_MAX_SECTIONS = 12
PHASE2_MAX_MATERIALS = 8


def script_argv() -> list[str]:
    """Script arguments only: the editor passes its own flags in sys.argv."""
    if "--" in sys.argv:
        return sys.argv[sys.argv.index("--") + 1:]
    return [] if unreal is not None else sys.argv[1:]


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    argv = script_argv() if argv is None else argv
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mesh", default=DEFAULT_MESH)
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE)
    parser.add_argument("--expect-skeleton", default=None,
                        help="fail if the skeleton is not this asset path")
    parser.add_argument("--report", type=Path, default=DEFAULT_REPORT)
    parser.add_argument("--json", action="store_true", help="print the full report")
    return parser.parse_args(argv)


# --------------------------------------------------------------------- helpers
def _subsystem() -> Any | None:
    try:
        return unreal.get_editor_subsystem(unreal.SkeletalMeshEditorSubsystem)
    except Exception:
        return None


def _first(calls: Iterable[Any]) -> Any:
    """Try equivalent engine bindings; the last error is the useful one."""
    error: Exception | None = None
    for call in calls:
        try:
            return call()
        except Exception as caught:  # noqa: PERF203 - bindings differ by version
            error = caught
    raise RuntimeError(f"no usable engine binding: {type(error).__name__}: {error}")


def _bone_children(mesh: Any, bone_name: str) -> list[str]:
    values = _first([
        lambda: unreal.SkeletalMeshEditorSubsystem.get_bone_children(mesh, bone_name),
        lambda: mesh.get_bone_children(bone_name),
        lambda: _subsystem().get_bone_children(mesh, bone_name),
    ])
    return [str(value) for value in values]


def _bone_parent(mesh: Any, bone_name: str) -> str | None:
    value = _first([
        lambda: unreal.SkeletalMeshEditorSubsystem.get_bone_parent(mesh, bone_name),
        lambda: mesh.get_bone_parent(bone_name),
        lambda: _subsystem().get_bone_parent(mesh, bone_name),
    ])
    text = str(value)
    if text in {"None", "NAME_None", ""}:
        return None
    return text


def _lod_count(mesh: Any) -> int:
    return int(_first([
        lambda: unreal.SkeletalMeshEditorSubsystem.get_lod_count(mesh),
        lambda: _subsystem().get_lod_count(mesh),
    ]))


def _num_sections(mesh: Any, lod: int) -> int:
    # get_num_sections is an instance method on the subsystem, unlike the
    # bone and LOD-count helpers, which are classmethods.
    return int(_first([
        lambda: _subsystem().get_num_sections(mesh, lod),
        lambda: unreal.SkeletalMeshEditorSubsystem.get_num_sections(mesh, lod),
    ]))


def discover_bones(mesh: Any, root: str = "RigRoot") -> tuple[list[str], dict[str, str | None]]:
    """Walk the skeleton from its root; the bone tree names are not readable."""
    names: list[str] = []
    parents: dict[str, str | None] = {}
    queue = [root]
    seen: set[str] = set()
    while queue:
        bone = queue.pop(0)
        if bone in seen:
            continue
        seen.add(bone)
        names.append(bone)
        parents[bone] = _bone_parent(mesh, bone)
        queue.extend(_bone_children(mesh, bone))
        if len(seen) > 512:
            raise RuntimeError("bone walk exceeded 512 bones; the skeleton is not Vera's")
    return names, parents


def summarise_bones(
    expected: Iterable[str],
    actual: Iterable[str],
    expected_parents: dict[str, str | None],
    actual_parents: dict[str, str | None],
) -> dict[str, Any]:
    """Pure comparison, so the bone logic is testable without an engine."""
    expected_list = list(expected)
    actual_list = list(actual)
    expected_set, actual_set = set(expected_list), set(actual_list)
    mismatches = {
        bone: {"expected": expected_parents.get(bone), "actual": actual_parents.get(bone)}
        for bone in sorted(expected_set & actual_set)
        if expected_parents.get(bone) != actual_parents.get(bone)
    }
    return {
        "expected": len(expected_list),
        "actual": len(actual_list),
        "count_matches": len(actual_list) == len(expected_list),
        "missing": sorted(expected_set - actual_set),
        "extra": sorted(actual_set - expected_set),
        "duplicates": sorted({bone for bone in actual_list if actual_list.count(bone) > 1}),
        "parent_mismatches": mismatches,
    }


def _check(identifier: str, ok: bool, detail: str) -> dict[str, Any]:
    return {"id": identifier, "status": "pass" if ok else "fail", "detail": detail}


def verify_asset(
    mesh_path: str,
    source_path: Path,
    expected_skeleton: str | None = None,
) -> dict[str, Any]:
    """Verify one imported Vera mesh. Raises RuntimeError outside the editor."""
    if unreal is None:
        raise RuntimeError("verify_asset requires the Unreal Editor Python environment")

    source_path = source_path if source_path.is_absolute() else ROOT / source_path
    report: dict[str, Any] = {
        "ok": False,
        "mesh_path": mesh_path,
        "skeleton_path": None,
        "source": str(source_path),
        "source_sha256": None,
        "engine": None,
        "bones": 0,
        "bone_names": [],
        "missing": [],
        "extra": [],
        "parent_check": False,
        "parent_mismatches": {},
        "lod_count": 0,
        "sections": {},
        "material_slots": 0,
        "material_slot_names": [],
        "missing_materials": [],
        "clothing_assets": [],
        "cloth_sections": [],
        "phase2": {
            "max_sections": PHASE2_MAX_SECTIONS,
            "max_materials": PHASE2_MAX_MATERIALS,
            "note": "Section and material budgets belong to the Phase 2 merge, not Phase 1.",
        },
        "checks": [],
        "warnings": [],
    }
    checks = report["checks"]

    try:
        report["engine"] = str(unreal.SystemLibrary.get_engine_version())
    except Exception:
        report["engine"] = "unknown"

    if source_path.is_file():
        report["source_sha256"] = hashlib.sha256(source_path.read_bytes()).hexdigest()

    mesh = unreal.EditorAssetLibrary.load_asset(mesh_path)
    checks.append(_check("mesh_exists", mesh is not None, f"load_asset({mesh_path})"))
    if mesh is None:
        return report
    checks.append(_check("mesh_is_skeletal", isinstance(mesh, unreal.SkeletalMesh), type(mesh).__name__))
    if not isinstance(mesh, unreal.SkeletalMesh):
        return report

    skeleton = mesh.get_editor_property("skeleton")
    checks.append(_check("skeleton_assigned", skeleton is not None, "mesh.skeleton"))
    if skeleton is not None:
        report["skeleton_path"] = str(
            unreal.EditorAssetLibrary.get_path_name_for_loaded_asset(skeleton)
        )
    if expected_skeleton:
        matches = report["skeleton_path"] == expected_skeleton
        checks.append(_check("skeleton_path", matches,
                             f"{report['skeleton_path']} expected {expected_skeleton}"))

    # ------------------------------------------------------------------- bones
    try:
        expected = contract.load_contract().bones
    except contract.ContractError as error:
        checks.append(_check("source_contract", False, str(error)))
        return report

    # An FBX has no readable hierarchy in a plain interpreter, so its parents
    # are not compared; the 49 names and the count still are.
    compare_parents = source_path.suffix.lower() == ".glb"
    report["parent_check"] = compare_parents
    if compare_parents:
        try:
            expected_parents = contract.glb_facts(source_path)["bone_parents"]
        except (contract.ContractError, OSError) as error:
            checks.append(_check("source_contract", False, str(error)))
            return report
    else:
        expected_parents = {}
        report["warnings"].append(
            f"{source_path.suffix or 'source'}: parent edges are not compared; only names and count are"
        )

    try:
        actual, actual_parents = discover_bones(mesh)
    except RuntimeError as error:
        checks.append(_check("bone_read", False, str(error)))
        return report
    summary = summarise_bones(
        expected, actual,
        expected_parents if compare_parents else {},
        actual_parents if compare_parents else {},
    )
    report.update({
        "bones": summary["actual"],
        "bone_names": actual,
        "missing": summary["missing"],
        "extra": summary["extra"],
        "parent_mismatches": summary["parent_mismatches"],
    })
    checks.append(_check("bone_count", summary["count_matches"],
                         f"{summary['actual']} bones, expected {summary['expected']}"))
    checks.append(_check(
        "bone_names",
        not summary["missing"] and not summary["extra"] and not summary["duplicates"],
        f"missing={summary['missing']} extra={summary['extra']} duplicates={summary['duplicates']}",
    ))
    if compare_parents:
        checks.append(_check(
            "bone_parents",
            not summary["parent_mismatches"],
            "all parent edges match the GLB" if not summary["parent_mismatches"]
            else json.dumps(summary["parent_mismatches"]),
        ))

    # ---------------------------------------------------------- mesh sections
    lod_error: str | None = None
    try:
        lod_count = _lod_count(mesh)
    except Exception as error:
        lod_count, lod_error = 0, f"get_lod_count failed: {error}"
    report["lod_count"] = lod_count
    checks.append(_check("lod_count", lod_error is None and lod_count >= 1,
                         lod_error or f"{lod_count} LOD(s)"))

    sections: dict[str, int] = {}
    for lod in range(max(lod_count, 0)):
        try:
            count = _num_sections(mesh, lod)
        except Exception:
            count = -1
        sections[str(lod)] = count
    report["sections"] = sections
    checks.append(_check("sections_readable", all(value >= 0 for value in sections.values()),
                         json.dumps(sections)))

    slots = mesh.get_editor_property("materials") or []
    report["material_slots"] = len(slots)
    missing_materials: list[str] = []
    slot_names: list[str] = []
    for index, slot in enumerate(slots):
        slot_name = f"slot_{index}"
        try:
            imported = slot.imported_material_slot_name
            slot_name = str(imported) or slot_name
        except Exception:
            pass
        slot_names.append(slot_name)
        try:
            material = slot.material_interface
        except Exception:
            material = None
        if material is None:
            missing_materials.append(slot_name)
    report["material_slot_names"] = slot_names
    report["missing_materials"] = missing_materials
    checks.append(_check("has_material_slots", bool(slots), f"{len(slots)} slot(s)"))
    checks.append(_check("materials_assigned", not missing_materials,
                         f"{len(slots)} slots, missing={missing_materials}"))

    # ------------------------------------------------------------------- cloth
    clothing = mesh.get_editor_property("mesh_clothing_assets") or []
    report["clothing_assets"] = [str(asset.get_name()) for asset in clothing]
    checks.append(_check("no_clothing_assets", len(clothing) == 0,
                         f"{len(clothing)} clothing asset(s)"))

    cloth_sections: list[int] = []
    probe_error: str | None = None
    for index in range(max(sections.get("0", 0), 0)):
        try:
            if mesh.is_section_using_cloth(index):
                cloth_sections.append(index)
        except Exception as error:
            probe_error = f"{type(error).__name__}: {error}"
            break
    report["cloth_sections"] = cloth_sections
    checks.append(_check("no_cloth_sections", not cloth_sections, f"sections={cloth_sections}"))
    if probe_error:
        report["warnings"].append(f"cloth section probe unavailable: {probe_error}")

    # ---------------------------------------------------------------- warnings
    if sections.get("0", 0) > PHASE2_MAX_SECTIONS:
        report["warnings"].append(
            f"LOD0 has {sections['0']} sections; Phase 2 merge target is <={PHASE2_MAX_SECTIONS}"
        )
    if len(slots) > PHASE2_MAX_MATERIALS:
        report["warnings"].append(
            f"{len(slots)} material slots; Phase 2 merge target is <={PHASE2_MAX_MATERIALS}"
        )

    report["ok"] = all(check["status"] == "pass" for check in checks)
    return report


def format_report(report: dict[str, Any]) -> str:
    lines = [
        f"VERA_IMPORT_VERIFY bones={report['bones']} lod={report['lod_count']} "
        f"sections_lod0={report['sections'].get('0')} material_slots={report['material_slots']} "
        f"cloth={len(report['clothing_assets']) + len(report['cloth_sections'])}"
    ]
    for check in report["checks"]:
        if check["status"] != "pass":
            lines.append(f"FAIL {check['id']}: {check['detail']}")
    for warning in report["warnings"]:
        lines.append(f"WARN {warning}")
    lines.append("OK" if report["ok"] else "FAILED")
    return "\n".join(lines)


def write_report(report: dict[str, Any], path: Path) -> None:
    path = path if path.is_absolute() else ROOT / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    if unreal is None:
        print(
            "FAIL not running inside Unreal\n"
            "  fix: UnrealEditor ue5/StitchReaperOS.uproject -run=pythonscript "
            "-script=ue5/tools/ue_verify_vera_import.py",
            file=sys.stderr,
        )
        return 2
    try:
        report = verify_asset(args.mesh, args.source, args.expect_skeleton)
    except RuntimeError as error:
        print(f"FAIL {error}", file=sys.stderr)
        return 2
    write_report(report, args.report)
    if args.json:
        print(json.dumps(report, indent=2))
    else:
        print(format_report(report))
        print(f"report {args.report}")
    return 0 if report["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
