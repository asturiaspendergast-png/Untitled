# StitchReaperOS — the shell, the glass, and the boot screen

Two things live here, and they share one rule: nothing is drawn by eye.

* **StitchRIP** — a real terminal. A cell grid, a VT parser, a PTY session, and a
  shell with 46 commands, pipelines, aliases, config and completion, so `ls`,
  `grep`, `top` and `vim` behave the way they do in a terminal instead of the way
  they do inside a text box.
* **Boot frames** — the splash screen, generated from code at exact integer
  coordinates with a bitmap font, so it cannot be offset, cannot drift between
  frames, and cannot be blurry.

**Project detail.** Work is sequenced from
[documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md); the shell and
session volume is [V02](../documentation/volumes/V02_SHELL_SESSION_FRONTEND/V02.00_ROADMAP.md).

Standard library only. No imaging library, no font dependency, no PTY library,
no readline dependency (readline is used when the host has it and the shell says
so when it does not). It runs on Linux, in Termux on Android, and on Windows with
a documented degradation.

## Run it

```bash
python -m stitchreaperos.terminal                  # interactive: StitchRIP inside the emulator
python -m stitchreaperos.terminal --headless --run 'ls --color=always /'
python -m stitchreaperos.terminal --headless --png frame.png --send 'ver'
python -m stitchreaperos.terminal --transcript session.log   # raw child bytes, replayable
python -m stitchreaperos.terminal.shell            # the shell on its own, in any terminal
python -m stitchreaperos.terminal.shell --boot-scripts ./etc/stitch  # run a chain at startup
python -m stitchreaperos.terminal.shell --no-boot  # skip /etc/stitch at startup
python -m stitchreaperos.terminal.shell --vfs-root ./sandbox  # mount a host directory at /
python -m stitchreaperos.terminal.shell --commands # the reference, generated from the registry
python -m stitchreaperos.terminal.shell --caps     # detected capabilities as JSON
python -m stitchreaperos.terminal.shell --doctor   # environment checks with fixes
python -m stitchreaperos.boot --frames 16          # build the splash frames + manifest
python -m unittest discover -s stitchreaperos/tests -t .   # 679 tests (2026-12-08)
```

Interactive keys: everything goes to the child, including Ctrl-C and Ctrl-D.
**Ctrl-]** leaves the emulator without killing the child.

## StitchRIP commands

`help` lists them by group, `help <command>` explains one, `apropos <word>`
searches. The reference in [`docs/COMMANDS.md`](docs/COMMANDS.md) is generated
from the registry, so it cannot drift from the code.

| group | commands |
|---|---|
| core | `help` `apropos` `alias` `unalias` `type` `which` `history` `exec` `exit` `test` `return` `shift` |
| session | `cd` `pushd` `popd` `dirs` `pwd` `echo` `set` `export` `unset` `env` `read` `source` `prompt` `theme` `config` `log` |
| system | `ver` `status` `about` `caps` `doctor` `fetch` `keys` `boot` `mount` `umount` `clear` |
| tools | `time` `calc` `hash` `dump` `banner` `page` `vfs` |

Everything else — `ls`, `grep`, `git`, `vim` — runs in the host shell with
inherited stdio, so pipes, redirects, job control and full-screen programs are
the real ones, not imitations.

Four command-layer choices worth knowing:

1. **One registry, no second list.** A command is a decorated handler with its
   name, aliases, group, usage, summary and detail. `help`, `apropos`, Tab
   completion and the generated docs all read it. Adding a command is one
   function; documenting it is the same act.
2. **Builtins can be piped, in any mix.** `help | hash`, `help | apropos alias`
   and `echo x | page` run in memory. A mixed pipeline runs stage by stage at
   any length: `printf 'a\nb\n' | wc -l | calc` feeds an external producer
   through two builtins, and `calc 6*7 | calc | calc` is three builtins. A line
   with a redirect, `;`, `&&`, `||` or a backtick is handed to `sh` whole, as
   is a pipeline made only of external programs; a half-reimplemented shell is
   worse than a delegating one.
