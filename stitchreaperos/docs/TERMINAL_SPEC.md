# StitchReaperOS terminal — specification (v0.4.0)

Status: implemented and tested. This document is the contract; the code is the
implementation, and `stitchreaperos/tests/` is the proof. `docs/COMMANDS.md` is
generated from the registry and checked by a test, so it cannot drift.

## 1. Model

A terminal is five things, and this implementation keeps them separate:

| concept | representation | file |
|---|---|---|
| **cell** | `Cell(ch, fg, bg, bold, dim, italic, underline, blink, reverse, strike, wide_tail)` | `terminal/screen.py` |
| **pen** | current SGR state, copied into every cell written | `terminal/screen.py` |
| **grid** | `rows × cols` of cells, plus a scrollback ring of full rows | `terminal/screen.py` |
| **cursor** | `(row, col)`, a deferred-wrap flag, and a saved position | `terminal/screen.py` |
| **screen state** | scroll region, alternate screen, cursor visibility, title | `terminal/screen.py` |

Rules that are deliberate, not incidental:

* **Deferred wrap.** Writing to the last column leaves the cursor there and sets
  `wrap_pending`; the *next* printable character wraps. This is what real VT
  terminals do and it is why a full-width line does not scroll early.
* **Line feed does not return the carriage.** `\n` moves down; `\r` returns to
  column 0. The PTY's `ONLCR` turns a child's `\n` into `\r\n`, so programs see
  ordinary behaviour, while the model stays correct for raw output.
* **Wide characters occupy two cells.** The second cell is marked `wide_tail` and
  skipped when reading text. Combining marks attach to the preceding cell.
* **Scrollback only grows from a full-screen scroll.** Scrolling inside a region
  (a pager, a progress UI) must not pollute history.
* **Resize keeps the cursor visible.** Lines above the cursor are dropped first,
  then from the bottom.

## 2. Parser

Incremental state machine with six states: ground, escape, CSI, OSC, a
DCS/APC/PM/SOS string state, and the shared ESC-exit for a terminated string
(plus the OSC-escape and charset sub-states). Incomplete input is buffered up to
4096 characters per sequence and resumed on the next read; a graphics string is
never buffered at all — only its 16-character introducer is kept, to name it in
the rejection count. Bytes are decoded with an
incremental UTF-8 decoder, so a multi-byte character split across reads is not
corrupted.

Implemented, and each one covered by a test:

| group | sequences |
|---|---|
| C0 | BEL, BS, HT, LF, VT, FF, CR (SO/SI ignored: the model is Unicode) |
| ESC | `7` save, `8` restore, `D` index, `E` next line, `M` reverse index, `c` reset, `\` ST |
| cursor | `A B C D E F G H f d \`` |
| erase/edit | `J` (0,1,2,3), `K` (0,1,2), `L M P @ X` |
| scroll | `S T r` (region), `s u` (save/restore) |
| colour | SGR 0–9, 21–29, 30–37/39, 40–47/49, 90–97, 100–107, `38;5`, `48;5`, `38;2`, `48;2`, and the colon form `38:2::r:g:b` |
| reports | `n` (DSR 5 and 6), `c` (DA → VT102 identity) |
| modes | `?25` cursor, `?47/?1047/?1049` alternate screen; `4` insert mode (IRM); `?1000/?1002/?1003` mouse tracking and `?1005/?1006/?1015` encoding recorded by `MouseMode`; `?1 ?6 ?7 ?2004` accepted, with `?2004` forwarded to the paste filter |
| mouse | press, release, drag and wheel reports decoded to `MouseEvent` in SGR, X10 and urxvt forms; forwarded unchanged only when the child enabled tracking, otherwise `decode_and_strip` keeps them out of the child's input stream. Malformed and split reports are safe |
| pointer | the interactive glass enables host `?1000/?1006` at start and releases it on exit. When no child claims the mouse, `Pointer` scrolls the scrollback on the wheel (three rows a notch) and builds a drag or word selection that the frame paints; when the child claims it, local handling stops at `"claimed"` and the report is forwarded |
| links | OSC 8 records the target on every cell it wraps; closing the link clears it. Length, control characters and scheme are checked (`http/https/mailto/ftp/ftps/file`); anything else is counted in `Screen.links_rejected` and never stored |
| graphics | DCS (sixel), APC (kitty), PM, SOS and OSC 1337 are consumed to ST/BEL and counted in `Screen.graphics_ignored` (`sixel`, `kitty`, `dcs`, `apc`, `pm`, `sos`, `iterm`); none reaches the grid |
| tabs | HT to the next stop, `ESC H` sets a stop at the cursor, `CSI g` clears it (`3` clears all), `CSI Z` moves backward |

