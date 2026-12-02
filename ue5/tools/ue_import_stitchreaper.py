#!/usr/bin/env python3
"""Import the cleaned StitchReaper FBX into Unreal Engine 5.

Run inside the UE5 editor's Python environment, for example:

    UnrealEditor StitchReaperOS.uproject \
      -run=pythonscript \
      -script="ue5/tools/ue_import_stitchreaper.py"

This is an unverified recipe. No Unreal Engine import has been executed in the
migration runner. It expects the Blender cleanup output at
`ue5/build/StitchReaper_Hero.fbx` by default.

Optional editor arguments after `--`:

    --source path/to/StitchReaper_Hero.fbx
    --destination /Game/StitchReaper/Characters/Hero
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

try:
    import unreal  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - only runs inside Unreal
    unreal = None


ROOT = Path(__file__).resolve().parents[2]
DEFAULT_SOURCE = ROOT / "ue5" / "build" / "StitchReaper_Hero.fbx"
DEFAULT_DESTINATION = "/Game/StitchReaper/Characters/Hero"


def parse_args() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE)
    parser.add_argument("--destination", default=DEFAULT_DESTINATION)
    return parser.parse_args(argv)


def main() -> int:
    if unreal is None:
        print("FAIL: run this inside the Unreal Editor Python environment", file=sys.stderr)
        return 2
    args = parse_args()
    source = args.source if args.source.is_absolute() else ROOT / args.source
    if not source.is_file():
        print(f"FAIL source not found: {source}", file=sys.stderr)
        print("Run blender_cleanup_stitchreaper.py --apply first.", file=sys.stderr)
        return 2

    destination = args.destination.rstrip("/")
    task = unreal.AssetImportTask()
    task.set_editor_property("filename", str(source))
    task.set_editor_property("destination_path", destination)
    task.set_editor_property("destination_name", "SK_StitchReaper")
    task.set_editor_property("automated", True)
    task.set_editor_property("replace_existing", True)
    task.set_editor_property("save", True)

    if source.suffix.lower() == ".fbx":
        options = unreal.FbxImportUI()
        options.set_editor_property("import_mesh", True)
        options.set_editor_property("import_as_skeletal", True)
        options.set_editor_property("import_animations", True)
        options.set_editor_property("import_materials", True)
        options.set_editor_property("import_textures", True)
        options.set_editor_property(
            "mesh_type_to_import",
            unreal.FBXImportType.FBXIT_SKELETAL_MESH,
        )
        task.set_editor_property("options", options)

    unreal.AssetToolsHelpers.get_asset_tools().import_asset_tasks([task])
    unreal.EditorAssetLibrary.save_directory(destination, only_if_is_dirty=False, recursive=True)

    imported = list(unreal.EditorAssetLibrary.list_assets(destination, recursive=True))
    report = {
        "status": "import_attempted_unverified",
        "source": str(source),
        "destination": destination,
        "imported_assets": imported,
        "note": "This report is written by the editor script; it is not a build or render result.",
    }
    report_path = ROOT / "ue5" / "build" / "ue_import_report.json"
    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