3. **Scripts are real.** `source file.stitch [args ...]` runs one command per
   line, skips `#` comments and blank lines, returns the last status, refuses
   recursion, and prints `file:line: status N` when a line fails. Arguments
   become `$1`, `$2`, ... for the file; `$#`, `$0`, `shift` and `return` work,
   and the previous positional state is restored afterwards. `source --strict`
   stops at the first failure; normal mode reports it and keeps going.
4. **Expansion is quote-aware and not `eval`.** `$NAME`, `${NAME}`, `$?`, `$#`,
   `$0`–`$9`, `$@`, `$*` and a leading `~` expand with single-quote, double-quote
   and backslash rules. A value cannot terminate a quote or expand a second
   time; `test`/`[`, `read`, `pushd`/`popd`/`dirs` and `which -a`/`type -a`
   round out the command layer.
5. **The boot chain is real, not a replay.** Interactive startup looks for
   `$STITCHRIP_BOOT_DIR` (default `/etc/stitch`) and runs stage-named
   `.stitch` files in `FIRMWARE → KERNEL → VFS → SESSION → SHELL` order through
   `source`, with the stage name as `$1`. A failure stops the chain and reports
   its status; a file that names no stage is listed as ignored. `boot --list`
   shows the plan without running it, `boot --run` runs it explicitly, and
   `boot` with no option still replays the splash.
6. **The VFS is a mount table, not a chroot.** `mount SOURCE MOUNTPOINT` binds
   a host directory, `mount --memory MOUNTPOINT` creates an in-memory tree, and
   `vfs` reads and writes through the longest matching mount. `--vfs-root DIR`
   establishes a session root; `03-vfs.stitch` can create mounts before later
   stages run. Mounts are session-local and read-only mounts refuse writes.
   Existing file builtins and external child processes still use host paths;
   the explicit `vfs` namespace and that limitation are documented rather than
   pretending to be a sandbox.

## Adaptability: measured, not assumed

Every adaptive decision reads one probe, `terminal/caps.py`, and can explain
itself:

| fact | source | behaviour |
|---|---|---|
| colour depth | `NO_COLOR`, `COLORTERM`, `TERM`, tty | palette renders truecolour, 256, 16, or no escapes |
| glyphs | encoding, tty, `TERM` | full Unicode set, or a complete ASCII twin — never a mixture |
| width / height | the real window at each prompt | display width counts wide characters as 2 and combining marks as 0; prompt chooses full / short / minimal; tables stack; `dump` uses 4, 8 or 16 bytes a line; `fetch` drops its logo and trims facts when height is short; the pager wraps long lines |
| readline | import probe | line editing, persistent history and completion, or an honest note |
| paste | `STITCHRIP_PASTE`, tty, `TERM` | bracketed paste markers become one editable line; control bytes and copied escape sequences are stripped; otherwise input is line by line |
| signals | platform probe | SIGWINCH re-measures a prompt or a pager mid-command; `doctor` names what is missing |
| platform | OS, Termux, WSL, Android | `doctor` states the specific degradation instead of hiding it |

Overrides, for tests or stubborn terminals: `STITCHRIP_COLOUR`,
`STITCHRIP_UNICODE`, `STITCHRIP_HOME` (config, history and logs live there).

```
$ stitchrip --caps
{"tty": true, "rows": 30, "cols": 100, "depth": 16777216,
 "depth_reason": "COLORTERM=truecolor", "unicode": true,
 "unicode_reason": "UTF-8 terminal", ...}
```

`doctor` is the same information with a verdict and a fix:

```
[ok] colour — truecolour — COLORTERM=truecolor
[!] window size — 70x20 — narrow, prompt will shorten
      fix: resize to at least 80x24 for full tables
[ok] settings directory writable — /home/stitch/.config/stitchrip
11 checks · 10 ok · 1 warnings · 0 failed
```

Config is plain JSON at `$STITCHRIP_HOME/config.json` (default
`~/.config/stitchrip/config.json`), written atomically. An unreadable file is
moved aside, not overwritten, and reported by `doctor`. `config set`, `theme`
and `prompt` persist; `-c` sessions never load or save history.

