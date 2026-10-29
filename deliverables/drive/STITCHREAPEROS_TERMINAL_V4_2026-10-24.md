# STITCHREAPEROS — StitchRIP terminal v0.3.0
## 13 upgrades: expansion, script arguments, and a measured command layer

**2026-10-24 · fourth engineering pass on the shell**

> **v0.4.0 addendum at the end of this report.** The advertised
> `/etc/stitch/*.stitch` chain and the hybrid VFS mount layer are now
> implemented: 28 new tests since v0.3.0, 391 total.

This pass closes out the current 25-item command/adaptability batch: 12 items
landed in v0.2.1 and these are items 13–25. The registry, dispatch order, `Caps`
probe and PTY session are the same structures; the new work extends them rather
than replacing them.

Workspace: `stitchreaperos/` · Spec: `stitchreaperos/docs/TERMINAL_SPEC.md` ·
Reference: `stitchreaperos/docs/COMMANDS.md` (generated from the registry) ·
Tests: **391 at v0.4.0** (363 → 373 at v0.3.1; 18 VFS tests) · Version:
**0.4.0** · Commands: **46** · Artifacts:
`deliverables/stitchreaperos/terminal/`.

![wide session, 120×28: expansion, directory stack, source arguments, every PATH match, repeated timing](../stitchreaperos/terminal/shell_v4_wide.png)

## 1. The 13 upgrades

Every item below is implemented. No item was dropped.

| # | upgrade | behaviour | evidence |
|---|---|---|---|
| 13 | Quote-aware expansion | `$NAME`, `${NAME}`, `$?`, `$$`, `$#`, `$0`–`$9`, `$@`, `$*` and a leading `~`, `~user`, `~+`, `~-` expand without `eval`. Single quotes are literal; double quotes allow variables but not field splitting; `\$` is literal; an unterminated `${` is a parse error. | `TestExpansion`; PTY `echo hello $NAME` → `hello wide` |
| 14 | Directory stack | `pushd [dir]` (no argument swaps), `popd`, `dirs [-c]`; failed changes leave the stack intact. | `TestDirectoryStack`; PTY `pushd home/projects` → `dirs` shows both paths |
| 15 | `test` / `[` | File (`-e -f -d -r -w -x -s -L -p -S -b -c -t`), string (`-z -n`, `=`, `!=`), variable (`-v`) and integer (`-eq -ne -lt -le -gt -ge`) conditions; `!`; bad operands return 2. | `TestTestAndRead` |
| 16 | `read` | Reads from a pipeline or terminal; last name receives the rest of the line; `-r` keeps backslashes; `-p` prompt; EOF is status 1. | `TestTestAndRead`; pipeline `printf … \| read A B` |
| 17 | History editing | `history -d N` removes one numbered entry; `history -s LINE` appends without running it; both preserve the existing file/dedupe rules. | `TestHistoryEditing` |
| 18 | Script arguments | `source FILE [args ...]` sets `$0`, `$1…$9`, `$#`; `shift [n]` drops leading arguments; `return [status]` leaves only the current sourced file; all previous positional state is restored. | `TestSourceArguments`; PTY `source … alpha two\ words` → `args=2 first=alpha`, then `status=0` |
| 19 | Every resolution | `which -a` and `type -a` list alias → builtin → every PATH match, with source and absolute path. | `TestResolutionAll`; PTY lists both `/usr/local/bin/python3` and `/usr/bin/python3` |
| 20 | Repeated timing | `time --repeat N` runs the command N times; human output reports mean, count and min/max; `--json` adds `repeat`, `runs[]`, `total_s`, `min_real_s`, `max_real_s` and concatenated output. N is limited to 1–100. | `TestTimeRepeat`; PTY `time --repeat 2 calc 6*7` reports `2 runs` |
| 21 | Display-width layout | `terminal/text.py` counts cells (wide = 2, combining = 0, ANSI = 0). Tables, help, alias/set listings, prompt truncation and the pager use it. | `TestDisplayWidth`; CJK prompt stays inside 30 columns |
| 22 | Paste sanitation | Bracketed-paste content loses NUL/C0 controls, copied CSI/OSC escapes and tabs (tabs become spaces) before newlines fold to one line; markers are still stripped across reads. | `test_paste.TestNormalizeBlock`, `TestShellFallback`, existing split-marker tests |
| 23 | `doctor --json` | Emits a JSON array of `{state,label,detail,fix}`; status is 1 only when a check failed. | `TestDoctorJson`, including a mocked failure |
| 24 | Pager wrapping | Long lines are wrapped by display width before paging, including lines carrying ANSI colour; sequences are kept and not counted. Height is still re-measured per screenful. | `TestPagerWrapping` |
| 25 | Height-aware `fetch` | At short heights the logo is dropped and facts are trimmed with a `… N more facts at this height` line instead of running under the prompt. | `TestFetchHeight` |

