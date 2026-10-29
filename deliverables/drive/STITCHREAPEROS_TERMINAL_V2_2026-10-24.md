# STITCHREAPEROS — StitchRIP terminal v0.2.0
## 25 upgrades: the command layer and adaptability

**2026-10-24 · second engineering pass on the shell**

> **Superseded in part by
> [`STITCHREAPEROS_TERMINAL_V3_2026-10-24.md`](STITCHREAPEROS_TERMINAL_V3_2026-10-24.md).**
> V3 fixes the mixed-pipeline, audit-output, escaped-path and bracketed-paste
> limits recorded at the end of this report, and adds `set`, `exec` and the
> v0.2.1 capability fields. The 25 upgrades below remain accurate as the v0.2.0
> record.

Version 0.1.0 proved the glass: a cell grid, a VT parser, a PTY session and a
shell. This pass builds the layer a user actually lives in — **34 commands, real
dispatch semantics, and a shell that measures the terminal instead of assuming
it**. Nothing here is a mockup: every command runs against the real filesystem
and real child processes, and the screenshots are captured from a live PTY.

Workspace: `stitchreaperos/` · Spec: `stitchreaperos/docs/TERMINAL_SPEC.md` ·
Reference: `stitchreaperos/docs/COMMANDS.md` (generated from the registry) ·
Tests: **248 passing** · Artifacts: `deliverables/stitchreaperos/terminal/`.

![wide session](../stitchreaperos/terminal/shell_v2_wide.png)

## 1. The 25 upgrades

### Command architecture

| # | upgrade | where | evidence |
|---|---|---|---|
| 1 | Command registry with name, aliases, group, usage, summary and detail; `help`, `apropos`, completion and docs all generated from it | `terminal/commands.py` | `TestRegistry`, `TestDocs` (docs are byte-compared to the registry) |
| 2 | Aliases with expansion, cycle guard, persistence and `alias`/`unalias` | `commands.py`, `shell.py` | `TestAliases` |
| 3 | In-memory pipelines between builtins; external stages stay with `sh` | `shell.py` | `TestPipelines` |
| 4 | `source` scripts with comments, blank lines, nesting guard, last-status return | `shell.py` | `TestSource` |
| 5 | `type` / `which` with truthful resolution: alias → builtin → PATH | `commands.py` | `TestResolution` |
| 6 | `export` / `unset` / `env`, children inherit the session environment | `commands.py` | `TestEnvironment` |
| 7 | `time`: wall clock plus user/system from the OS, status preserved, output on stderr | `commands.py` | `TestTime` |
| 8 | `calc`: AST arithmetic, no `eval`, node/exponent/length caps | `commands.py` | `TestCalc` (10 cases, including `__import__`) |
| 9 | `hash`: streaming sha256/sha1/sha512/md5, file or pipeline | `commands.py` | `TestHashAndDump` |
| 10 | `dump`: hex + ASCII gutter, 4/8/16 bytes per line by width | `commands.py` | `test_dump_width_adapts` |

### Adaptability

| # | upgrade | where | evidence |
|---|---|---|---|
| 11 | `caps.py` probe: tty, size, TERM, COLORTERM, depth, encoding, Unicode, readline, platform, with a stated reason for each decision | `terminal/caps.py` | `test_caps` (20 cases) |
| 12 | Palettes rendered per depth (truecolour / 256 / 16 / none), `theme auto` | `terminal/theme.py` | `test_palette_renders_per_depth` |
| 13 | Complete Unicode and ASCII glyph sets, used by reports, prompts and art | `caps.py`, `doctor`, `fetch`, `keys` | `TestUnicode`, `TestCollapse` |
| 14 | Responsive prompt: full / short / minimal, re-measured each time, never wraps | `shell.prompt` | `TestThemeAndPrompt` |
| 15 | `doctor`: 9 checks with fixes, exit 1 only on real failure | `commands.py` | `test_doctor_*` |
| 16 | `fetch`: system card using the boot font; logo dropped below 60 columns | `commands.py` | `test_fetch_*` |
| 17 | Config at `$STITCHRIP_HOME/config.json`: atomic writes, corrupt-file quarantine, unknown keys reported | `terminal/config.py` | `test_config` (18 cases) |
| 18 | Persistent history, dedupe, ignore-leading-space, `-c`/`-w`, `!n` and `!!` | `shell.py` | `TestHistory` |
| 19 | `keys`: readline bindings and emulator keys, honest when readline is absent | `commands.py` | `test_keys_*` |
| 20 | `page`: pager for files and pipeline text, height-aware, `q` to quit | `shell.page` | `TestPage` |
| 21 | `banner`: text drawn in the same 5×7 font as the splash | `commands.py` | `TestBannerAndKeys` |
| 22 | Audit log for commands/statuses, plus replayable raw-byte emulator transcript | `AuditLog`, `app.Terminal` | `TestLog`, `test_transcript_*` |
| 23 | Readline completion for commands, aliases, palettes, prompt modes, config keys, env names, `$VAR` and paths | `shell.complete` | `TestCompletion` |

