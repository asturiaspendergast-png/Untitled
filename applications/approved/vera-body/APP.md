# Vera Body — approved for later migration

**Status:** approved (rig contract) · **Canonical:** [`vera_bishop/`](../../../vera_bishop) · **Version:** 5.2.54 · **Audited:** 2026-12-09

## Approved surface

The 39-bone body contract, seven face bones, joint facts and the scene-wiring
check, run as its own app through the existing verifier.

## Evidence

- `python3 -m apps.vera_body` — **OK**: 39 bones, bind error 4.98e-07 m, jaw
  isolation -0.0404 m, seven face bones, four scene references.
- `python3 -m unittest discover -s apps/tests -t .` — launch-profile tests pass.

## Limits

- The rig verifier is not engine proof. It checks the contract and scene
  references without Godot.
- There is no cloth or skirt simulation; the cape and skirt are rigid to the
  hips.
- Fingers have one bone each, so `pip` and `dip` are intent only.
- Blinking is an eye-and-lash squash, not a lid.
- No GPU or visual-quality review is claimed.

## Migration slot

This folder is a **slot, not a copy**. The body stays in `vera_bishop/`. When
migration is authorized, stage the rig and contract tools; keep the visual
review as a separate gate.
