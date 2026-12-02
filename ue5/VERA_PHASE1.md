# Vera migration — Phase 1 implementation checklist

> **Project detail.** Sequencing: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md);
> this is a UE5 gate list, not repo-wide order.

**Status: planned, unbuilt.** No UE5 editor, build, import or frame has been run
for this phase. The only executed items are the Python checks listed in
[acceptance tests](#acceptance-tests).

Phase 1 puts **Vera** into the first PC-first UE5 slice as a **bone-driven
character** using the existing Python frame protocol. The 49-bone detail asset
is the chosen path: no cloth, no cape solver, no retarget. StitchReaper remains
the player hero; this phase does not touch it.

The machine-readable twin of this document is
[`vera_phase1_gates.json`](vera_phase1_gates.json). Every workstream, file,
test and gate below must exist there, and
[`tests/test_vera_phase1.py`](tests/test_vera_phase1.py) fails if the two drift.

## Scope

| | |
|---|---|
| Migrated character | Vera, 39-bone source → **49-bone** detail asset, bone-driven skirt |
| Player hero | StitchReaper PCVR v0.8, unchanged by this phase |
| Engine | UE5, exact version recorded by the owner in `StitchReaperOS.uproject` |
| Render | Desktop forward, Lumen off, 1920×1080, 75 FPS cap |
| Cloth | **None.** Skirt and cape are bone-driven or stiff |
| Protocol | Newline-delimited JSON v2 over TCP `127.0.0.1:8765`, optional `detail` block |

**In scope:** regenerate and verify the 49-bone GLB; add the first runtime C++
module; import Vera; apply `bones`, `face` and `detail`; one isolated map;
measure; record evidence.

**Out of scope:** cloth simulation, cape/hood/ribbon bones, finger PIP/DIP, toe
or subtalar bones, Mannequin retargeting, final animation clips, VR/OpenXR,
replacing the StitchReaper hero, merging the 514 parts into the Phase 2 section
and material budget, and any claim that UE5 renders Vera correctly before the
import evidence exists.

### Assumption to confirm before P1.2

Vera appears in the slice as a second character driven by the session. If the
slice drops her, P1.1–P1.4 and P1.6 still produce a standalone Vera preview and
its measurements; the phase simply stops short of the map. The plan does not
gate the slice's terminal, camera or threat work.

## Preconditions

- The 39-bone `vera_sorceress.glb` is frozen; its SHA-256 is
  `70e068180235aeb093bc3687c38768f55da3de60461e6580ad819258c5f44d0e`.
- `scripts/vera_detail_49_blender.py` and `scripts/vera_detail_49_verify.py`
  exist and their self-tests pass (see AT-02, AT-03).
- `DetailRig` and its 23 tests exist; `detail` is additive and optional.
- Blender 4.4.3 regenerates the detail GLB. **The exported GLB is not in this
  checkout** — `build/detail49/` does not exist — so P1.1 is a hard precondition,
  not a formality.
- The current project is content-only: `Modules` is `[]` and
  `EngineAssociation` is blank. P1.2 changes both, deliberately.

### Phase 1 asset shape (measured, not budgeted)

The detail GLB is a derived copy, not a merged character: it still has 514 mesh
parts and 33 material slots, and no textures. Phase 1 imports that shape as it
is. The ≤12-section / ≤8-material merge is Phase 2 work, so PG-06 is deferred
and AT-11 records the counts with a warning instead of failing on them.

## File layout

### Committed source and configuration

| Path | Purpose |
|---|---|
| `ue5/VERA_PHASE1.md` | This checklist |
| `ue5/vera_phase1_gates.json` | Machine-readable scope, workstreams, tests, gates |
| `ue5/StitchReaperOS.uproject` | Adds the Runtime module and the recorded engine version |
| `ue5/Source/StitchReaperOS.Target.cs` | Game target |
| `ue5/Source/StitchReaperOSEditor.Target.cs` | Editor target |
| `ue5/Source/StitchReaperOS/StitchReaperOS.Build.cs` | Core, CoreUObject, Engine, Json, Sockets, NetCore |
| `ue5/Source/StitchReaperOS/Private/StitchReaperOSModule.cpp` | Module implementation |
| `ue5/Source/StitchReaperOS/Public/Vera/VeraTypes.h` | `FVeraFrame`, `FVeraBoneAngles`, `FVeraCapability` |
| `ue5/Source/StitchReaperOS/Public/Vera/VeraFrameParser.h` | Parse contract |
| `ue5/Source/StitchReaperOS/Private/Vera/VeraFrameParser.cpp` | JSON → frame; unknown keys ignored; detail optional |
| `ue5/Source/StitchReaperOS/Public/Vera/VeraProtocolClient.h` | TCP client contract |
| `ue5/Source/StitchReaperOS/Private/Vera/VeraProtocolClient.cpp` | Loopback newline JSON, reconnect, line cap |
| `ue5/Source/StitchReaperOS/Public/Vera/VeraPoseComponent.h` | Pose contract |
| `ue5/Source/StitchReaperOS/Private/Vera/VeraPoseComponent.cpp` | Applies bones, face, detail to a skeletal mesh |
| `ue5/Source/StitchReaperOS/Public/Vera/VeraCapability.h` | Capability contract |
| `ue5/Source/StitchReaperOS/Private/Vera/VeraCapability.cpp` | Reports `cloth=none`, `skirt_chain=8`, `cape_chain=0` |
| `ue5/Source/StitchReaperOS/Private/Tests/VeraFrameParserTest.cpp` | Parse, optional detail, malformed input |
| `ue5/Source/StitchReaperOS/Private/Tests/VeraProtocolTest.cpp` | Line framing, reconnect, oversized line |
| `ue5/Source/StitchReaperOS/Private/Tests/VeraPoseComponentTest.cpp` | Rest pose, skirt isolation, face channels |

### Committed tools, fixtures and assets

| Path | Purpose |
|---|---|
| `ue5/tools/vera_import_contract.py` | 49-bone contract and GLB preflight, no engine needed |
| `ue5/tools/ue_import_vera.py` | Editor import of the 49-bone GLB |
| `ue5/tools/ue_verify_vera_import.py` | Bones, parent edges, section/slot counts, no cloth |
| `ue5/tools/ue_capture_vera_perf.py` | Hide/show captures, CSV rows |
| `ue5/tools/vera_phase1_perf.py` | Evaluates the CSVs against the gates |
| `ue5/tools/vera_frame_fixture.py` | Regenerates the protocol fixture |
| `ue5/tests/fixtures/vera_walk_frame_v2.json` | One 49-bone walk frame |
| `ue5/tests/test_vera_phase1.py` | Validates this plan, fixture and gate data |
| `ue5/SourceAssets/Vera/vera_sorceress_detail49.glb` | Derived 49-bone character asset |
| `ue5/SourceAssets/Vera/vera_sorceress_detail49.provenance.json` | Source/output hashes, Blender version, verifier result |
| `ue5/SourceAssets/Vera/README.md` | What the derived asset is and is not |
| `ue5/Content/Vera/README.md` | Generated asset paths; why they are not committed |

### Generated, never committed

`.gitignore` already excludes `ue5/build/` and `ue5/Content/*` except READMEs.

| Path | Produced by |
|---|---|
| `ue5/Content/Vera/Characters/SK_Vera_D49.uasset` | Editor import |
| `ue5/Content/Vera/Characters/SKM_Vera_D49.uasset` | Editor import |
| `ue5/Content/Vera/Maps/L_VeraPhase1.umap` | Editor |
| `ue5/build/vera_import_report.json` | `ue_import_vera.py` |
| `ue5/build/vera_import_verify.json` | `ue_verify_vera_import.py` |

### Evidence (committed, text only)

| Path | Contents |
|---|---|
| `applications/evidence/vera-ue5-phase1-DATE/README.md` | Hardware, engine, commands, results, limitations |
| `applications/evidence/vera-ue5-phase1-DATE/frame_samples.csv` | Per-frame CPU/GPU/draw/memory/cloth rows |
| `applications/evidence/vera-ue5-phase1-DATE/protocol_samples.csv` | Per-frame latency, payload, drops |
| `applications/evidence/vera-ue5-phase1-DATE/vera_perf_report.json` | Gate evaluation output |
| `applications/evidence/vera-ue5-phase1-DATE/import_log.txt` | Import and verify console output |

## Workstreams

### P1.0 — Freeze the inputs and name the target

- [ ] Record UE5 version, OS, GPU, CPU, RAM and resolution in the evidence README.
- [ ] Record the Vera source hash above and the licence/redistribution decision.
- [ ] Confirm the Godot shell and 39-bone asset are present and unchanged.

Exit: every value is written down; nothing is "the usual machine".

### P1.1 — Regenerate and stage the 49-bone asset

- [ ] Run the Blender pass in 4.4.3:

  ```bash
  blender --background --python scripts/vera_detail_49_blender.py -- \
    --input SOURCE --blend-out ue5/build/vera_detail49.blend \
    --glb-out ue5/SourceAssets/Vera/vera_sorceress_detail49.glb
  ```

- [ ] Confirm `VERA_DETAIL_49 bones=49 armor_parts=10 skirt_parts=124`.
- [ ] Run `scripts/vera_detail_49_verify.py --source … --detail …` and confirm `OK`.
- [ ] Write the provenance sidecar with both hashes, the Blender version and the
      verifier's summary line.
- [ ] Confirm the 39-bone `vera_sorceress.glb` still matches its manifest hash.

Exit: AT-07 and AT-08 pass; AT-04 still passes.

### P1.2 — Add the runtime module and import Vera

- [ ] Set `EngineAssociation` and add the `StitchReaperOS` Runtime module to the
      `.uproject`. This is the first committed module; keep the content-only
      fallback documented.
- [ ] Add the target files, Build.cs and module implementation.
- [ ] Run the preflight outside the editor first; it reads the GLB and names any
      missing bone, so a stale asset fails in seconds instead of after an import:

  ```bash
  python3 ue5/tools/ue_import_vera.py --preflight-only \
    --source ue5/SourceAssets/Vera/vera_sorceress_detail49.glb
  ```

- [ ] Import the GLB to `/Game/Vera/Characters` as `SK_Vera_D49` / `SKM_Vera_D49`.
- [ ] Verify 49 bones and every parent edge against the GLB, with no clothing
      asset, no cloth section and no empty material slot. LOD count, sections per
      LOD and material slots are recorded; the ≤12 / ≤8 merge is Phase 2, so
      large counts warn rather than fail.
- [ ] Confirm `git check-ignore` ignores the generated `.uasset`/`.umap` but not
      `ue5/Content/Vera/README.md`, and that no binary enters git.

Exit: AT-09, AT-10, AT-11 pass; `git status` shows no generated asset.

### P1.3 — Receive and validate the frame protocol

- [ ] Parse `pose`, `bones`, `face` and optional `detail`; ignore unknown keys.
- [ ] Accept the checked-in fixture: 39 bones, 7 face bones, 10 detail bones.
- [ ] Accept a frame without `detail` and leave those 10 bones at rest.
- [ ] Reject malformed or oversized lines without dropping the connection.
- [ ] Cap a line (for example 64 KiB) and reconnect on socket loss.

Exit: AT-06 and AT-12 pass; the fixture is byte-identical to a fresh
`DetailRig.attach` output.

### P1.4 — Apply the pose and keep the 39-bone contract intact

- [ ] Apply bone rotations in the same order the Godot avatar uses: `bones`,
      then `face`, then `detail`.
- [ ] Match the rest pose within 1e-4 m for `Pelvis`, `Shoulder_L/R` and `Head`.
- [ ] Confirm each of the 8 skirt bones moves skirt vertices only.
- [ ] Confirm the 7 face bones apply rotation, translation and scale.
- [ ] **Compare `Shoulder_L/R` world transforms against the 39-bone asset.** The
      detail asset reparents the shoulders under the clavicles, so the same
      payload is compatible but not pose-identical; record the measured delta.
- [ ] Report `cloth=none`, `skirt_chain=8`, `cape_chain=0`.

Exit: AT-13, AT-14 and AT-15 pass; the clavicle delta is documented.

### P1.5 — Place Vera in one isolated map

- [ ] `L_VeraPhase1` with one Vera actor, one light rig and no cloth actor.
- [ ] Slice render settings: Lumen off, VSync off, `t.MaxFPS 75`.
- [ ] Spawn from the protocol client and pose from Python frames.
- [ ] Keep the map out of git; document its path in `ue5/Content/Vera/README.md`.

Exit: the map opens and poses, with no generated asset committed.

### P1.6 — Measure against the Phase 1 gates

- [ ] Capture 60 s with Vera hidden and 60 s visible at the same camera.
- [ ] Capture 600 protocol frames at 20 Hz on loopback.
- [ ] Run the evaluator and store its JSON report.

Exit: AT-16 exits 0, or every failed gate is recorded with its actual value.

### P1.7 — Record evidence, limitations and rollback

- [ ] Evidence README: hardware, engine, map, commands, results, limitations.
- [ ] List the stiff cape, the fact that the detail renderer is new code, and
      that the driver gains have never been visually reviewed.
- [ ] Write the rollback steps and confirm they never touch the Godot asset.

Exit: a reader can reproduce the run and knows exactly what still fails.

## Acceptance tests

| ID | Test | Command | Expected | Runs here |
|---|---|---|---|---|
| AT-01 | Detail rig contract and driver | `python3 -m unittest vera_bishop.tests.test_rig_detail` | 23 tests, OK | yes |
| AT-02 | GLB verifier self-test | `python3 scripts/vera_detail_49_verify.py --self-test` | `DETAIL_49_VERIFY_SELF_TEST OK` | yes |
| AT-03 | Blender script self-test | `python3 scripts/vera_detail_49_blender.py --self-test` | `SELF_TEST OK current_bones=39 detail_bones=49 max_skirt_influences=3` | yes |
| AT-04 | Frozen 39-bone asset | `python3 ue5/tools/audit_assets.py --check` | `OK manifest is current` | yes |
| AT-05 | Vera deep audit | `python3 ue5/tools/audit_vera.py --check` | `OK checklist and document are current` | yes |
| AT-06 | Fixture matches driver | `python3 -m unittest ue5.tests.test_vera_phase1` | fixture byte-identical | yes |
| AT-07 | Regenerate 49-bone GLB | Blender command in P1.1 | `VERA_DETAIL_49 bones=49 armor_parts=10 skirt_parts=124` | no |
| AT-08 | Verify exported GLB | `scripts/vera_detail_49_verify.py --source … --detail …` | `DETAIL_49_VERIFY source_bones=39 detail_bones=49 meshes=514 armor=10 skirt=124` then `OK` | no |
| AT-09 | Build editor target | `UnrealBuildTool StitchReaperOSEditor … Development` | exit 0 | no |
| AT-10 | Import Vera | `UnrealEditor … -script=ue5/tools/ue_import_vera.py` | `skeleton_bones=49` in the report | no |
| AT-11 | Verify import | `UnrealEditor … -script=ue5/tools/ue_verify_vera_import.py` | `bones=49`, parent edges match the GLB, `clothing_assets=[]`, `cloth_sections=[]`, `missing_materials=[]`; section and slot counts recorded | no |
| AT-12 | UE automation | `Automation RunTests StitchReaperOS.Vera` | all pass | no |
| AT-13 | Rest pose parity | `StitchReaperOS.Vera.Pose.RestParity` | within 1e-4 m | no |
| AT-14 | Skirt isolation | `StitchReaperOS.Vera.Pose.SkirtIsolation` | skirt moves, body still | no |
| AT-15 | Replay fixture | `ue5/tools/ue_capture_vera_perf.py --replay …` | rotations within 0.01° | no |
| AT-16 | Evaluate gates | `ue5/tools/vera_phase1_perf.py …` | exit 0, all gates pass | no |

## Performance gates

Targets are per-run and measured at 1920×1080 on the hardware named in P1.0.
Failure is recorded with numbers; it is never rounded into a pass.

| ID | Metric | Gate | What it means |
|---|---|---|---|
| PG-01 | `frame_ms.p95` | ≤ 16.6 ms | Whole frame holds the 60 FPS floor (16.67 ms) |
| PG-02 | `cpu_ms.p95` | ≤ 16.6 ms | CPU frame within the floor |
| PG-03 | `gpu_ms.p95` | ≤ 16.6 ms | GPU frame within the floor |
| PG-04 | `vera.gpu_delta_ms` | ≤ 1.5 ms | Vera's GPU cost against the same scene hidden |
| PG-05 | `vera.cpu_delta_ms` | ≤ 1.0 ms | Vera's CPU cost against the same scene hidden |
| PG-06 | `vera.draw_call_delta` | ≤ 12 draw calls | **Deferred to Phase 2:** needs the section merge |
| PG-07 | `vera.memory_mb_delta` | ≤ 64 MB | Resident mesh/memory delta, no textures |
| PG-08 | `cloth.solver_ms_max` | == 0 ms | No cloth solver in Phase 1 |
| PG-09 | `frame_ms.max` | ≤ 50 ms | No hitch across the 60 s capture |
| PG-10 | `protocol.latency_p95_ms` | ≤ 33 ms | Two frames at 20 Hz from send to pose |
| PG-11 | `protocol.dropped_frames` | == 0 frames | 600 frames, none missed |
| PG-12 | `protocol.payload_bytes_max` | ≤ 2048 bytes | Measured walk frame is 1758 bytes on the wire |

PG-06 is deferred: the unmerged asset cannot meet a one-draw-call-per-section
target, and Phase 1 does not merge it. The evaluator marks it `deferred` and
excludes it from the pass/fail decision, so a deferral is never reported as a
pass. It returns in Phase 2 with the merged mesh.

### Measurement protocol

- Resolution 1920×1080, fixed screen percentage, no upscaling.
- `t.MaxFPS 75`, `r.VSync 0`, Lumen off, virtual shadow maps off.
- 10 s warmup, 60 s capture, three runs; gate on the worst run.
- Report p50, p95, p99 and max per capture. Percentiles are nearest-rank:
  `index = ceil(p * n) - 1` on the sorted sample.
- Vera cost is the per-capture median difference between `visible` and `hidden`
  at the same camera, taking the worst capture.
- Protocol timing is send to pose-applied on loopback, 600 frames at 20 Hz.
- Missing CSVs fail the run. The evaluator treats absent data as `missing`, not
  as zero.

### Capturing and evaluating

`ue5/tools/ue_capture_vera_perf.py` writes the two CSVs with these exact headers:

```text
capture,frame,visibility,frame_ms,cpu_ms,gpu_ms,draw_calls,memory_mb,cloth_solver_ms
frame,latency_ms,payload_bytes,dropped
```

Then:

```bash
python3 ue5/tools/vera_phase1_perf.py \
  --frame-csv applications/evidence/vera-ue5-phase1-DATE/frame_samples.csv \
  --protocol-csv applications/evidence/vera-ue5-phase1-DATE/protocol_samples.csv \
  --json applications/evidence/vera-ue5-phase1-DATE/vera_perf_report.json
```

Exit 0 means every gate passed. Exit 1 prints the failing rows. Exit 2 means the
capture itself is malformed — fix the capture, do not relax the gate.

## Protocol fixture

`ue5/tests/fixtures/vera_walk_frame_v2.json` is one `walk` frame at phase 1.1,
generated by `DetailRig.attach`: 39 bones, 7 face bones, 10 detail bones, 49 in
total. It is 4501 bytes pretty-printed for review; the compact wire frame is
1758 bytes and is what PG-12 bounds. The `fixture` metadata block is review
metadata and must not be sent to the client; the parser ignores unknown keys
anyway.

Regenerate with:

```bash
python3 ue5/tools/vera_frame_fixture.py --write
python3 ue5/tools/vera_frame_fixture.py --check
```

## Definition of done

- AT-01 through AT-16 pass, or each failure is recorded with its output.
- Every PG gate passes, or the failure is recorded with numbers.
- The 39-bone Godot asset and the approved shell are byte-identical and tested.
- No cloth, retarget, VR or final-art claim is made.
- The evidence README lists hardware, engine version, commands and limitations.

## Risks and what would change this plan

| Risk | Response |
|---|---|
| The 49-bone GLB is missing from the checkout | P1.1 is a hard gate; do not start P1.2 without AT-08 |
| Shoulder reparent changes world pose | AT-13 measures the delta; record it instead of assuming zero |
| Detail renderer has never existed | P1.4 is new code, budgeted as such |
| Skirt driver gains are unverified visually | ±12° clamp stays; tests assert isolation, not beauty |
| Cape stays stiff | Out of scope; label it `cape_chain=0` |
| UE5 version changes GLB import space | Re-run AT-08 after any Blender or engine upgrade |
| Performance target missed | Record the failure; do not lower the gate in the same commit |

Switch to a Chaos Cloth pass only after a measured GPU budget exists, cape
motion is required, and frame-exact replay is not needed for Vera. That is a
separate phase with its own gates.