## 2. Verification

Full suite:

```text
$ python -m unittest discover -s stitchreaperos/tests -t .
Ran 363 tests
OK
```

`docs/COMMANDS.md` was regenerated with
`python -m stitchreaperos.terminal.shell --commands`; `TestDocs` byte-compares
the checked-in file with the registry and passes. The registry now has 43
commands, including `pushd`, `popd`, `dirs`, `test`, `read`, `return` and
`shift`.

### Real PTY probe

The wide capture and this transcript come from a real PTY (`run_headless` at
120×28, no mock screen):

```text
/tmp/v4p$ set NAME=wide
/tmp/v4p$ echo hello $NAME
hello wide
/tmp/v4p$ pushd home/projects
/tmp/v4p/home/projects /tmp/v4p
/tmp/v4p/home/projects$ dirs
/tmp/v4p/home/projects /tmp/v4p
/tmp/v4p/home/projects$ source ../../boot.stitch alpha two\ words
boot=../../boot.stitch args=2 first=alpha
/tmp/v4p/home/projects$ echo status=$?
status=0
/tmp/v4p/home/projects$ which -a python3
/usr/local/bin/python3  (PATH)
/usr/bin/python3  (PATH)
/tmp/v4p/home/projects$ time --repeat 2 calc 6*7
42
42
real 0.000s  user 0.000s  sys 0.000s  status 0 · 2 runs · min 0.000s max 0.000s
/tmp/v4p/home/projects$ exit
```

That session exercises five of the new behaviours: expansion, the directory
stack, source arguments and `$#`/`$0`, `which -a`, and repeated timing. The
sourced file also runs `test -d .` and `return 0`, so items 15 and 18 are both
on the path. A second real PTY test in `test_app` sends `echo hello $NAME` and a
sourced file with arguments through the emulator and asserts the screen cells.

## 3. Screenshots

Wide, 120×28, from the PTY session above:

![wide session](../stitchreaperos/terminal/shell_v4_wide.png)

Narrow, 70×22, with the same expansion, stack, source arguments and `test`:

![narrow session](../stitchreaperos/terminal/shell_v4_narrow.png)

The narrow prompt shortened itself to `/tmp/v4p$` / `/tmp/v4p/home/projects$`;
the long `source` line is wrapped by the terminal, while the pager's own
wrapping is covered separately by `TestPagerWrapping`.

## 4. Files changed in this pass

```text
stitchreaperos/terminal/shell.py       expansion, positional state, resolve_all, width-aware prompt/page
stitchreaperos/terminal/text.py        new: display width, clip/pad, ANSI-aware wrapping
stitchreaperos/terminal/commands.py    pushd/popd/dirs, test, read, return, shift, history edit, -a, time repeat, doctor json, fetch height
stitchreaperos/terminal/paste.py       control-byte and escape-sequence sanitation
stitchreaperos/tests/test_commands.py  tests for items 13–21, 23–25
stitchreaperos/tests/test_paste.py     sanitation tests
stitchreaperos/tests/test_app.py       real-PTY expansion/source/status test
stitchreaperos/docs/COMMANDS.md        regenerated (test-locked, 43 commands)
stitchreaperos/docs/TERMINAL_SPEC.md   v0.3.0 contract and batch table
stitchreaperos/README.md               0.3.0 counts, command set and limits
stitchreaperos/__init__.py             package version 0.3.0
deliverables/stitchreaperos/terminal/shell_v4_wide.png
deliverables/stitchreaperos/terminal/shell_v4_narrow.png
```

