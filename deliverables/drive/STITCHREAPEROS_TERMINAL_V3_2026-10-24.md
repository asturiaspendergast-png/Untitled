# STITCHREAPEROS — StitchRIP terminal v0.2.1
## 12 upgrades: mixed pipelines, audit output, completion, and paste

> **Extended by
> [`STITCHREAPEROS_TERMINAL_V4_2026-10-24.md`](STITCHREAPEROS_TERMINAL_V4_2026-10-24.md).**
> V4 adds the remaining 13 command/adaptability upgrades (items 13–25),
> including expansion, source arguments, `test`/`read`, display width, pager
> wrapping and `doctor --json`. This report remains the accurate v0.2.1 record.

**2026-10-24 · third engineering pass on the shell**

This pass extends the command layer and the capability probe. It does not
redesign either: the registry, dispatch order, `Caps` probe and PTY session from
v0.2.0 are the same structures, now carrying the semantics below.

Workspace: `stitchreaperos/` · Spec: `stitchreaperos/docs/TERMINAL_SPEC.md` ·
Reference: `stitchreaperos/docs/COMMANDS.md` (generated from the registry) ·
Tests: **331 passing** · Version: **0.2.1** · Artifacts:
`deliverables/stitchreaperos/terminal/`.

![wide session, 120×22: mixed pipelines, resolution, variables, JSON timing](../stitchreaperos/terminal/shell_v3_wide.png)

## 1. The 12 upgrades

Every item below is implemented. No item was dropped.

| # | upgrade | behaviour | evidence |
|---|---|---|---|
| 1 | Mixed pipelines | Any order and any length: external → builtin → external → builtin. A captured external stage's stdout feeds the next stage; stderr goes to the terminal; the last stage sets the status. Pure external pipelines still go to `sh` whole. | `TestMixedPipelines`; PTY: `printf 'alpha\nbeta\ngamma\n' \| wc -l \| calc` → `3`, `calc 6*7 \| calc \| calc` → `42` |
| 2 | Audit output capture | While `log start` is active, external stdout **and** stderr are piped, streamed to the glass as they arrive, and recorded in the log under a `\|` gutter. Pipeline stages are recorded after they complete. | `TestAuditOutput` (stdout, stderr, live terminal output, no-newline flush) |
| 3 | Escaped/quoted completion | `page my\ f<TAB>` completes to `page my\ file.txt`; `cd 'dir<TAB>` completes to `'dir with space/'`; `cd "dir<TAB>` keeps double quotes. | `TestEscapedCompletion`; PTY probe typed a real Tab and executed `page my\ file.txt` |
| 4 | Resolution source | `type` and `which` resolve alias → builtin → PATH and say which one matched. PATH hits print the absolute path and `(PATH)`; direct paths print `(direct)`. | `TestResolutionSources`, including `which` for an alias and a builtin |
| 5 | Variables | `set NAME=value`, `set NAME`, `set` (sorted session variables); names are validated. `unset` validates too and removes both copies. `env` lists only exported variables; `export NAME` promotes one. | `TestVariables`, including invalid `set`/`unset` and non-exported `env` |
| 6 | Alias lifecycle | `alias` with no arguments lists sorted; `alias --remove NAME` removes and persists; self-aliases and cycles are refused before they can recurse. | `TestAliasRemoveAndCycles` |
| 7 | `source --strict` | Normal mode prints `file:N: status N` and continues; strict mode stops at the first failure, reports the line, and says `stopped by --strict`. | `TestSourceStrict` |
| 8 | `exec` | A single external command replaces the process image via `os.execvpe`; the parent sees the child's exit status. Builtins, aliases, missing names and captured-output sessions are refused with 126/127 and the shell stays alive. | `TestExec`; subprocess exits **7** for `exec sh -c 'exit 7'` |
| 9 | Unknown-command suggestions | `hlep` reports 127, prints `help`, and points at `help`/`apropos`. `help <unknown>` suggests the nearest command and names the groups. Nonsense gets no suggestion. | `TestSuggestions` |
| 10 | `time --json` | One JSON object with `command`, `status`, `real_s`, `user_s`, `sys_s`, and captured `output`. Human timing remains the default and still goes to stderr; the measured status is preserved. | `TestTimeJson`; PTY shows `calc '2**10'` → `1024`, status 0 |
| 11 | SIGWINCH and paste | SIGWINCH re-measures `Caps`; the pager re-reads `rows` before every screenful, so a resize mid-page changes the next page. Bracketed paste strips `200~`/`201~` (even split across reads), folds CR/LF to spaces, and executes one line. Newline folding also happens shell-side when readline has already removed the markers. | `TestResizeMidCommand`, `test_paste` (17 cases), `test_app.test_pager_repages_after_a_real_sigwinch`, `test_app.test_bracketed_paste_*`; PTY probe 100×30 → 70×24 |
| 12 | Caps/doctor fields | `--caps` is valid JSON with `paste`, `signals` and `color_depth_effective`; `doctor` has separate paste and resize checks with concrete fixes. | `TestCapsAndDoctorFields`; CLI JSON parsed with `json.load` |

## 2. Verification

Full suite:

```text
$ python -m unittest discover -s stitchreaperos/tests -t .
Ran 331 tests
OK
```

`docs/COMMANDS.md` was regenerated with
`python -m stitchreaperos.terminal.shell --commands`; `TestDocs` byte-compares
the checked-in file with the registry and passes.

