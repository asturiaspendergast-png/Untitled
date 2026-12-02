#!/usr/bin/env python3
"""Blender 4.x cleanup helper for the provisional StitchReaper hero.

This script is a source-only scaffold. It has not been executed because Blender
is not installed in the migration runner. It does not retopologize, rebake
textures, add LODs, add cloth or produce final art.

Dry run (default):

    blender --background --python ue5/tools/blender_cleanup_stitchreaper.py -- \
        --source ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb \
        --report ue5/build/blender_dry_run.json

Apply after a manual viewport review:

    blender --background --python ue5/tools/blender_cleanup_stitchreaper.py -- \
        --source ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb \
        --apply --blend ue5/build/StitchReaper_Hero.blend \
        --fbx ue5/build/StitchReaper_Hero.fbx \
        --glb ue5/build/StitchReaper_Hero.glb \
        --report ue5/build/blender_apply.json
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from pathlib import Path
from typing import Any

try:
    import bpy  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - only runs outside Blender
    bpy = None

ROOT = Path(__file__).resolve().parents[2]


def parse_args() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", required=True, type=Path)
    parser.add_argument("--apply", action="store_true", help="write the cleaned .blend/FBX/GLB")
    parser.add_argument("--blend", type=Path, default=ROOT / "ue5/build/StitchReaper_Hero.blend")
    parser.add_argument("--fbx", type=Path, default=ROOT / "ue5/build/StitchReaper_Hero.fbx")
    parser.add_argument("--glb", type=Path, default=ROOT / "ue5/build/StitchReaper_Hero.glb")
    parser.add_argument("--report", type=Path, default=ROOT / "ue5/build/blender_report.json")
    return parser.parse_args(argv)


def require_blender() -> Any:
    if bpy is None:
        raise SystemExit("FAIL: run this script with Blender 4.x, not plain Python")
    return bpy


def armature_for(obj: Any) -> Any | None:
    for modifier in obj.modifiers:
        if modifier.type == "ARMATURE" and modifier.object is not None:
            return modifier.object
    if obj.parent is not None and obj.parent.type == "ARMATURE":
        return obj.parent
    return None


def summary(objects: list[Any]) -> dict[str, Any]:
    meshes = [obj for obj in objects if obj.type == "MESH"]
    armatures = [obj for obj in objects if obj.type == "ARMATURE"]
    materials = sorted(
        {
            slot.material.name
            for obj in meshes
            for slot in obj.material_slots
            if slot.material is not None
        }
    )
    images = sorted({image.name for image in bpy.data.images if image.name})
    bone_count = sum(len(armature.data.bones) for armature in armatures)
    return {
        "objects": len(objects),
        "meshes": len(meshes),
        "armatures": len(armatures),
        "bones": bone_count,
        "materials": len(materials),
        "material_names": materials,
        "images": len(images),
        "image_names": images,
        "mesh_names": [obj.name for obj in meshes],
    }


def main() -> int:
    require_blender()
    args = parse_args()
    source = args.source if args.source.is_absolute() else ROOT / args.source
    if not source.is_file():
        print(f"FAIL source not found: {source}", file=sys.stderr)
        return 2

    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(source))
    objects = list(bpy.context.scene.objects)
    before = summary(objects)

    meshes = [obj for obj in objects if obj.type == "MESH"]
    armatures = [obj for obj in objects if obj.type == "ARMATURE"]
    report: dict[str, Any] = {
        "mode": "apply" if args.apply else "dry_run",
        "source": str(source),
        "source_sha256": hashlib.sha256(source.read_bytes()).hexdigest(),
        "before": before,
        "warnings": [],
        "verified": False,
        "note": "Cleanup/export helper, not a retopology, texture, LOD, cloth or UE5 test.",
    }

    if not meshes or not armatures:
        print("FAIL: expected at least one mesh and one armature", file=sys.stderr)
        return 2
    if len(armatures) != 1:
        print(f"FAIL: expected exactly one armature, got {len(armatures)}", file=sys.stderr)
        return 2

    armature = armatures[0]
    unskinned = [obj.name for obj in meshes if armature_for(obj) != armature]
    if unskinned:
        print(
            "FAIL: refusing to join meshes not skinned to the single armature: "
            + ", ".join(unskinned[:12]),
            file=sys.stderr,
        )
        return 2

    report["armature"] = armature.name
    report["warnings"].append(
        "The skirt/skirt test is not cloth. No LODs, finger chains, retopology or texture atlases are created."
    )

    if not args.apply:
        report["after"] = before
        write_report(args.report, report)
        print(json.dumps(report, indent=2))
        print("DRY_RUN: no .blend, FBX or GLB written", file=sys.stderr)
        return 0

    bpy.ops.object.select_all(action="DESELECT")
    for obj in meshes:
        obj.select_set(True)
    bpy.context.view_layer.objects.active = meshes[0]
    bpy.ops.object.join()
    joined = bpy.context.view_layer.objects.active
    if joined is None or joined.type != "MESH":
        print("FAIL: join did not produce a mesh", file=sys.stderr)
        return 2
    joined.name = "SK_StitchReaper"

    if not any(modifier.type == "ARMATURE" for modifier in joined.modifiers):
        modifier = joined.modifiers.new(name="Armature", type="ARMATURE")
        modifier.object = armature
    bpy.ops.object.material_slot_remove_unused()

    args.blend.parent.mkdir(parents=True, exist_ok=True)
    args.fbx.parent.mkdir(parents=True, exist_ok=True)
    args.glb.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(args.blend))

    bpy.ops.object.select_all(action="DESELECT")
    joined.select_set(True)
    armature.select_set(True)
    bpy.context.view_layer.objects.active = armature
    bpy.ops.export_scene.fbx(
        filepath=str(args.fbx),
        use_selection=True,
        object_types={"ARMATURE", "MESH"},
        add_leaf_bones=False,
    )
    bpy.ops.export_scene.gltf(
        filepath=str(args.glb),
        export_format="GLB",
        use_selection=True,
        export_animations=True,
    )

    after = summary(list(bpy.context.scene.objects))
    report["after"] = after
    report["outputs"] = {
        "blend": str(args.blend),
        "fbx": str(args.fbx),
        "glb": str(args.glb),
        "exists": {
            "blend": args.blend.is_file(),
            "fbx": args.fbx.is_file(),
            "glb": args.glb.is_file(),
        },
    }
    write_report(args.report, report)
    print(json.dumps(report, indent=2))
    return 0


def write_report(path: Path, report: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    raise SystemExit(main())
