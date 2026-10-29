# STITCHREAPEROS — StitchRIP terminal and boot frames (v0.1.0)

**2026-10-24 · the glass, the shell, and the splash, built and driven**

This is the first executable layer of StitchReaperOS. Two components, one rule:
nothing is drawn by eye. The terminal is a real emulator over a real PTY, and the
boot screen is generated from code at integer coordinates with a bitmap font.

Workspace: `stitchreaperos/` · Spec: `stitchreaperos/docs/TERMINAL_SPEC.md` ·
Tests: `stitchreaperos/tests/` (77 total) · Artifacts: `deliverables/stitchreaperos/`.

## 1. What "real terminal" means here

| layer | file | evidence |
|---|---|---|
| cell grid, pen, cursor, scroll region, scrollback, alt screen, resize | `terminal/screen.py` | `tests/test_screen.py` |
| incremental VT parser (CSI, SGR, OSC, DEC modes, replies) | `terminal/ansi.py` | `tests/test_ansi.py` |
| child process on a real PTY | `terminal/session.py` | `tests/test_session.py` — child sees `isatty() == True` |
| StitchRIP shell: prompt, builtins, history, palettes, passthrough | `terminal/shell.py` | `tests/test_shell.py` |
| interactive loop with raw mode, resize, headless capture | `terminal/app.py` | `tests/test_app.py` — drives a real child through a PTY |

The emulator and the shell are **separate programs**. The emulator runs any
child, so `vim`, `less` and `top` work without special cases; StitchRIP is only
the default child. The shell also runs standalone in any other terminal because
it speaks plain stdin/stdout.

Deliberate semantics, not accidents: deferred wrap at the last column, LF does
not return the carriage (the PTY's `ONLCR` supplies `\r`), wide characters take
two cells, scrollback only grows on full-screen scrolls, and resize keeps the
cursor visible by dropping lines from the far side first.

## 2. Boot frames — why the old ones failed

| symptom | cause | fix |
|---|---|---|
| blurry | glyphs scaled by a fraction, then resampled | 5×7 bitmap font, integer scale only |
| offset | centred with a float, rounded per frame | `(width - text_width) // 2`, computed identically every frame |
| unstable | each frame laid out independently | one `BootSpec`, fixed anchors, fixed stage positions |
| seams | band or gradient ending mid-title | flat ink wash, prism rails at the edges |

`python -m stitchreaperos.boot --frames 16 --width 1280 --height 720` writes
`boot_000.png … boot_015.png` plus `manifest.json` with per-frame SHA-256,
progress, stage and prompt visibility. Rebuilding the same spec produces
byte-identical files, so an APK can play the sequence or verify it.

Verified in `tests/test_boot.py`: exact centring within one pixel; 100% bar
touches both borders; two builds are byte-identical; the top 40% of the frame
does not change between first and last; invalid layout raises instead of drawing
a broken image.

## 3. What was run, not just built

```
$ python -m stitchreaperos.terminal.shell -c ver -c pwd -c false
StitchRIP 0.1.0 (StitchReaperOS)
python 3.12.3 · Linux 6.1.102
terminal: vt-ish, 256 colour, truecolour
/workspace/chats/.../8c34f76425c3fa75a3290502
shell exit: 1
```

The exit status is the last command's — proof the host-shell path propagates
status. `python -m stitchreaperos.terminal --headless --run 'ls --color=always /'`
prints the screen the parser produced, colour runs included.

## 4. Cross-platform position

| host | terminal | note |
|---|---|---|
| Linux / macOS | full PTY | job control, SIGWINCH resize |
| Termux (Android) | full PTY | the intended in-APK shell |
| Windows | pipes | no PTY in the standard library: no window size, no job control; stated once at startup |

The Android plan does not need a new terminal: the APK hosts this code, the RPG
draws the `Screen` cells, and the sandbox is a mount under `07_VFS` (not built
yet).

## 5. Honest gaps

1. Readline repaint of a command longer than one visual line can leave fragments;
   short commands and full-screen programs are unaffected.
2. Mouse reporting, bracketed paste, insert mode, tab stops: parsed and ignored
   or unimplemented, listed in `SUPPORTED`.
3. No completion layer yet, and no VFS: the shell uses the host filesystem.
4. Windows has no PTY path, so `top`-class programs degrade.

## 6. Where this sits in the OS tree

| layer | filled by |
|---|---|
| `06_STITCH_SHELL/terminal` | `terminal/` |
| `06_STITCH_SHELL/parser` | `ansi.py` |
| `06_STITCH_SHELL/pty`, `session` | `session.py` |
| `02_BOOT_EXPERIENCE/splash` | `boot/` and the generated frames |
| `07_VFS` | untouched — next layer with the OS scripts |