History is persisted for interactive sessions only, with dedupe, ignore-leading-
space, a size cap, `history -c/-w/-d/-s` and `!n` / `!!` replay. `log start`
records a timestamped command audit and tees external stdout/stderr into it under
a `|` gutter while the output still reaches the screen. For the full byte stream
use the emulator's `--transcript FILE`, which is replayable through the parser.

## The terminal

| file | what it owns |
|---|---|
| `terminal/screen.py` | cells, pen/SGR state, cursor, scroll region, scrollback, alternate screen, resize |
| `terminal/ansi.py` | incremental VT parser: CSI, SGR, OSC, DEC private modes, replies |
| `terminal/mouse.py` | mouse decoding, selection and the scrollback wheel |
| `terminal/session.py` | the child: real PTY on POSIX, pipes on Windows, and it says which |
| `terminal/caps.py` | what the terminal can do, and which rule decided |
| `terminal/theme.py` | palette roles, rendered per colour depth |
| `terminal/config.py` | persistent settings, atomic writes, damaged-file recovery |
| `terminal/commands.py` | the registry and every builtin |
| `terminal/bootchain.py` | `/etc/stitch` discovery, stage order and strict execution |
| `terminal/vfs.py` | host and memory mounts, path safety, read-only rules |
| `terminal/text.py` | display width, clipping, padding and ANSI-aware wrapping |
| `terminal/paste.py` | DEC 2004 filtering and paste sanitation |
| `terminal/shell.py` | dispatch, expansion, pipelines, prompt, history, pager, completion |
| `terminal/app.py` | raw-mode loop, resize, headless capture, transcript |
| `terminal/snapshot.py` | a screen → PNG frame, using the boot font |

Four design choices worth knowing:

1. **The emulator and the shell are separate programs.** The emulator runs
   *any* child; StitchRIP is just the default one. That is why running `vim`
   inside it works without special cases.
2. **Parsing is incremental.** A sequence split across two reads is normal for a
   pipe; the parser buffers it instead of corrupting the screen.
3. **Unknown sequences are dropped, never guessed.** `SUPPORTED` in `ansi.py`
   lists exactly what is implemented, and the tests cover each entry.
4. **Prompt width is re-read every time.** A resized window must not leave a
   prompt that wraps and fights the user's typing.

Terminal claims are tested against a real PTY: `tests/test_session.py` asserts
the child sees `isatty() == True`, `tests/test_app.py` drives a real child and
checks the cells it produced, and the child is told `TERM=xterm-256color` /
`COLORTERM=truecolor` because the emulator really does support both.

## The boot screen

```bash
python -m stitchreaperos.boot --frames 16 --width 1280 --height 720
```

Writes `boot_000.png … boot_015.png` plus `manifest.json` (per-frame SHA-256,
progress, stage). Everything about the layout is fixed; only the progress bar,
the stage colour and the boot log advance between frames.

Why the old art was offset, unstable and blurry — and what replaced it:

| symptom | cause | fix here |
|---|---|---|
| blurry | glyphs scaled by a fraction, then resampled | 5×7 bitmap font at an **integer** scale only |
| offset | centred with a float and rounded per frame | `(width - text_width) // 2`, computed once, identical every frame |
| unstable | each frame laid out independently | one `BootSpec`, one layout, fixed anchors; a test compares the wordmark pixels of the first and last frame byte for byte |
| seams | a band or gradient ending mid-title | flat ink wash, fixed prism rails at the edges |

Verify it instead of trusting it: `tests/test_boot.py` checks exact centring
within one pixel, that a full progress bar touches its border with no gap, that
two builds are byte-identical, and that the top 40% of the screen does not change
between the first and last frame.

## Cross-platform

| host | terminal | notes |
|---|---|---|
| Linux / macOS | full PTY | resize via SIGWINCH, job control, `isatty` true |
| Termux (Android) | full PTY | same code; this is the intended in-APK shell |
| Windows | pipes | no PTY in the standard library: no window size, no job control; the app prints that once, `doctor` repeats it |

## Embedding it (the RPG, the APK, a panel)

The RPG does not need to reimplement a terminal. Three levels are available:

```python
from stitchreaperos.terminal import Screen, AnsiParser, open_session

session = open_session(["/bin/sh"], rows=24, cols=80)
screen = Screen(24, 80)
parser = AnsiParser(screen, on_reply=session.write)
parser.feed_bytes(session.drain())      # draw `screen` with your own renderer
```

* **cells** — read `screen.grid` and draw them as sprites or a texture.
* **text** — `render_plain(screen)` / `render_ansi(screen)` for a text panel.
* **image** — `snapshot.save_screen(screen, path)` for a texture or a share card.

The boot frames are plain PNGs with a manifest, so the APK can play them as a
timeline without any code from this package.

## What is real, and what is not there yet

Real: PTY sessions, cursor addressing, colours (16/256/truecolour), erase and
insert operations, scroll regions, alternate screen, title reports, device status
replies, resize, 5×7 rendering, deterministic boot frames, 46 commands with
mixed pipelines/aliases/scripts/history/completion, quote-aware expansion,
source arguments and `return`, `test`/`[`, `read`, a directory stack, escaped
path completion, adaptive colour and glyph output, display-width layout,
sanitized bracketed paste, SIGWINCH-aware pagers, persistent config, repeated
timing, `doctor --json`, a command audit that captures external output, a
strict `/etc/stitch` boot chain, a session-local hybrid VFS, and a replayable
transcript, insert mode, settable tab stops, host mouse reporting (DEC 1000/1006)
with drag selection painted in reverse and wheel scrollback, OSC 8 links,
inline-image rejection, wrapped-line redraw, a versioned session protocol with
endpoint diagnosis and bounded hardening, 679 tests.

The session wire is frozen as protocol 1 in
[`docs/SESSION_PROTOCOL.md`](docs/SESSION_PROTOCOL.md): endpoint discovery,
handshake, messages, intents and their owners, error codes, frame shape, window
lifecycle and the no-auto-reconnect rule. `python -m stitchreaperos.session
--doctor` reads the same endpoint a client reads and names the fix for a missing
file, a stale pid, wrong permissions or a refused socket. The service bounds a
line (256 KiB), a frame (1 MiB), windows (32) and clients (4), refuses a reused
`request_id`, keeps one frame snapshot per client, and contains a handler crash
to the connection that caused it.

The session also exposes the QAZ server surface: `qaz.scope` (including the
four-catalog counts and edge integrity), `qaz.pathway`, `qaz.eligibility`
(Notion T01–T12), `qaz.state` (the learner-state projection), `qaz.hint`
(one hint observation), `qaz.complete` and `qaz.mastery`. The QAZ window renders those
scope fields in a `CATALOG / INTEGRITY` section: `Knowledge`/`Skills`/`Methods`/
`Roadmaps`, total typed edges with the `requires`/`applies`/`recommends` split,
and the integrity error count. It never recomputes them. A missing `catalogs`
object renders `Catalog integrity unavailable.`; partial fields render `—`, a
missing edge-types block shows only the total, and a missing integrity block
renders `Integrity unavailable.` The same server scope carries a `design_records`
block: eight assessment designs (two mapped, six unmapped, zero learner results),
eight method records (one mapped, seven unmapped), and the 21-domain / 224-subtopic
inventory (zero mapped). The QAZ window renders those as `DESIGN RECORDS`; it never
reads or displays a learner attempt. Each eligibility case is pinned through the real
session socket; the QAZ window smoke proves the design counts, a visible rejection,
a recorded hint receipt and a recorded mastery receipt.

The QAZ app also owns a separate learner-state ledger at
`<session home>/qaz/learner-state-events.jsonl`: relationship, quest, mastery-state
and consented-memory events stay distinct. The `qaz.state` intent serves that
projection and the QAZ window summarizes it; the only write path is the
`hint_requested` observation through `qaz.hint`.