## 5. Limits that remain

1. **Redirection and globbing are still the host shell's.** A line containing
   `>` or `<` is handed to `sh` whole; builtins do not redirect or glob. This is
   deliberate: a half-parsed redirect is worse than a delegated one.
2. **`read` uses ordinary whitespace**, not a configurable `IFS`. `test` does
   not chain with `-a`/`-o` or compare strings with `<`/`>` because those are
   dispatch-level shell operators.
3. **`"$@"` is a single joined string**, not an array of separately quoted
   arguments. `$1…$9`, `$#`, `$0` and `$*` have the documented, simple meanings.
4. **Pager width wrapping is applied when the pager opens.** Height is still
   re-read every screenful; a width change mid-page does not reflow text that
   has already been wrapped.
5. **Readline repaint** of a command longer than one visual line can still
   leave fragments; unchanged from v0.2.0.
6. **Mouse reporting, insert mode and tab stops** remain unimplemented;
   bracketed paste needs DEC 2004 markers from the terminal.
7. **VFS mounts are an explicit namespace**, not a chroot. Existing file
   builtins and child processes still use host paths; there is no persistence
   or on-disk mount format. Windows still has no PTY path, so resize and
   full-screen programs degrade; `doctor` says so.

## 6. Where this goes next

The command layer now has the script contract an OS boot chain needs:
`source FILE [args ...]`, `shift`, `return`, positional variables,
quote-aware expansion, `test`, `read`, a directory stack, and machine-readable
timing and diagnostics. The next layer is the advertised
`/etc/stitch/*.stitch` chain (`FIRMWARE → KERNEL → VFS → SESSION → SHELL`),
followed by the VFS mount abstraction the RPG sandbox needs.

Both of those items are now implemented: the chain in §7 and the hybrid VFS in
§8. The terminal's documented upgrade list is complete.

## 7. v0.3.1 addendum: the `/etc/stitch/*.stitch` boot chain

The item above was the first unfinished item in this report. It is now
implemented; the next item remains the VFS mount abstraction.

The chain is not a second shell and not a replay of the splash. At interactive
startup StitchRIP discovers stage-named files in `$STITCHRIP_BOOT_DIR` (default
`/etc/stitch`) and sources them in **stage order**, not filename order:

```text
firmware.stitch / 01-firmware.stitch
kernel.stitch   / 02-kernel.stitch
vfs.stitch      / 03-vfs.stitch
session.stitch  / 04-session.stitch
shell.stitch    / 05-shell.stitch
```

The optional numeric prefix is only a convention. Each stage receives its
lowercase name as `$1`; a `*.stitch` file that does not name a stage is listed
as ignored, never executed by accident. A missing directory is a no-op, so a
host without an OS image starts normally.

Execution is strict. The first failing stage stops the chain, preserves its
status, skips the remaining stages, and leaves the shell at its prompt with the
failure reported. `boot --list [DIR]` shows the plan without executing it;
`boot --run [DIR]` runs it explicitly; `boot` with no option retains the v0.3.0
splash replay. Startup is controlled by `--boot-scripts DIR`, `--no-boot`, or
`STITCHRIP_BOOT=off`.

### Verification

Full suite, run after regenerating the command reference:

```text
$ python -m unittest discover -s stitchreaperos/tests -t .
Ran 373 tests in 25.089s

OK
```

The 363-test v0.3.0 baseline is intact; the 10 additions are
`test_bootchain.TestBootChain`, covering discovery order, filename variants,
ignored files, a missing directory, stage arguments, strict failure, `--list`
without execution, `--run`, command errors, startup execution and disabling
startup. `docs/COMMANDS.md` was regenerated with
`python -m stitchreaperos.terminal.shell --commands`; a byte comparison
(`cmp`) exits 0 and `TestDocs` passes.

Explicit command run against a temporary five-stage chain:

