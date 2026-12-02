#!/usr/bin/env python3
"""Import the 49-bone Vera GLB into Unreal Engine 5.

Phase 1, step P1.2. Run inside the editor's Python environment:

    UnrealEditor ue5/StitchReaperOS.uproject \
      -run=pythonscript \
      -script="ue5/tools/ue_import_vera.py"

Or preflight only, in a plain interpreter, with no editor:

    python3 ue5/tools/ue_import_vera.py --preflight-only

Preflight reads the GLB and checks the 49-bone contract before the editor is
involved, so a missing or stale asset fails in one second with a readable
message instead of a half-imported mesh.

Exit codes: 0 success, 2 preflight/setup failure, 3 the editor produced no
skeletal mesh, 4 the imported asset failed verification.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
TOOLS = Path(__file__).resolve().parent
if str(TOOLS) not in sys.path:
    sys.path.insert(0, str(TOOLS))

try:
    import unreal  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - only runs outside Unreal
    unreal = None

import vera_import_contract as contract  # noqa: E402
from ue_verify_vera_import import verify_asset  # noqa: E402

DEFAULT_SOURCE = ROOT / "ue5" / "SourceAssets" / "Vera" / "vera_sorceress_detail49.glb"
DEFAULT_DESTINATION = "/Game/Vera/Characters"
DEFAULT_MESH_NAME = "SKM_Vera_D49"
DEFAULT_SKELETON_NAME = "SK_Vera_D49"
DEFAULT_REPORT = ROOT / "ue5" / "build" / "vera_import_report.json"


def script_argv() -> list[str]:
    """Script arguments only: the editor passes its own flags in sys.argv."""
    if "--" in sys.argv:
        return sys.argv[sys.argv.index("--") + 1:]
    return [] if unreal is not None else sys.argv[1:]


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    argv = script_argv() if argv is None else argv
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE)
    parser.add_argument("--destination", default=DEFAULT_DESTINATION)
    parser.add_argument("--mesh-name", default=DEFAULT_MESH_NAME)
    parser.add_argument("--skeleton-name", default=DEFAULT_SKELETON_NAME)
    parser.add_argument("--report", type=Path, default=DEFAULT_REPORT)
    parser.add_argument("--preflight-only", action="store_true",
                        help="check the GLB and the project descriptor, then stop")
    return parser.parse_args(argv)


def fail(title: str, problems: list[str], code: int, fixes: list[str] | None = None) -> int:
    print(f"FAIL {title}", file=sys.stderr)
    if problems:
        print(contract.format_problems(problems), file=sys.stderr)
    for fix in fixes or []:
        print(f"  fix: {fix}", file=sys.stderr)
    return code


def project_warnings() -> list[str]:
    """Non-fatal project-descriptor checks, so the owner sees them early."""
    warnings: list[str] = []
    project = ROOT / "ue5" / "StitchReaperOS.uproject"
    if not project.is_file():
        return [f"missing project descriptor {project}"]
    try:
        data = json.loads(project.read_text(encoding="utf-8"))
    except json.JSONDecodeError as error:
        return [f"{project.name} is not valid JSON: {error}"]
    if not data.get("EngineAssociation"):
        warnings.append(
            "EngineAssociation is blank in StitchReaperOS.uproject; the owner must record the UE5 version"
        )
    if not data.get("Modules"):
        warnings.append(
            "StitchReaperOS.uproject has no runtime module; Phase 1 P1.2 expects the StitchReaperOS module"
        )
    return warnings


def preflight(source: Path) -> tuple[list[str], list[str], dict[str, Any] | None]:
    """Return (problems, warnings, facts). Facts are None for non-GLB sources."""
    problems: list[str] = []
    warnings: list[str] = []

    source = source if source.is_absolute() else ROOT / source
    if not source.is_file():
        return (
            [f"source asset not found: {source}"],
            warnings,
            None,
        )
    if source.suffix.lower() == ".fbx":
        warnings.append(
            "FBX preflight is limited: bone names cannot be checked until the editor has imported it"
        )
        return problems, warnings, None
    if source.suffix.lower() != ".glb":
        return (
            [f"{source.name}: preflight reads .glb only; export a .glb or pass --source <file>.fbx"],
            warnings,
            None,
        )

    try:
        facts = contract.glb_facts(source)
    except contract.ContractError as error:
        return [str(error)], warnings, None

    try:
        problems.extend(contract.contract_problems(facts))
        problems.extend(contract.parent_problems(facts))
    except contract.ContractError as error:
        return [str(error)], warnings, facts

    if facts["animations"]:
        warnings.append(
            f"the GLB contains {len(facts['animations'])} animation clip(s); Phase 1 drives Vera from frames"
        )
    if facts["meshes"] > 12:
        warnings.append(
            f"{facts['meshes']} mesh parts and {len(facts['materials'])} material slots: "
            "the <=12 section / <=8 material merge is Phase 2"
        )
    if len(facts["materials"]) > 8:
        warnings.append(
            f"{len(facts['materials'])} material slots will import as-is in Phase 1"
        )
    return problems, warnings, facts


def write_report(report: dict[str, Any], path: Path) -> None:
    path = path if path.is_absolute() else ROOT / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(f"report {path}")


def import_skeletal_mesh(source: Path, destination: str, mesh_name: str) -> list[str]:
    """Run the import task. Returns asset paths created under the destination."""
    task = unreal.AssetImportTask()
    task.set_editor_property("filename", str(source))
    task.set_editor_property("destination_path", destination)
    task.set_editor_property("destination_name", mesh_name)
    task.set_editor_property("automated", True)
    task.set_editor_property("replace_existing", True)
    task.set_editor_property("save", True)
    if source.suffix.lower() == ".fbx":
        options = unreal.FbxImportUI()
        options.set_editor_property("import_mesh", True)
        options.set_editor_property("import_as_skeletal", True)
        options.set_editor_property("import_animations", False)
        options.set_editor_property("import_materials", True)
        options.set_editor_property("import_textures", True)
        options.set_editor_property(
            "mesh_type_to_import", unreal.FBXImportType.FBXIT_SKELETAL_MESH
        )
        task.set_editor_property("options", options)

    unreal.AssetToolsHelpers.get_asset_tools().import_asset_tasks([task])
    unreal.EditorAssetLibrary.save_directory(destination, only_if_is_dirty=False, recursive=True)
    return list(unreal.EditorAssetLibrary.list_assets(destination, recursive=False))


def find_mesh(asset_paths: list[str]) -> Any | None:
    for path in asset_paths:
        asset = unreal.EditorAssetLibrary.load_asset(path)
        if isinstance(asset, unreal.SkeletalMesh):
            return asset
    return None


def rename_skeleton(mesh: Any, destination: str, skeleton_name: str) -> tuple[Any | None, list[str]]:
    """Name the auto-created skeleton as the plan documents it."""
    problems: list[str] = []
    skeleton = mesh.get_editor_property("skeleton")
    if skeleton is None:
        return None, ["the imported mesh has no skeleton assigned"]
    current = str(skeleton.get_name())
    if current == skeleton_name:
        return skeleton, problems
    target = f"{destination}/{skeleton_name}"
    if unreal.EditorAssetLibrary.does_asset_exist(target):
        problems.append(
            f"cannot rename skeleton {current} to {skeleton_name}: {target} already exists"
        )
        return skeleton, problems
    source_path = f"{destination}/{current}"
    if not unreal.EditorAssetLibrary.does_asset_exist(source_path):
        actual = str(unreal.EditorAssetLibrary.get_path_name_for_loaded_asset(skeleton))
        problems.append(
            f"skeleton {current} is at {actual}, not {source_path}; "
            "rename it by hand or pass the matching --destination"
        )
        return skeleton, problems
    if not unreal.EditorAssetLibrary.rename_asset(source_path, target):
        problems.append(f"failed to rename skeleton {source_path} -> {target}")
        return skeleton, problems
    print(f"renamed skeleton {current} -> {skeleton_name}")
    return unreal.EditorAssetLibrary.load_asset(target), problems


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    source = args.source if args.source.is_absolute() else ROOT / args.source
    destination = args.destination.rstrip("/")
    report: dict[str, Any] = {
        "status": "started",
        "source": str(source),
        "destination": destination,
        "mesh_name": args.mesh_name,
        "skeleton_name": args.skeleton_name,
        "preflight_only": bool(args.preflight_only),
        "engine": None,
        "facts": None,
        "imported_assets": [],
        "mesh_path": None,
        "skeleton_path": None,
        "problems": [],
        "warnings": [],
        "verification": None,
        "note": "Written by the editor script. Not a build, render or performance result.",
    }
    if source.is_file():
        report["source_sha256"] = hashlib.sha256(source.read_bytes()).hexdigest()
    if unreal is not None:
        try:
            report["engine"] = str(unreal.SystemLibrary.get_engine_version())
        except Exception:
            report["engine"] = "unknown"

    problems, warnings, facts = preflight(source)
    report["warnings"].extend(project_warnings())
    report["warnings"].extend(warnings)
    report["facts"] = None if facts is None else {
        "bones": len(facts["bones"]),
        "meshes": facts["meshes"],
        "primitives": facts["primitives"],
        "materials": len(facts["materials"]),
        "images": facts["images"],
        "animations": len(facts["animations"]),
        "sha256": facts["sha256"],
    }

    if problems:
        report["status"] = "preflight_failed"
        report["problems"] = problems
        write_report(report, args.report)
        return fail(
            f"preflight rejected {source}",
            problems,
            2,
            fixes=[
                "regenerate with scripts/vera_detail_49_blender.py (Blender 4.4.3)",
                "verify it with scripts/vera_detail_49_verify.py --source ... --detail ...",
                "see ue5/VERA_PHASE1.md P1.1",
            ],
        )

    if facts is not None:
        print(f"PREFLIGHT OK {contract.summarise(facts)}")
    for warning in report["warnings"]:
        print(f"WARN {warning}")

    if args.preflight_only:
        report["status"] = "preflight_ok"
        write_report(report, args.report)
        return 0

    if unreal is None:
        report["status"] = "editor_required"
        report["problems"] = ["this is not the Unreal Editor Python environment"]
        write_report(report, args.report)
        return fail(
            "cannot import without Unreal",
            ["the unreal module is not importable in this interpreter"],
            2,
            fixes=["run with: UnrealEditor <project> -run=pythonscript -script=ue5/tools/ue_import_vera.py"],
        )

    print(f"importing {source.name} -> {destination}/{args.mesh_name}")
    try:
        imported = import_skeletal_mesh(source, destination, args.mesh_name)
    except Exception as error:  # pragma: no cover - editor-only failure
        report["status"] = "import_failed"
        report["problems"] = [f"{type(error).__name__}: {error}"]
        write_report(report, args.report)
        return fail(
            "the editor import raised",
            [f"{type(error).__name__}: {error}"],
            3,
            fixes=[
                "enable the glTF importer / Interchange plugins for this engine version",
                "check the Output Log for the Interchange error, then retry",
                "as a fallback export FBX from Blender and pass --source <file>.fbx",
            ],
        )

    report["imported_assets"] = imported
    mesh = find_mesh(imported)
    if mesh is None:
        report["status"] = "no_skeletal_mesh"
        report["problems"] = ["the import produced no SkeletalMesh"]
        write_report(report, args.report)
        return fail(
            "no skeletal mesh was created",
            [f"assets under {destination}: {', '.join(imported) or 'none'}"],
            3,
            fixes=[
                "confirm the Interchange glTF importer is enabled for this engine version",
                "confirm the GLB has a skin: python3 ue5/tools/ue_import_vera.py --preflight-only",
                "retry with an FBX exported from Blender if the glTF path stays broken",
            ],
        )

    mesh_path = str(unreal.EditorAssetLibrary.get_path_name_for_loaded_asset(mesh))
    skeleton, rename_problems = rename_skeleton(mesh, destination, args.skeleton_name)
    report["mesh_path"] = mesh_path
    report["skeleton_path"] = (
        None if skeleton is None
        else str(unreal.EditorAssetLibrary.get_path_name_for_loaded_asset(skeleton))
    )
    if rename_problems:
        report["warnings"].extend(rename_problems)

    try:
        verification = verify_asset(
            mesh_path=mesh_path,
            source_path=source,
            expected_skeleton=report["skeleton_path"],
        )
    except Exception as error:  # pragma: no cover - editor-only failure
        report["status"] = "verify_failed"
        report["problems"] = [f"{type(error).__name__}: {error}"]
        write_report(report, args.report)
        return fail(
            "the verify step raised",
            [f"{type(error).__name__}: {error}"],
            4,
            fixes=["read the traceback in the Unreal Output Log", "do not delete the source GLB"],
        )
    report["verification"] = verification
    report["status"] = "imported_verified" if verification["ok"] else "imported_with_problems"
    write_report(report, args.report)

    if not verification["ok"]:
        return fail(
            "the imported asset failed verification",
            [f"{check['id']}: {check['detail']}" for check in verification["checks"]
             if check["status"] != "pass"],
            4,
            fixes=["read ue5/build/vera_import_verify.json", "do not delete the source GLB"],
        )
    print(
        f"IMPORT OK bones={verification['bones']} sections_lod0={verification['sections'].get('0')} "
        f"material_slots={verification['material_slots']}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
