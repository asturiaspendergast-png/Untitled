# Vera Bishop core — approved for later migration

**Status:** approved (Python core only) · **Canonical:** [`vera_bishop/`](../../../vera_bishop) · **Version:** 5.2.54 · **Audited:** 2026-11-17

## Approved surface

The deterministic tick, five senses, affect, cognition, action, codex/memory lifecycle, terminal demo and StitchRIP builtin, the QAZ-scoped binding, and the body rig contract/scene-wiring checks.

## Evidence

- `python3 -m unittest discover -s vera_bishop/tests -t .` — **718 tests pass, 5 skipped**. All five skips are `sympy is not installed here`; the core suite is otherwise green.
- `python3 -m vera_bishop.tools.verify_godot_rig` — **OK**: 39 bones, bind error 4.98e-07 m, jaw isolation -0.0404 m, seven face bones, scene references present.
- `python3 -m vera_bishop.tools.mirror_check` — **235 files identical** between `vera_bishop/` and `split_repos/vera-bishop/vera_bishop/`.
- `python3 -m vera_bishop.tools.catalog_map --check` — **374/374 lessons mapped**, 0 unmapped.
- `python3 -m vera_bishop.leaves.headless --ticks 2` — the loop ran and wrote lifecycle state.
- `python3 -m vera_bishop.leaves.terminal_demo --ticks 2` — rendered live tick panels and her identity line.
- `python3 -m compileall -q vera_bishop` — clean.

The rig verifier is not engine proof; it checks the contract and scene references without Godot.

## Excluded surface

The **Godot avatar and session shell** are not approved as part of this Python-core entry; they are approved separately in [`../godot-session/APP.md`](../godot-session/APP.md). Godot 4.3 is installed, all seven headless smokes pass, and the 2026-11-17 live 1280×720 interaction set covers boot-to-logout, the real PTY, QAZ/Vera focus, the 620×650 panel, a six-second live 3D motion window and the 3D kill switch. The live set records no cloth simulation (`skirt_bones=0`), software-renderer and pillar-occlusion limits, and no real GPU/audio review; those remain follow-on visual limits, not part of this core approval.

## Limits carried with approval

- Five algebra tests skip because sympy is absent in this environment.
- Blinking is an eye-and-lash squash, not a lid; fingers have one bone each, so `pip`/`dip` are intent-only.
- The Python core is approved; the visual body is not.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `vera_bishop/`.

When migration is authorized:

1. Allow-list the Python package and the assets needed by the terminal/StitchRIP surface.
2. **Do not stage `vera_bishop/limbs/godot_project/`** as part of this Python approval; the separately approved Godot shell owns its own migration decision.
3. Keep Vera’s codex, QAZ’s learner ledger and the session store separate.
4. Record the actual staging in [`linux/migration/manifest.json`](../../../linux/migration/manifest.json).

No source was moved during this audit.