```text
$ python -m stitchreaperos.terminal.shell -c 'boot --list /tmp/chain'
1  FIRMWARE  01-firmware.stitch
2  KERNEL    02-kernel.stitch
3  VFS       03-vfs.stitch
4  SESSION   04-session.stitch
5  SHELL     05-shell.stitch
-  ignored   notes.stitch (not a stage name)

$ python -m stitchreaperos.terminal.shell -c 'boot --run /tmp/chain'
boot chain /tmp/chain
1/5 FIRMWARE  01-firmware.stitch
FIRMWARE stage=firmware
...
ok boot: 5 stage(s) completed

$ # VFS replaced with `return 7`
$ python -m stitchreaperos.terminal.shell -c 'boot --run /tmp/chain'
...
3/5 VFS  03-vfs.stitch
VFS failed with status 7
boot: stopped after 3 of 5 stage(s)
$ echo $?
7
```

Real PTY startup (not mocked input), with the chain passed through
`--boot-scripts`:

```text
$ printf 'exit\n' | script -q -c \
    'python -m stitchreaperos.terminal.shell --boot-scripts /tmp/chain --no-banner' /dev/null
boot chain /tmp/chain
1/2 FIRMWARE  01-firmware.stitch
booted=firmware
2/2 KERNEL  02-kernel.stitch
kernel-ready=kernel
```

### Archive

The rebuilt download was extracted into a fresh temporary directory and verified
there, not in the working tree:

```text
extracted_files=1072
Ran 373 tests
OK
manifest OK: 1071 files
archive verification OK: tests green; COMMANDS.md byte-identical
caches_after_verify=0
```

`StitchReaperOS_Workspace_2026-10-24.zip` (9.9 MB) is distributed with a
`.sha256` sidecar; the digest is not embedded here because this report is inside
the archive and the zip's hash would then depend on itself.

### Files changed

```text
stitchreaperos/terminal/bootchain.py    new: discovery, stage order, strict execution
stitchreaperos/terminal/shell.py        startup hook, --boot-scripts, --no-boot
stitchreaperos/terminal/commands.py     boot --list / --run, version 0.3.1
stitchreaperos/tests/test_bootchain.py  10 tests
stitchreaperos/docs/COMMANDS.md         regenerated (43 commands)
stitchreaperos/docs/TERMINAL_SPEC.md    v0.3.1 contract and boot-chain limits
stitchreaperos/README.md                373 tests, boot-chain behaviour and file
stitchreaperos/__init__.py               package version 0.3.1
```

### Limits of this layer

The chain runs at interactive startup only, not for `-c` lines or piped input.
It recognises stage-named `.stitch` files; other `.stitch` files are reported as
ignored. There is no bootloader menu, timeout or recovery shell. The VFS stage
is a normal script stage, but it can call `mount`/`vfs`; the mounts persist in
the session. The VFS was the next item and is implemented in §8.

## 8. v0.4.0 addendum: hybrid VFS mount layer

The remaining list named the VFS as the next item:

> “followed by the VFS mount abstraction the RPG sandbox needs.”

The docs did not define a mount format, permissions or persistence, so the
selected direction was a **hybrid**: host-backed bind mounts for real content,
and independent in-memory mounts for sandbox/game state. There is deliberately
no on-disk format and no mount persistence. The Vera/QAZ terminal, wake-command,
HUD and avatar work described separately is **not** part of this item and is not
claimed here.

### What was built

`stitchreaperos/terminal/vfs.py` provides:

- `HostBackend` — binds an existing host directory at an absolute virtual path;
  existing symlinks are resolved and a target outside the mount root is refused.
- `MemoryBackend` — a files/directories tree owned by the process, with no host
  path at all.
- Longest-prefix mount resolution, so `/game/cache` can be a memory mount inside
  a host `/game` mount.
- Path normalization and `..` collapsing before backend lookup; NUL bytes and
  escapes above the virtual root are rejected.
- Read-only mounts that refuse write, mkdir, remove and rmdir; a parent cannot
  be unmounted while a child mount remains.
- A small API (`Vfs`, `Mount`, `Resolved`, `VfsError`) exported from
  `stitchreaperos.terminal` for the RPG and other consumers.

