# Vera Panel — approved for later migration

**Status:** approved (opt-in panel) · **Canonical:** [`stitchreaperos/session/vera_panel.py`](../../../stitchreaperos/session/vera_panel.py) · **Version:** 0.4.0 · **Audited:** 2026-12-09

## Approved surface

The opt-in session panel: enable Vera's codex, answer a recall query through the
existing bridge, show live status, and own the optional 3D feed and kill switch.
The default session does not import Vera.

## Evidence

- `python3 -m apps.vera_panel --print` — prints the real session command with
  `--vera --no-godot`.
- `python3 -m unittest discover -s stitchreaperos/tests -t .` — the session
  server suite covers panel enable, ask, live feed and close.
- `python3 -m unittest discover -s apps/tests -t .` — launch-profile tests pass.

## Limits

- The panel is opt-in. It is not a second Vera and does not render a second body.
- The 3D window needs the Godot client; `--no-godot` starts the service without
  it.
- Answers come from Vera's codex through the bridge. There is no model, no
  network dependency and no invented offline success.
- The panel is a UI surface, not a new memory scope.

## Migration slot

This folder is a **slot, not a copy**. The panel stays in
`stitchreaperos/session/`. When migration is authorized, stage it with the
session allow-list and keep the opt-in default.