Bracketed paste (DEC 2004) is handled above the parser by
`terminal/paste.py`: the emulator strips the markers and folds the block to one
line before the child sees it, so a multi-line paste cannot execute as several
commands. The parser itself only records the mode.

Not implemented, therefore dropped rather than half-applied: origin mode
semantics, character-set designation, actual image decoding (sixel, kitty and
inline images are recognised, counted and rejected, not drawn).

**Replies** (DSR, DA) go back through a callback wired to the session's write.

## 3. Session

`terminal/session.py` is the only production owner of PTY allocation.
`scripts/check_terminal_ownership.py` scans live Python with the AST and
native/script sources lexically; it fails on `import pty`, `openpty`, `forkpty`,
`posix_openpt`, `login_tty`, `TIOCSCTTY` or `node-pty` outside
`stitchreaperos/`. Tests inside the package may allocate a PTY to drive a real
child. Frozen snapshots, imported corpora and build output are skipped as
evidence.

`open_session(argv)` returns a `PtySession` on POSIX and a `PipeSession`
elsewhere. The PTY path allocates a master/slave pair, sets the window size,
starts the child in its own session, closes the slave in the parent, and reads
the master on a daemon thread into a locked buffer.

Contract:

* `write(bytes)` — keys and replies to the child. Safe after exit (no raise).
* `drain() -> bytes` — everything read since the last call, in order.
* `resize(rows, cols)` — updates `TIOCSWINSZ` and delivers SIGWINCH to the
  child explicitly. The child is started with `start_new_session=True`, so it
  has no controlling terminal from which the kernel would signal it; the
  ioctl alone changes the size but does not wake a pager or prompt.
* `poll() -> int | None` — exit status, or `None` while running.
* `tty` — `True` only when the child really has a terminal.

The emulator passes `TERM=xterm-256color`, `COLORTERM=truecolor` and
`TERM_PROGRAM=stitchrip` unless the host already set them, because those are the
capabilities it actually implements. A child is never told it has a terminal it
does not have.

`--transcript FILE` writes the child's byte stream verbatim, before parsing, so
the file can be fed back through `AnsiParser` to reproduce the screen.

## 4. Renderer

`render_ansi(screen)` produces one full frame: home the cursor, one style run per
stretch of identical cells, erase to end of line, newline between rows, then the
cursor position and visibility, then reset. Full-frame redraw is intentional at
this size: a diff engine is an optimisation for a busier application, and a wrong
diff is a corrupted screen.

Style runs are emitted as complete SGR sequences per cell (`\x1b[0m` at the end
of each row), so no attribute can leak across a row boundary.

`render_ansi(screen, offset=..., selection=...)` is the interactive frame. A
non-zero `offset` paints the scrollback instead of the live grid (rows are
clipped or padded to the current width, and the cursor is hidden); a selection
is drawn in reverse video and mapped through the same offset, so the highlight
stays on its text instead of on whatever now occupies that row number. The
frame is always exactly `rows × cols` cells.

## 5. Command layer

A command is a `Command(name, handler, summary, usage, group, aliases, detail,
accepts_stdin)` registered by decorator in `terminal/commands.py`. The registry is
the only list: `help`, `apropos`, completion and the generated reference read it.

### Dispatch

One line passes through, in order:

1. **History expansion** — a leading `!n` or `!!`, replaced and echoed.
2. **Alias expansion** — up to 16 substitutions, cycle-safe; the first word only.
3. **Pipeline split** — unquoted `|` divides stages. A line containing an
   unquoted `;`, `&`, `>`, `<` or a backtick is not split and goes to step 6.
4. **Word expansion** — inside each stage, `$NAME`, `${NAME}`, `$?`, `$$`, `$#`,
   `$0`–`$9`, `$@`, `$*` and a leading tilde are expanded without `eval`.
   Single quotes are literal, double quotes allow variables but not field
   splitting, and a backslash protects the next character.
5. **Builtin** — `canonical(name)` into `COMMANDS`; every stage's stdout is
   captured as text and becomes the next stage's stdin.