`mount`, `umount` (alias `unmount`) and `vfs` are registered builtins. `vfs`
supports `ls`, `cat`, `write` (from arguments or a pipeline), `mkdir`, `remove`,
`rmdir` and `resolve`. `--vfs-root DIR` mounts a host directory at `/` for a
session, so `03-vfs.stitch` can establish a root before later boot stages run.

### Verification

Full suite after regenerating the command reference:

```text
$ python -m unittest discover -s stitchreaperos/tests -t .
Ran 391 tests in 22.321s

OK
$ python -m stitchreaperos.terminal.shell --version
StitchRIP 0.4.0
$ python -m stitchreaperos.terminal.shell --commands | cmp - stitchreaperos/docs/COMMANDS.md
# exit 0; the reference is byte-identical to the registry (46 commands)
```

The 18 additions are `test_vfs`: host read/write/list/mkdir/remove, relative
paths and `..`, host symlink escape, read-only, bad sources and duplicate
points; memory tree, read-only, non-empty rmdir and type conflicts; nested
mounts, root mount, no-mount errors and listing; command success and error
paths, pipeline writes, `--vfs-root`, and a boot script that creates a memory
mount.

### CLI and PTY evidence

Real CLI run with a host root and a read-only memory mount:

```text
$ python -m stitchreaperos.terminal.shell --vfs-root /tmp/root \
    -c 'mount' -c 'vfs ls /' -c 'vfs cat /hello.txt' \
    -c 'mount --memory --read-only /ro' -c 'vfs write /ro/no x' \
    -c 'vfs resolve /sub/file.txt'
MOUNT       MODE  KIND    SOURCE
/           rw    host    /tmp/root
hello.txt
sub
hello from host
mounted memory at /ro (memory, ro)
vfs write: /ro: read-only mount
/sub/file.txt -> / (host, rw)
relative: sub/file.txt
source: /tmp/root
host: /tmp/root/sub/file.txt
```

Real PTY session (`script -q -c ... /dev/null`), with the host root supplied by
`--vfs-root`:

```text
vfs ls /
hello.txt
sub
vfs cat /hello.txt
hello from host
mount --memory /game
mounted memory at /game (memory, rw)
vfs mkdir /game/save
vfs write /game/save/slot one
wrote 3 bytes to /game/save/slot
```

### Files changed

```text
stitchreaperos/terminal/vfs.py          new: host + memory backends, namespace and safety
stitchreaperos/terminal/__init__.py     export Vfs, VfsError, Mount, Resolved, backends
stitchreaperos/terminal/shell.py        --vfs-root, session Vfs, startup error handling
stitchreaperos/terminal/commands.py     mount, umount/unmount, vfs; version 0.4.0
stitchreaperos/tests/test_vfs.py        18 tests
stitchreaperos/docs/COMMANDS.md         regenerated (46 commands)
stitchreaperos/docs/TERMINAL_SPEC.md    v0.4.0 VFS contract and limits
stitchreaperos/README.md                391 tests, mount commands and honest limits
stitchreaperos/__init__.py              package version 0.4.0
```

### Archive

The v0.4.0 zip was extracted into a fresh temporary directory and verified there:

```text
extracted_files=1074
Ran 391 tests
OK
manifest OK: 1073 files
archive verification OK: tests green; COMMANDS.md byte-identical
caches_after_verify=0
```

### Limits of this layer

This is a mount table and an explicit namespace, not process-wide isolation.
`cd`, `source`, `page`, `test`, redirection and external programs still use host
paths; `vfs` is the way into the virtual tree. There is no chroot/namespace, no
persistence, no mount configuration file, and a memory mount dies with the
process. `mount` shadows the host `mount` command; use `/bin/mount` for the host
tool. The VFS can be mounted by a boot script, but it is not automatically
mounted before the chain runs.

### Remaining work

The terminal's documented upgrade list is complete: boot chain and VFS are both
implemented. The next product direction described by the user — Vera/QAZ wake
commands, terminal embedding, free-form HUD windows, and avatar/APK packaging —
is a separate integration program, not an unfinished item in this terminal
report. It needs its own design and delivery pass; no part of it is claimed
here.
