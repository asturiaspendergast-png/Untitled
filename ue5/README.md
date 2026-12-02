# StitchReaperOS — UE5 migration scaffold

**This is a source-only scaffold. It has not been opened, compiled or packaged in
Unreal Engine 5.** No `.uasset`, `.umap`, executable or editor log is committed.

**Sequence:** [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md) and
[V02](../documentation/volumes/V02_SHELL_SESSION_FRONTEND/V02.00_ROADMAP.md). UE5 is P2
behind the Linux release; the documents below are project detail, not a competing plan.

The decision, preserved Godot reference and unverified conditions are recorded in
[DECISION.md](DECISION.md). The PC-first slice is in
[VERTICAL_SLICE.md](VERTICAL_SLICE.md); the asset cleanup/import handoff is in
[ASSET_PIPELINE.md](ASSET_PIPELINE.md).

## What is here

```text
ue5/
├── StitchReaperOS.uproject          content-only project descriptor, no modules
├── Config/                          initial renderer/input intent
├── Content/                         empty of generated assets by design
├── Source/StitchReaperOS/           Vera and terminal protocol sources, not built
├── SourceAssets/StitchReaper/       provisional 60-joint PCVR GLB
├── tools/audit_assets.py            reads GLBs and writes asset_manifest.json
├── tools/audit_vera.py              deep Vera GLB audit -> rebuild checklist
├── tools/vera_frame_fixture.py      regenerates the Phase 1 protocol fixture
├── tools/vera_phase1_perf.py        evaluates the Phase 1 performance gates
├── tools/terminal_frame_fixture.py  regenerates the terminal frame fixture
├── tools/blender_cleanup_stitchreaper.py
│                                     Blender 4.x dry-run/apply cleanup
├── tools/ue_import_stitchreaper.py  Unreal Editor Python import recipe
├── tests/test_scaffold.py           manifest, source-only and syntax checks
├── tests/test_vera_audit.py         Vera facts and checklist completeness
├── tests/test_vera_phase1.py        Phase 1 plan, fixture and gate checks
├── tests/test_terminal_protocol.py  terminal frame shape, width and style checks
├── tests/fixtures/vera_walk_frame_v2.json
│                                     one 49-bone protocol frame
├── tests/fixtures/terminal_frame_v1.json
│                                     one real 4x16 terminal frame
├── VERA_REBUILD.md                  generated Vera rebuild checklist
├── vera_rebuild_checklist.json      machine-readable checklist (50 items)
├── VERA_PHASE1.md                   Phase 1 implementation checklist
├── vera_phase1_gates.json           machine-readable gates and tests
└── asset_manifest.json              generated source audit
```

The canonical backend is **not** copied here. The UE5 client uses the existing
Python session, QAZ data and PTY contract; the terminal side is a TCP client of
that session, not a second shell. Its source lives in
`Source/StitchReaperOS/{Public,Private}/{Session,Terminal}` (see
[Source/README.md](Source/README.md)); it is uncompiled and has no Slate widget
yet.

- [`stitchreaperos/`](../stitchreaperos/)
- [`qaz_academy/`](../qaz_academy/)
- [`vera_bishop/`](../vera_bishop/)

The approved Godot shell is frozen reference/evidence:

- [`applications/approved/godot-session/APP.md`](../applications/approved/godot-session/APP.md)
- [`vera_bishop/limbs/godot_project/`](../vera_bishop/limbs/godot_project/)

## Quick start

These are instructions for a machine with Unreal Engine 5 and Blender 4.x. They
have not been executed in this runner.

1. Open [DECISION.md](DECISION.md) and [VERTICAL_SLICE.md](VERTICAL_SLICE.md).
2. Set `EngineAssociation` in `StitchReaperOS.uproject` to the installed UE5
   version. The committed value is intentionally blank.
3. Run the Blender cleanup in dry-run mode first:

   ```bash
   blender --background --python ue5/tools/blender_cleanup_stitchreaper.py -- \
     --source ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb \
     --report ue5/build/blender_dry_run.json
   ```

4. Inspect the source in Blender. Only then run with `--apply` to write the
   `.blend`, FBX and GLB under `ue5/build/`.
5. Import the FBX with the Unreal Editor Python plugin:

   ```bash
   UnrealEditor StitchReaperOS.uproject \
     -run=pythonscript \
     -script="ue5/tools/ue_import_stitchreaper.py"
   ```

   The import path defaults to `/Game/StitchReaper/Characters/Hero`.
6. Build the vertical-slice map and record every acceptance gate in
   [VERTICAL_SLICE.md](VERTICAL_SLICE.md).

`ue5/build/` is generated output and is intentionally not committed.

## What this scaffold does not prove

- That the hero imports correctly.
- That 57 embedded textures and 19 materials survive the FBX round trip.
- That the 60-bone skeleton, scale or orientation are correct in UE5.
- That the existing Python terminal can be embedded in Slate/UMG.
- That the fixed camera/POV transition works.
- That a frame budget of 65–75 FPS is reachable.
- That the Phase 1 or terminal/session sources compile; they have never been
  through UBT, and no Slate terminal widget exists yet.

## Validation

The scaffold has tests that run without UE5 or Blender:

```bash
python3 ue5/tools/audit_assets.py --check
python3 ue5/tools/audit_vera.py --check
python3 ue5/tools/vera_frame_fixture.py --check
python3 -m unittest discover -s ue5/tests -t . -v
```

They verify the source manifest hashes/counts, the project descriptor is
source-only, the Python scripts compile, the frozen Godot/backend paths and
fallback language remain present, and the Vera facts and checklist match the
GLB. They do not execute Unreal or Blender.
