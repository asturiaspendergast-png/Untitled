#!/usr/bin/env python3
"""Audit the assets staged for the UE5 migration scaffold.

This tool deliberately uses only the Python standard library. It reads the GLB
JSON chunk directly, so it does not require Blender, Godot, Unreal or trimesh.

    python3 ue5/tools/audit_assets.py --write
    python3 ue5/tools/audit_assets.py --check
"""
from __future__ import annotations

import argparse
import hashlib
import json
import struct
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_MANIFEST = ROOT / "ue5" / "asset_manifest.json"
GLB_MAGIC = b"glTF"
CHUNK_JSON = 0x4E4F534A


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_glb(path: Path) -> dict[str, Any]:
    data = path.read_bytes()
    if len(data) < 12:
        raise ValueError(f"{path}: too short to be a GLB")
    magic, version, declared_length = struct.unpack_from("<4sII", data, 0)
    if magic != GLB_MAGIC:
        raise ValueError(f"{path}: not a GLB (magic={magic!r})")
    if declared_length != len(data):
        raise ValueError(f"{path}: declared length {declared_length} != {len(data)}")

    offset = 12
    document: dict[str, Any] | None = None
    while offset < len(data):
        chunk_length, chunk_type = struct.unpack_from("<II", data, offset)
        offset += 8
        chunk = data[offset : offset + chunk_length]
        offset += chunk_length
        if chunk_type == CHUNK_JSON:
            document = json.loads(chunk.decode("utf-8").rstrip("\x00 "))
    if document is None:
        raise ValueError(f"{path}: no JSON chunk")

    nodes = document.get("nodes", [])
    skins = document.get("skins", [])
    joints: list[str] = []
    if skins:
        joints = [str(nodes[index].get("name", index)) for index in skins[0].get("joints", [])]

    animations: list[dict[str, Any]] = []
    for animation in document.get("animations", []):
        starts: list[float] = []
        ends: list[float] = []
        for sampler in animation.get("samplers", []):
            accessor = document.get("accessors", [])[sampler.get("input", -1)]
            if "min" in accessor:
                starts.append(float(accessor["min"][0]))
            if "max" in accessor:
                ends.append(float(accessor["max"][0]))
        animations.append(
            {
                "name": str(animation.get("name", "")),
                "channels": len(animation.get("channels", [])),
                "start": round(min(starts), 3) if starts else None,
                "end": round(max(ends), 3) if ends else None,
            }
        )

    primitives = 0
    primitive_vertices = 0
    for mesh in document.get("meshes", []):
        for primitive in mesh.get("primitives", []):
            primitives += 1
            position_index = primitive.get("attributes", {}).get("POSITION")
            if position_index is not None:
                primitive_vertices += int(
                    document.get("accessors", [])[position_index].get("count", 0)
                )

    return {
        "glb_version": version,
        "declared_length": declared_length,
        "nodes": len(nodes),
        "meshes": len(document.get("meshes", [])),
        "primitives": primitives,
        "primitive_vertices": primitive_vertices,
        "skins": len(skins),
        "joints": len(joints),
        "bone_names": joints,
        "materials": len(document.get("materials", [])),
        "material_names": [str(m.get("name", "")) for m in document.get("materials", [])],
        "images": len(document.get("images", [])),
        "textures": len(document.get("textures", [])),
        "animations": animations,
        "extensions_used": document.get("extensionsUsed", []),
    }


def asset_record(
    *,
    asset_id: str,
    path: str,
    role: str,
    target: str | None,
    status: str,
    notes: list[str],
) -> dict[str, Any]:
    full_path = ROOT / path
    if not full_path.is_file():
        raise FileNotFoundError(f"required source asset is missing: {full_path}")
    record: dict[str, Any] = {
        "id": asset_id,
        "role": role,
        "path": path,
        "bytes": full_path.stat().st_size,
        "sha256": sha256_file(full_path),
        "status": status,
        "target": target,
        "notes": notes,
    }
    record["glb"] = read_glb(full_path)
    return record


def build_manifest() -> dict[str, Any]:
    sources = [
        asset_record(
            asset_id="stitchreaper_pcvr_v0_8",
            path="ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb",
            role="provisional_player_hero",
            target="/Game/StitchReaper/Characters/Hero",
            status="provisional_source",
            notes=[
                "Stable v0.8 PCVR proxy; not final art.",
                "No .blend, Unreal import or OpenXR test exists in this repository.",
                "Clean up and consolidate in Blender before UE5 import.",
            ],
        ),
        asset_record(
            asset_id="vera_sorceress_legacy",
            path="vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb",
            role="legacy_reference",
            target=None,
            status="not_selected_for_first_slice",
            notes=[
                "39 bones, 514 mesh parts, 33 materials, no image textures.",
                "No cloth simulation and no skirt or cape bones: 124 skirt parts blend "
                "Pelvis/Hip_L/Hip_R and 66 cape parts blend Spine/Chest/Pelvis/Neck.",
                "Preserved as Godot reference and evidence, not the provisional UE5 hero.",
                "Deep audit and rebuild checklist: ue5/vera_rebuild_checklist.json.",
            ],
        ),
        asset_record(
            asset_id="wardrobe_sorceress_source",
            path="vera_bishop/limbs/godot_project/assets/characters/wardrobe_sorceress_source.glb",
            role="legacy_source_reference",
            target=None,
            status="not_selected_for_first_slice",
            notes=[
                "22-bone source variant used before the Vera rig extension.",
                "Preserved for provenance; not imported in the first UE5 slice.",
            ],
        ),
    ]
    # Boot frames are generated, ignored state and are not part of the
    # reproducible source manifest. They remain documented as legacy UI
    # reference in ASSET_PIPELINE.md.
    manifest: dict[str, Any] = {
        "schema": 1,
        "scope": "UE5 PC-first migration scaffold; source audit only",
        "status": "unbuilt_unverified",
        "provisional_hero": "stitchreaper_pcvr_v0_8",
        "frozen_reference": {
            "godot_shell": "applications/approved/godot-session/APP.md",
            "godot_source": "vera_bishop/limbs/godot_project",
            "python_backend": ["stitchreaperos", "qaz_academy", "vera_bishop"],
        },
        "sources": sources,
        "optional_references": [],
        "unverified": [
            "No Unreal Engine 5 editor, compiled build or .uasset is present.",
            "No Blender run or .blend source is present.",
            "No UE5 import, retarget, scale, material, LOD or deformation test exists.",
            "No target-hardware frame-time measurement exists.",
            "No UE5 terminal, PTY, QAZ, camera or POV integration exists.",
        ],
    }
    return manifest


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="write the manifest")
    parser.add_argument("--check", action="store_true", help="compare with the checked-in manifest")
    parser.add_argument("--output", type=Path, default=DEFAULT_MANIFEST)
    args = parser.parse_args(argv)

    try:
        manifest = build_manifest()
    except (OSError, ValueError, json.JSONDecodeError) as error:
        print(f"FAIL {error}", file=sys.stderr)
        return 2

    encoded = json.dumps(manifest, indent=2) + "\n"
    if args.write:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(encoded, encoding="utf-8")
        print(f"wrote {args.output}")
    if args.check:
        if not args.output.is_file():
            print(f"FAIL missing manifest: {args.output}", file=sys.stderr)
            return 1
        current = args.output.read_text(encoding="utf-8")
        if current != encoded:
            print(f"FAIL manifest is stale: {args.output}", file=sys.stderr)
            return 1
        print(f"OK manifest is current: {args.output}")
    if not args.write and not args.check:
        print(encoded, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