6. **Host shell** — `sh -c`, inherited stdio, real return code, for lines with
   shell operators and for pipelines made only of external programs.

Builtins never call `sys.exit`; they return a status. `exit` sets `should_exit`
and `exit_status`, and the run loop reports the last status. `exec` is the one
builtin that replaces the process: it resolves alias → builtin → PATH, refuses
the first two, and calls `os.execvpe` for an external command so the exit status
is the child's.

### Pipelines

* **All-builtin** stages run in memory: output is captured in a `StringIO` and
  passed as text to the next handler. Chains of any length work
  (`calc 6*7 | calc | calc`).
* **Mixed** stages also run stage by stage, in any order and any length. An
  external stage is run with `subprocess.run(capture_output=True)`, its stdout
  fed forward and its stderr shown on the terminal; the last stage owns the exit
  status. `printf 'a\nb\n' | wc -l | calc` is a three-stage example.
* **Pure external** pipelines are handed to `sh` unchanged, preserving job
  control and full-screen programs.
* Colour and Unicode survive a pipeline because stages exchange text, not cells.
* An external stage inside a mixed pipeline is not interactive: it sees a pipe,
  not a terminal. Full-screen programs belong in a pure external pipeline or a
  direct call.

### Scripts

`source FILE [args ...]` (alias `.`) reads UTF-8, skips blank lines and lines
whose first non-space character is `#`, executes the rest through the same
dispatcher, prints `file:N: status N` for a failing line, returns the last
status, refuses a file already being sourced, and refuses nesting deeper than 8.
Arguments become `$1`, `$2`, ... for the duration of the file; `$0` is the file,
`$#` is the count, and both are restored when it returns. `shift [n]` drops
leading arguments. `return [status]` leaves the current sourced file only; it is
refused outside one. `source --strict` stops at the first failing line and says
it stopped; normal mode reports the line and continues.

### Boot chain

The chain is the five stages the splash advertises:
`FIRMWARE → KERNEL → VFS → SESSION → SHELL`. At interactive startup, StitchRIP
looks in `$STITCHRIP_BOOT_DIR` (default `/etc/stitch`) for `*.stitch` files whose
stems name a stage: `firmware.stitch`, `01-firmware.stitch`, `02-kernel.stitch`,
`03-vfs.stitch`, `04-session.stitch`, `05-shell.stitch`. Stage order, not
filename order, decides execution; an optional numeric prefix is only a
convention. A `.stitch` file that names no stage is reported as ignored rather
than run by accident, and a missing directory is a normal no-op on hosts
without an OS image.

Each stage runs through `source` with the stage name as `$1`, so it gets the
same parser, expansion, `test`/`read`, arguments and status rules as any other
script. The chain is strict: the first failing stage stops it, the status is
preserved, the remaining stages do not run, and the shell still reaches its
prompt with the failure reported. `boot --list [DIR]` shows the plan without
executing it; `boot --run [DIR]` runs it explicitly; `boot` with no option keeps
the v0.3.0 splash replay. `--boot-scripts DIR` and `--no-boot` control startup,
as does `STITCHRIP_BOOT=off`.

### VFS mounts

`terminal/vfs.py` provides a session-local namespace with two backends. A
**host mount** binds an existing host directory at an absolute virtual path; a
**memory mount** is an independent in-memory tree with no host path at all. The
longest matching mount point wins, so mounts can be layered. Paths are
normalized before lookup, `..` cannot climb above the virtual root, and a host
symlink whose target leaves the mount root is refused.

```text
mount                                   list mounts
mount SOURCE MOUNTPOINT [--read-only]   bind a host directory
mount --memory MOUNTPOINT [--read-only] create a memory mount
umount MOUNTPOINT                       remove a mount (children block it)
vfs ls|cat|write|mkdir|remove|rmdir|resolve PATH
```

Read-only mounts refuse writes, mkdir and removal. A parent cannot be unmounted
while a child mount remains. `--vfs-root DIR` mounts a host directory at `/`
for the session, so `03-vfs.stitch` can establish a sandbox before later stages
run. Mounts are not persisted and there is no on-disk mount format.

The VFS is an explicit namespace, not a chroot. Existing shell file builtins
(`cd`, `page`, `source`, `test`, …) and external child processes still use host
paths; use `vfs` for virtual-tree operations. Wiring those builtins through the
table, and a real chroot/namespace for children, are separate limits recorded
below.

### History