### Verification and delivery

| # | upgrade | evidence |
|---|---|---|
| 24 | Tests for every command and adaptive path; 77 → **248** tests, all passing | `python -m unittest discover -s stitchreaperos/tests -t .` |
| 25 | Generated command reference, README/spec at 0.2.0, two captured sessions | `docs/COMMANDS.md`, `docs/TERMINAL_SPEC.md`, PNGs below |

## 2. The command set

34 commands in four groups. Everything not in this table runs in the host shell
with inherited stdio, so `ls`, `grep`, `git`, `vim`, pipes and job control are the
real programs.

| group | commands |
|---|---|
| core | help, apropos, alias, unalias, type, which, history, exit |
| session | cd, pwd, echo, export, unset, env, source, prompt, theme, config, log |
| system | ver, status, about, caps, doctor, fetch, keys, boot, clear |
| tools | time, calc, hash, dump, banner, page |

Semantics worth stating precisely:

* **Dispatch order** is history expansion → alias expansion → builtin → host
  shell. A builtin returns a status; nothing calls `sys.exit`.
* **Pipelines** are parsed on unquoted `|` only. A line containing an unquoted
  `;`, `&`, `>`, `<` or a backtick is not split: it goes to `sh` whole. All-
  builtin pipelines run in memory. `producer | page` is the one mixed form the
  shell owns; every other mixed line is the host shell's.
* **`source`** returns the last status and prints `file:line: status N` for a
  failure, so an OS boot script can be debugged rather than guessed at.
* **`log`** is an audit, not a screen recorder. `--transcript` is the byte-
  accurate answer and replays through the parser; a test proves it.
* **`calc`** parses to an AST and walks only arithmetic nodes. Attribute access,
  strings, unknown names, calls to non-whitelisted functions, exponents above
  1024 and expressions above 200 characters are refused with a message, not a
  traceback.
* **`page`** reserves one row for its prompt and pages `height - 2` lines. It
  does not pretend to implement a one-line scroll mode.

## 3. Adaptability: how each decision is made

| decision | rule (first match wins) |
|---|---|
| colour depth | `STITCHRIP_COLOUR` → `NO_COLOR` → `TERM=dumb` → not a tty → `COLORTERM=truecolor/24bit` → 256-capable TERM → 16 |
| glyphs | `STITCHRIP_UNICODE` → `TERM=dumb` → non-UTF-8 stream → not a tty → Unicode |
| prompt | auto: full ≥72 cols, short ≥40, minimal below; downgraded if the chosen form would not fit |
| tables | aligned when they fit, stacked `label: value` when they do not |
| `dump` | 16 bytes/line at ≥80 cols, 8 at ≥50, 4 below |
| `fetch` | logo at ≥60 cols, facts only below; logo uses the boot font |
| theme list | descriptions at ≥72 cols, names only below |
| help/theme summaries | clipped with `…` rather than wrapped mid-word |
| completion | installed only when readline imports; otherwise `keys` says so |
| config | `$STITCHRIP_HOME` → `%APPDATA%` → `$XDG_CONFIG_HOME` → `~/.config` → `$PWD/.stitchrip` |