### Real PTY probe

The narrow capture and the transcript below come from a real PTY
(`run_headless` at 70×26, no mock screen):

```text
.../workspace/chats/8c34f76425c3fa75a3290502$
.../workspace/chats/8c34f76425c3fa75a3290502$ cd /tmp/stitchrip-probe
/tmp/stitchrip-probe$ ver
StitchRIP 0.2.1 (StitchReaperOS)
python 3.12.3 · Linux 6.1.102
terminal truecolour colour · unicode glyphs · 70x26
/tmp/stitchrip-probe$ page my\ file.txt
completed-through-space
/tmp/stitchrip-probe$ echo paste-one echo paste-two
paste-one echo paste-two
/tmp/stitchrip-probe$ exit
```

That session demonstrates two new behaviours:

1. **escaped-space completion** — the line was typed as `page my\ f`, then Tab,
   and readline completed it to `page my\ file.txt`;
2. **bracketed paste** — a two-line block wrapped in `200~`/`201~` became one
   command, printed one line, and did not execute a second command.

A separate 100×30 PTY session resized to 70×24 and then ran `ver`; it reported
`70x24`, proving SIGWINCH reached the shell. More strictly, a third PTY session
opened a pager over 80 lines at 30 rows, resized to 10 rows while the pager was
waiting for a key, then pressed space. The next screenful was seven lines:

```text
line-27
line-28
line-29
line-30
line-31
line-32
line-33
```

That is the pager re-reading the new height mid-command, not a one-off size
report; `test_pager_repages_after_a_real_sigwinch` pins the same behaviour.

### Caps and doctor

```text
$ python -m stitchreaperos.terminal.shell --caps | ...
{'paste': 'plain', 'signals': ['SIGINT', 'SIGTERM', 'SIGHUP', 'SIGTSTP',
 'SIGCONT', 'SIGWINCH', 'SIGQUIT', 'SIGUSR1'],
 'color_depth_effective': 1, 'rows': 24, 'cols': 80}
```

The probe was run with stdout redirected, so `paste` is honestly `plain` and the
effective depth is mono. In a PTY the same fields become `bracketed`, truecolour
and the real size.

```text
[!] bracketed paste — plain — a pasted block arrives line by line
      fix: set STITCHRIP_PASTE=bracketed if the terminal supports 2004
[ok] resize signals — SIGWINCH available — pager and prompt re-measure
11 checks · 6 ok · 5 warnings · 0 failed
```

## 3. Screenshots

Wide, 120×22, from a real PTY:

![wide session](../stitchreaperos/terminal/shell_v3_wide.png)

It shows `which` resolving an alias, `type` resolving a builtin, a three-stage
mixed pipeline, a three-builtin pipeline, `set`/`env`/`export`/`env`, and the
JSON timing line.

Narrow, 70×26:

![narrow session](../stitchreaperos/terminal/shell_v3_narrow.png)

The prompt shortened itself to `/tmp/stitchrip-probe$`, the completion inserted
`my\ file.txt` without duplicating the escaped prefix, and the pasted block
stayed on one line.

## 4. Files changed in this pass

```
stitchreaperos/terminal/shell.py       mixed pipelines, resolution, resize hook, suggestions
stitchreaperos/terminal/commands.py    set/exec, which, alias remove/cycles, time --json, caps/doctor
stitchreaperos/terminal/caps.py        paste, signals, color_depth_effective
stitchreaperos/terminal/paste.py       new: DEC 2004 filter and line folding
stitchreaperos/terminal/session.py     explicit SIGWINCH on resize
stitchreaperos/terminal/app.py         paste filter wiring
stitchreaperos/tests/test_commands.py  tests for items 1,2,4-10,12
stitchreaperos/tests/test_paste.py     new: filter, splitting, CRLF, flush
stitchreaperos/tests/test_app.py       real-PTY mixed pipeline, paste, resize, pager SIGWINCH
stitchreaperos/tests/test_caps.py      new capability fields
stitchreaperos/__init__.py             package version 0.2.1
stitchreaperos/docs/COMMANDS.md        regenerated (test-locked)
stitchreaperos/docs/TERMINAL_SPEC.md   v0.2.1 contract and batch table
stitchreaperos/README.md               0.2.1 counts and limits
deliverables/stitchreaperos/terminal/shell_v3_wide.png
deliverables/stitchreaperos/terminal/shell_v3_narrow.png
```

## 5. Limits that remain

1. An external stage inside a mixed pipeline sees a pipe, not a terminal, so a
   full-screen program must be run directly or in a pure external pipeline.
2. Readline can still leave fragments when repainting a command longer than one
   visual line. This is unchanged from v0.2.0.
3. Mouse reporting is parsed and ignored; insert mode and tab stops are not
   implemented.
4. Bracketed paste needs a terminal that sends DEC 2004 markers. Without them,
   input is line-by-line; `caps` and `doctor` report `plain`.
5. Windows has no PTY path, so resize and full-screen programs degrade; `doctor`
   says so.
6. No VFS: the shell uses the real filesystem.

## 6. Where this goes next

The command layer now has the contracts an OS script chain needs: `source`
(with strict mode and line numbers), statuses, variables, aliases, `exec`,
pipeline stages in either direction, a pager that survives a resize, and an
audit that includes what external programs said. The next layer is the
`/etc/stitch/*.stitch` boot chain the splash advertises
(`FIRMWARE → KERNEL → VFS → SESSION → SHELL`).