Persisted at `$STITCHRIP_HOME/history` for interactive sessions only. Honours
`history_size`, `history_dedupe` and `history_ignore_space` (a leading space
suppresses the entry). `history -c` clears memory and file, `history -w` writes
now, `history -d N` removes one entry, `history -s LINE` appends without running
it, `history N` shows a tail, `!n` and `!!` replay. The same history is loaded
into readline when available.

### Audit and transcript

`log start` writes `logs/session-YYYYmmdd-HHMMSS.log`, one line per executed
command with `HH:MM:SS [status] command`. While the audit is running, external
stdout and stderr are teed: the child writes into a pipe, the bytes are shown on
the terminal as they arrive and recorded under a `|` gutter. A captured pipeline
stage is recorded after it completes. `--transcript` at the emulator level
remains the byte-accurate answer for the whole session.

### Variables and resolution

`set NAME=value` writes a session variable after validating the name; `set NAME`
prints it and marks it when it is also exported; `set` lists the session
variables sorted. `unset NAME` validates and removes both the session and
exported copies. `env` shows only exported variables, and `export NAME` promotes
a session variable. `type` and `which` resolve alias → builtin → PATH, print the
source, and print the absolute path for an executable found on PATH. `-a`
prints every resolution, including every PATH match, in order.

`read [-r] [-p PROMPT] [NAME ...]` reads one line from the previous pipeline
stage or the terminal. The last name receives the rest of the line; `-r` keeps
backslashes literal. EOF returns 1. `test`/`[` evaluates file, string and
integer conditions; `!`, `-e/-f/-d/-r/-w/-x/-s/-L/-p/-S/-b/-c/-t`, `-z`, `-n`,
`-v`, `=`, `!=` and `-eq/-ne/-lt/-le/-gt/-ge` are supported, and bad operands
return 2. `pushd`, `popd` and `dirs [-c]` maintain a per-session directory stack.

`alias` lists sorted, accepts `alias --remove NAME`, and refuses a value that
would create a cycle. `time --json` emits one JSON object with `command`,
`status`, `real_s`, `user_s`, `sys_s` and the captured `output`; without `--json`
the human timing line still goes to stderr. An unknown command returns 127 and,
when a close name exists, prints the nearest registry names.

### v0.2.1 batch

| # | behaviour | proof |
|---|---|---|
| 1 | mixed pipelines of arbitrary length | `TestMixedPipelines` |
| 2 | audit tees external stdout/stderr | `TestAuditOutput` |
| 3 | escaped and quoted path completion | `TestEscapedCompletion`, PTY probe |
| 4 | `type`/`which` resolution source and absolute path | `TestResolutionSources` |
| 5 | validated `set`/`unset`, exported-only `env` | `TestVariables` |
| 6 | sorted `alias`, `--remove`, refused cycles | `TestAliasRemoveAndCycles` |
| 7 | `source --strict` and numbered failures | `TestSourceStrict` |
| 8 | `exec` replaces the process, status preserved | `TestExec` |
| 9 | edit-distance suggestions and group hints | `TestSuggestions` |
| 10 | `time --json` | `TestTimeJson` |
| 11 | SIGWINCH mid-pager, bracketed paste as one line | `TestResizeMidCommand`, `test_paste`, `test_app` |
| 12 | `caps`/`doctor` report paste, signals, effective depth | `TestCapsAndDoctorFields` |

### v0.3.0 batch

| # | behaviour | proof |
|---|---|---|
| 13 | quote-aware variables, `$?`, `$#`, positional names, tilde | `TestExpansion`, PTY probe |
| 14 | `pushd`/`popd`/`dirs` directory stack | `TestDirectoryStack` |
| 15 | `test`/`[` file, string and integer conditions | `TestTestAndRead` |
| 16 | `read` from a pipeline or terminal, `-r` and EOF | `TestTestAndRead` |
| 17 | `history -d` and `history -s` | `TestHistoryEditing` |
| 18 | `source` arguments, `shift`, `return` and restoration | `TestSourceArguments`, PTY probe |
| 19 | `which -a` / `type -a` report every resolution | `TestResolutionAll` |
| 20 | `time --repeat N` with per-run JSON and mean/spread | `TestTimeRepeat` |
| 21 | display-width layout for wide and combining characters | `TestDisplayWidth` |
| 22 | pasted control bytes and escapes are stripped | `test_paste.TestNormalizeBlock`, PTY paste tests |
| 23 | `doctor --json` keeps states, details and fixes | `TestDoctorJson` |
| 24 | pager wraps long and ANSI-coloured lines without miscounting | `TestPagerWrapping` |
| 25 | `fetch` trims facts and drops its logo when height is short | `TestFetchHeight` |