The live Vera panel is opt-in and off by default. Start the headless session
service with `python -m stitchreaperos.session --vera --no-godot` (or the same
flag through the launcher), launch the `vera` window, and use `vera.status` and
`vera.ask` on that window. With `--vera`, the launcher exposes a `VERA` item in
the dock; the panel window shows live/offline status, memory and tick counts,
status text, an ask field and a `Turn panel off` kill switch. If Godot is started
separately from the launcher, set `STITCHREAPEROS_VERA=1` as well so the dock
knows the panel is allowed.
With `--vera-3d` (which implies `--vera`), the panel also owns Vera's 3D motor
feed: the session opens a loopback bridge only when the panel is launched, ticks
the same Vera loop the codex reads, and the panel reports the body as `LIVE`,
`WAITING` or `OFFLINE`. The bridge and its tick thread stop when the panel
closes. Set `STITCHREAPEROS_VERA_3D=1` when Godot is started separately; the
default bridge port is `8765`, or set `STITCHREAPEROS_VERA_BRIDGE_PORT`.
Answers come from Vera's real `vera-bishop` codex through her audited bridge, so
an answer carries a bridge trace. The 3D feed is separate from that codex
surface and remains off unless `--vera-3d` is used. Without `--vera` the panel
app is not registered, no `vera` state key is emitted, and no
`<session home>/vera` codex is created. Closing the panel or sending
`vera.disable` turns the panel and the 3D feed off for the rest of the process;
it can only be re-enabled by restarting with the flag. The QAZ window never
receives a Vera intent and QAZ payloads are checked for Vera's records.

Not there yet, and listed so it is not mistaken for done:

* **An external stage in a mixed pipeline is not interactive**: it sees a pipe,
  not a terminal, so full-screen programs need a pure external pipeline or a
  direct call.
* **Bracketed paste needs DEC 2004 markers** from the terminal; without them
  input is handled line by line, and `caps`/`doctor` say so.
* **Redirection and globbing** are still the host shell's. A line with `>` or
  `<` is handed to `sh` whole rather than half-parsed; builtins do not redirect
  or glob themselves.
* **`read` uses ordinary whitespace**, not a configurable `IFS`; `test` does not
  chain expressions with `-a`/`-o` or compare strings with `<`/`>` (those collide
  with the dispatch layer's shell operators).
* **VFS mounts are not process-wide isolation.** `mount`/`vfs` are an explicit
  namespace for the shell and RPG API; `cd`, `source`, `page`, `test` and
  external programs still use host paths. There is no chroot/namespace, no
  mount persistence, and a memory mount is process-local.
* **No clipboard integration.** A mouse selection is drawn and available as
  `Terminal.selection_text`, but StitchRIP does not write to the host clipboard
  (no OSC 52), so copying out of the glass is a future feature.
* **One PTY authority, enforced statically.** `terminal/session.py` is the only
  production file that allocates a PTY. `scripts/check_terminal_ownership.py`
  (also run by `make release-gate`) fails on `pty`, `openpty`, `forkpty`,
  `posix_openpt`, `login_tty`, `TIOCSCTTY` or `node-pty` outside
  `stitchreaperos/`; tests inside the package may allocate one. It reads source,
  not a loaded native library, so it cannot prove an opaque dependency never
  allocates a terminal at runtime.
* **Graphics are rejected, not drawn.** Sixel, kitty and iTerm2 inline images
  are consumed whole and counted in `Screen.graphics_ignored`, never painted, so
  they cannot corrupt the grid. OSC 8 hyperlinks are tracked per cell and
  re-emitted by `render_ansi`; a terminal that ignores them still shows the
  label, and unsafe schemes (`javascript:`, `data:`) are dropped and counted.
* **Windows has no PTY path**, so `top`-class programs degrade.

## Where it belongs in the OS tree

| Drive layer | what this fills |
|---|---|
| `06_STITCH_SHELL/terminal` | `terminal/` — the emulator and StitchRIP |
| `06_STITCH_SHELL/parser` | `ansi.py` |
| `06_STITCH_SHELL/history`, `completion` | persisted history, readline completion |
| `06_STITCH_SHELL/commands` | `commands.py` and `docs/COMMANDS.md` |
| `06_STITCH_SHELL/pty`, `session`, `process` | `session.py` |
| `02_BOOT_EXPERIENCE/splash` | `boot/` and the generated frames |
| `02_BOOT_EXPERIENCE/chain` | `terminal/bootchain.py`, `/etc/stitch/*.stitch` |
| `07_VFS` | `terminal/vfs.py`, `mount`/`umount`/`vfs`, `--vfs-root` |
