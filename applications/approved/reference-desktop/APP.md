# Reference desktop — approved for later migration

**Status:** approved (reference artifact) · **Canonical:** [`desktop/`](../../../desktop) · **Version:** 0.1.0 · **Audited:** 2026-11-17

## Approved surface

The dependency-free reference HTML shell: boot plate, dock, draggable windows, the StitchRIP reference panel, QAZ summary, Vera contract panel, reference/art panel, and Gem’s calculator/topology modes. The stdlib host serves `/`, `/api/state`, `/api/gem` and `/qaz-academy`, plus the static math workbook and art reference.

## Evidence

- `make desktop-test` — **7 tests pass**; the tests exercise the real HTTP host, app routes, state/gem payloads and path-traversal refusal (404).
- `python3 desktop/host.py --check` — emits the state payload without starting a server.
- `node --check desktop/*.js` — JavaScript parses.
- A real Chromium session at **1280×720** passed the advertised desktop interactions:
  - Opening QAZ and focusing StitchRIP moved focus and changed z-order from `22` to `24`.
  - Mouse-dragging StitchRIP by its title bar moved it from `(8,130)` to `(88,209)`.
  - Touch-tapping Reference opened and focused it; touch-dragging moved it from `(8,174)` to `(68,248)`.
  - Gem calculated `7+8=15`; topology rotation changed by pointer, keyboard and touch; settings opened; the workbook selector loaded 33 subjects.
  - Raw results: [`../../evidence/browser-results.json`](../../evidence/browser-results.json).
- The host cannot run commands, write files or list directories.

## What it is not

- It is **not** the Godot session desktop; that is tracked separately as an approved interactive shell with its own live evidence.
- It has no PTY, login, persistence, file manager or 3D avatar.
- Interaction was checked functionally at 1280×720 in Chromium; visual composition and motion polish were not reviewed with screenshots.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `desktop/`.

When migration is authorized:

1. Copy the HTML/CSS/JS, `desktop.json` and the stdlib host by allow-list.
2. Keep the `/qaz-academy` route pointing at the installed academy page; do not duplicate it.
3. Keep the math workbook page static and offline.
4. Record the actual staging in [`linux/migration/manifest.json`](../../../linux/migration/manifest.json).

No source was moved during this audit.