## 6. Adaptability

`terminal/caps.py` measures once and returns an immutable `Caps`. All adaptive
behaviour reads it; `caps` prints it and `doctor` explains it.

| fact | rule |
|---|---|
| colour depth | `STITCHRIP_COLOUR` override → `NO_COLOR` → `TERM=dumb` → not a tty → `COLORTERM=truecolor/24bit` → 256-capable `TERM`/`TERM_PROGRAM` → 16 |
| glyphs | `STITCHRIP_UNICODE` override → `TERM=dumb` → non-UTF-8 encoding → not a tty → Unicode |
| size | the real window, re-read at each prompt and on SIGWINCH; fallback 80×24 |
| readline | import probe, never assumed |
| paste | `STITCHRIP_PASTE` → non-tty/`dumb` → `bracketed` (DEC 2004) |
| paste safety | DEC 2004 block → strip markers, control bytes and escape sequences, fold newlines, cap nothing silently |
| width | `terminal/text.py` counts cells: 2 for East Asian wide, 0 for combining, 0 for ANSI; tables, prompt, help and pager use it |
| signals | the named signals this host can deliver, including SIGWINCH |
| effective depth | the depth actually used for output after overrides and `NO_COLOR` |
| platform | Windows / Termux / WSL / Android / other |

Every decision carries a human-readable reason (`depth_reason`,
`unicode_reason`), so an unexpected monochrome session is explainable.

### Palettes

A palette declares eight roles (`user path accent dim error ok warn info`) and a
colour per role. `theme.render(spec, depth)` emits escapes for the depth:
truecolour (`38;2`), 256 (`38;5`), 16 (`30–37/90–97`), or none. `theme auto`
chooses mono at depth 1 and the default otherwise. Shipped: `prism`, `ember`,
`matrix`, `ice`, `synth`, `ash`, `mono`.

### Prompt

Modes `auto · full · short · minimal`. `auto` is full at ≥72 columns, short at
≥40, minimal below; a mode that would not fit is downgraded. The visible text is
measured against the real width and truncated from the left if still too long.
When readline is present and the session is interactive, each escape sequence in
the prompt is wrapped in `\001…\002`; the visible text stays outside the
markers so readline measures the prompt's real width.

### Pager

`page` reads a file or pipeline text. Captured output is catted. In a terminal it
shows `height - 2` lines per screenful with an inverse `NN% space/enter/q` line;
space, enter and `n` continue, `q`/Esc stops. It re-measures `rows` before every
screenful, so a SIGWINCH delivered while the pager is waiting changes the next
page size instead of waiting for the next command. Lines longer than the window
are wrapped by display width through `terminal/text.py`; ANSI sequences are not
counted as columns. It never claims a one-line scroll mode it cannot implement
correctly.

### Completion

Installed only when readline exists. Completes: command names and aliases (first
word), palette names after `theme`, prompt modes after `prompt`, action and key
names after `config`, environment names after `export`/`unset`/`env`, `$VAR`
names after `$`, and paths after `cd`, `source`, `page`, `hash`, `dump`, `banner`.
Paths with spaces are completed as `my\ file.txt`; a path begun with `'` or `"`
keeps that quote style and is completed as `'dir with space/'` instead. Readline's
line buffer supplies context; the word being completed supplies the prefix, and
the part readline already has on screen is not inserted twice.

### Configuration

JSON at `$STITCHRIP_HOME/config.json`, else `%APPDATA%/stitchrip`, else
`$XDG_CONFIG_HOME/stitchrip`, else `~/.config/stitchrip`, else
`$PWD/.stitchrip`. Keys: `palette`, `prompt`, `glyphs`, `colour`,
`history_size`, `history_ignore_space`, `history_dedupe`, `audit`, `aliases`.
Every key has a default and a validator. Saves are write-then-`os.replace`.
Unknown keys and wrong types are reported, not fatal. A file that is not valid
JSON is moved to `config.corrupt-<epoch>` before the next save.

## 7. Boot frames

`BootSpec` fixes everything that must not move: size, title, subtitle, version,
stages, log lines, margins, bar geometry, scanline flag. `render(spec, progress,
stage, prompt)` draws integers only. `build(dir, spec, frames)` writes PNGs plus
`manifest.json`:

```json
{"generator": "stitchreaperos.boot.frames",
 "spec": {"width": 1280, "height": 720, "title": "STITCHREAPEROS", "...": "..."},
 "frames": [{"index": 0, "file": "boot_000.png", "progress": 0.0,
             "stage": 0, "prompt_visible": false, "sha256": "…"}]}
```

Guarantees, each with a test:

1. **Byte-identical rebuilds** for the same spec and frame count.
2. **Exact centring** — text is placed at `(width - text_width) // 2`.
3. **No partial cells** — at 100% the bar touches both borders.
4. **Stability** — the top 40% is byte-identical between first and last frame.
5. **Layout validation** — impossible layouts raise instead of drawing.

PNG is written directly (IHDR/IDAT/IEND with zlib), filter type 0, no alpha.

## 8. Verification matrix

| claim | test |
|---|---|
| child really has a terminal | `test_session.test_child_sees_a_terminal` |
| one PTY authority | `test_terminal_ownership`; `scripts/check_terminal_ownership.py` |
| keys reach the child | `test_session.test_input_reaches_the_child` |
| sequences are interpreted | `test_ansi` (all groups), `test_app.test_escape_sequences_are_interpreted_not_printed` |
| cursor addressing through a PTY | `test_app.test_cursor_addressing_works_through_a_pty` |
| resize keeps content and cursor | `test_screen.test_resize_*`, `test_app.test_resize_*` |
| child is told the real TERM | `test_app.test_child_is_told_it_has_a_colour_terminal` |
| transcript is replayable | `test_app.test_transcript_is_replayable_as_a_terminal_stream` |
| registry and docs cannot drift | `test_commands.TestRegistry`, `TestDocs` |
| every command has a behaviour test | `test_commands` (alias, source, calc, hash, dump, page, log, …) |
| pipelines capture and feed builtins | `test_commands.TestPipelines` |
| host pipelines still work | `test_commands.test_external_pipeline_still_reaches_the_host_shell` |
| colour depth rules | `test_caps.TestColourDepth` |
| glyph fallback | `test_caps.TestUnicode`, `TestCollapse` |
| prompt fits and adapts | `test_commands.TestThemeAndPrompt` |
| config is atomic and recovers | `test_config.TestDamagedFiles` |
| pager stops on q | `test_commands.TestPage` |
| mixed pipelines of any length | `test_commands.TestMixedPipelines` |
| audit tees external output | `test_commands.TestAuditOutput` |
| escaped-space path completion | `test_commands.TestEscapedCompletion` |
| alias, builtin, PATH resolution | `test_commands.TestResolutionSources` |
| variables and exported-only env | `test_commands.TestVariables` |
| alias cycles and --remove | `test_commands.TestAliasRemoveAndCycles` |
| source --strict stops and numbers lines | `test_commands.TestSourceStrict` |
| exec replaces the process and keeps the status | `test_commands.TestExec` |
| command-not-found suggestions | `test_commands.TestSuggestions` |
| time --json is machine-readable | `test_commands.TestTimeJson` |
| SIGWINCH mid-pager | `test_commands.TestResizeMidCommand` |
| paste is one line, split markers included | `test_paste`, `test_app.test_bracketed_paste_*` |
| caps/doctor expose paste, signals, effective depth | `test_commands.TestCapsAndDoctorFields` |
| variables, quoting and tilde expansion | `test_commands.TestExpansion`, PTY probe |
| directory stack | `test_commands.TestDirectoryStack` |
| test/read builtins | `test_commands.TestTestAndRead` |
| history editing | `test_commands.TestHistoryEditing` |
| source args, shift and return | `test_commands.TestSourceArguments`, PTY probe |
| every PATH match reported | `test_commands.TestResolutionAll` |
| repeated timing | `test_commands.TestTimeRepeat` |
| wide-character layout | `test_commands.TestDisplayWidth` |
| paste control sanitation | `test_paste` |
| doctor JSON | `test_commands.TestDoctorJson` |
| pager wrapping | `test_commands.TestPagerWrapping` |
| height-aware fetch | `test_commands.TestFetchHeight` |
| boot stages are ordered, strict and startup-visible | `test_bootchain.TestBootChain` |
| host/memory mounts, longest-prefix lookup, escapes and read-only writes | `test_vfs` |
| mount, umount and vfs commands, including boot-stage mounts | `test_vfs.TestVfsCommands` |
| mouse modes, encodings and malformed reports | `test_mouse` |
| drag selection, word selection, wheel scrollback and claimed-mouse handoff | `test_mouse.TestPointer` |
| reports are kept out of an unclaimed child, split reports held, Escape not delayed | `test_mouse.TestReportFiltering` |
| scroll-offset frame, selection paint, offset mapping, host mouse enabled and released in a PTY | `test_pointer_render` |
| OSC 8 links, unsafe schemes and split reads | `test_ansi.TestHyperlinks` |
| sixel, kitty, iTerm2 and generic string rejection | `test_ansi.TestGraphicsRejection` |
| every claimed `SUPPORTED` group has a conformance case | `test_conformance` |
| 256/truecolour frame renders byte-identically (ANSI and PNG digest) | `test_colour_regression` |
| wide and combining cells, overwrite halves, margin behaviour | `test_screen.TestWideAndCombining` |
| paste cannot inject links, graphics or C1 escapes | `test_paste.TestInjection` |
| `caps --json` schema keys are stable | `test_caps.TestSchema`, `test_commands` |
| `--commands` output equals the checked-in reference | `test_commands.TestDocs` |
| frames are crisp and stable | `test_boot` |