`caps` prints the table with the reasoning text, so a monochrome surprise is
explained rather than mysterious:

```
colour   256 — TERM=screen-256color advertises 256 colours
glyphs   unicode — UTF-8 terminal
```

`doctor` turns the same facts into verdicts:

```
[ok] colour — truecolour — COLORTERM=truecolor
[warn] window size — 56x30 — narrow, prompt will shorten
       fix: resize to at least 80x24 for full tables
[ok] readline — available
9 checks · 7 ok · 1 warnings · 0 failed
```

## 4. Evidence

```
$ python -m unittest discover -s stitchreaperos/tests -t .
Ran 248 tests in 4.848s
OK
```

The count includes the original 77 terminal/boot tests (unchanged in intent) and
171 new ones. Two captures from a real PTY, not mockups:

![narrow session](../stitchreaperos/terminal/shell_v2_narrow.png)

The narrow image is the same shell at 56×30 with everything wide turned off: no
logo, stacked facts, whole path components in the prompt, clipped help summaries.

A replayable transcript:

```
$ python -m stitchreaperos.terminal --transcript session.log
```

`session.log` receives the child's bytes before parsing; feeding it to
`AnsiParser` reproduces the screen. This is how a bug report can carry the exact
stream instead of a screenshot.

## 5. Files

New:

```
stitchreaperos/terminal/caps.py         capability probe + glyph sets
stitchreaperos/terminal/theme.py        palette roles, rendered per depth
stitchreaperos/terminal/config.py       settings, atomic save, recovery
stitchreaperos/terminal/commands.py     34 commands + registry + reference
stitchreaperos/tests/test_caps.py
stitchreaperos/tests/test_config.py
stitchreaperos/tests/test_commands.py
stitchreaperos/docs/COMMANDS.md         generated, test-locked
deliverables/stitchreaperos/terminal/shell_v2_wide.png
deliverables/stitchreaperos/terminal/shell_v2_narrow.png
```

Changed:

```
stitchreaperos/terminal/shell.py       dispatch, pipelines, prompt, history, pager, completion
stitchreaperos/terminal/app.py         advertised child TERM; --transcript
stitchreaperos/terminal/snapshot.py    shares the theme's colour tables
stitchreaperos/boot/font.py            solid/half block glyphs (terminal art no longer boxes)
stitchreaperos/tests/test_shell.py     isolated config/home per test
stitchreaperos/README.md               command set, adaptability, limits
stitchreaperos/docs/TERMINAL_SPEC.md   0.2.0 contract
```

## 6. Limits, stated rather than hidden

1. Mixed pipelines other than `producer | page` are the host shell's; a builtin
   cannot sit downstream of `ls`.
2. The audit records commands and statuses, not external program output.
3. Path completion does not escape spaces.
4. Readline repaint of a command longer than one visual line can still leave
   fragments; short commands and full-screen programs are unaffected.
5. Mouse reporting, bracketed paste, insert mode and tab stops remain parsed-and-
   ignored or unimplemented, as listed in `ansi.SUPPORTED`.
6. Windows has no PTY path, so `top`-class programs degrade; `doctor` says so.
7. No VFS yet: the shell uses the real filesystem. That is the next layer, with
   the OS scripts.

## 7. Where this goes next

The command layer is the contract the StitchReaperOS scripts need: `source`,
exit statuses, a real environment, aliases, a pager and a config file. The next
engineering pass is the **boot script chain** (`/etc/stitch/*.stitch`) that the
splash already advertises — `FIRMWARE → KERNEL → VFS → SESSION → SHELL` — followed
by the VFS mount abstraction the RPG sandbox needs.

| Drive layer | now filled |
|---|---|
| `06_STITCH_SHELL/commands` | registry + 34 builtins + generated reference |
| `06_STITCH_SHELL/history`, `completion` | persistent history, readline completion |
| `06_STITCH_SHELL/config` | `config.py`, `$STITCHRIP_HOME` |
| `06_STITCH_SHELL/pager`, `session` | `page`, audit, transcript |
| `07_VFS` | still empty — next |
