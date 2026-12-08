# StitchRIP — approved for later migration

**Status:** approved · **Canonical:** [`stitchreaperos/`](../../../stitchreaperos) · **Version:** 0.4.0 · **Audited:** 2026-11-17

## Approved surface

The terminal emulator, the real PTY session and StitchRIP shell, the 46 built-in commands, pipelines/scripts/VFS namespace, the boot-frame generator, and the Python session authority interfaces used by the Godot shell.

This is the real terminal, not a text-box imitation. The emulator can run any child; StitchRIP is the default child.

## Evidence

- `python3 -m unittest discover -s stitchreaperos/tests -t .` — **679 tests pass**. This is the current count; older README counts are stale but the suite is green.
- `python3 -m stitchreaperos.terminal --headless --send 'ver' --timeout 8` — the default interactive shell rendered `StitchRIP 0.4.0 (StitchReaperOS)`.
- The suite covers a real PTY, `isatty()`, mixed builtin/external pipelines, error statuses, resize, boot-chain failures, VFS refusal paths and the generated command reference.
- `python3 -m compileall -q stitchreaperos` — clean.

`--headless --run 'ver'` is intentionally not the evidence: `--run` executes an external command instead of the shell, so `ver` correctly becomes `/bin/sh: ver: not found`. The `--send` path is the shell test.

## Limits carried with approval

- Mouse reports are decoded. The interactive glass enables host `?1000/?1006` and releases it on exit; when no child claims the mouse, `Pointer` offers wheel scrollback and drag/word selection, and the frame paints the selection in reverse video. `Terminal.selection_text` is the copy path: there is no clipboard integration (no OSC 52).
- Insert mode and tab stops are implemented; tab stops are session state and are not persisted across a reset.
- One PTY authority: `terminal/session.py` is the only production allocator. `scripts/check_terminal_ownership.py` rejects recognised PTY code outside `stitchreaperos/`; the guard is static and cannot inspect an opaque native library loaded at runtime.
- Readline redraw is exact for StitchRIP's own prompt; a foreign shell's prompt wider than the window is the documented bound.
- An external stage in a mixed pipeline sees a pipe, not a terminal.
- Redirection and globbing are the host shell’s; builtins do not redirect or glob themselves.
- No image decoding: sixel, kitty and iTerm2 graphics are consumed and counted, not drawn. OSC 8 links are tracked and re-emitted. Windows has no PTY path.

These are documented product boundaries, not unresolved verification of the approved surface.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `stitchreaperos/`.

When migration is authorized:

1. Copy by allow-list into the installed payload; do not copy tests, caches or generated build output.
2. Preserve executable modes and the real-terminal launch contract.
3. Keep `python -m stitchreaperos.terminal` as the entry point; do not wrap it in a fake text panel.
4. Record the actual staging in [`linux/migration/manifest.json`](../../../linux/migration/manifest.json) and run the package’s own checks in the target.

No source was moved during this audit.