Run everything with:

```bash
python -m unittest discover -s stitchreaperos/tests -t .
```

## 9. Limits and open items

1. Readline redraw is exact for StitchRIP's own prompt, including a command of
   three or more visual rows, because the prompt marks only its escape
   sequences invisible. A child that brings its own prompt longer than the
   window (a foreign shell's `PS1`) can still redraw badly: GNU readline
   assumes a one-line prompt and StitchRIP cannot shorten another program's.
2. An external stage in a mixed pipeline sees a pipe, not a terminal, and cannot
   run a full-screen program; that belongs in a pure external pipeline.
3. Mouse reports are decoded for the host. When no child claims the mouse, the
   local `Pointer` offers wheel scrollback and drag/word selection, the frame
   paints the selection in reverse video, and a copy is done through
   `Terminal.selection_text`. There is no clipboard integration and no OSC 52:
   the selection is visible and readable, not copied to the host clipboard.
   A selection is held in live-grid coordinates: pressing the mouse returns the
   view to the live screen, so history cannot be selected by dragging (wheel
   scrolling during a drag moves the view but not the anchor).
4. Insert mode and tab stops are implemented; tab stops are session state, so
   `RIS` restores the eight-column grid and the alternate screen does not carry
   a separate set.
5. Bracketed paste needs a terminal that sends DEC 2004 markers; without them
   the shell can only treat input line by line. `caps` and `doctor` report which
   mode is active.
6. Graphics are rejected, not drawn: sixel, kitty and iTerm2 inline images are
   consumed and counted. OSC 8 links are tracked and re-emitted as OSC 8, which
   means a terminal without link support still shows the label but no link.
7. VFS mounts are an explicit namespace: existing file builtins and external
   child processes still use host paths. There is no chroot/namespace isolation,
   no persistence and no on-disk mount format; a memory mount is process-local.
   `mount` takes precedence over the host `mount` command; invoke `/bin/mount`
   when the host tool is intended.
8. Windows has no PTY path, so full-screen programs degrade; `doctor` says so.
9. Redirection and globbing are still the host shell's; a builtin line with
   `>` or `<` is handed to `sh` whole rather than half-parsed.
10. `read` splits on ordinary whitespace, not an `IFS` setting. `test` does not
    implement `-a`/`-o` expression chaining or the `<`/`>` string operators,
    because those collide with the dispatch layer's shell-operator rule.
11. The boot chain runs at interactive startup only, not for `-c` lines or
    piped input. It recognises stage-named `.stitch` files; other `.stitch`
    files are listed as ignored rather than executed. There is no bootloader
    menu, timeout or recovery shell. The VFS stage is a normal script stage, but
    it can call `mount`/`vfs` and those mounts remain in the session.
12. The terminal-ownership guard is static. Python is parsed, so comments and
    strings are not false positives, and C/C++/C#/Kotlin/Swift/Rust/Go/GDScript/
    shell/JavaScript/TypeScript sources are checked for named allocation
    primitives. It cannot inspect the internals of an opaque native library or
    a runtime-loaded extension; no dynamic sandbox proves the absence of a
    second PTY.
