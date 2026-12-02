# Alpine and Host-Open Bridges — Deferred Contracts

**Status:** Deferred — not integrated
**Reviewed:** 2026-11-17
**Source:** review of `StitchRIP-Idea Upgrade.zip` (`stitchrip/commands.py`)
**Decision:** keep `alpine` and `host-open` out of the terminal registry until the
dependencies and contracts below exist.

## 1. Why these are separate future work

The ZIP presents two commands that look like they belong to the current terminal,
but neither is a terminal feature on its own:

- `alpine` needs a provisioned Alpine root filesystem and a supported runner.
- `host-open` needs a running compositor, a capability prompt, an authenticated
  IPC endpoint, and a protocol the compositor actually implements.

The repository currently ships neither dependency. Copying the handlers would
therefore add commands that either fail in unclear ways or execute something other
than what they claim.

### What the ZIP handlers do today

| Command | ZIP behavior | Why it is not acceptable |
|---|---|---|
| `alpine` | Uses PRoot when available; otherwise falls back to the host `sh`. On Windows it may fall back to BusyBox or `cmd.exe`. | A missing rootfs or runner silently runs a host shell while the command claims to be inside Alpine. It also captures all output and has no timeout, so it cannot faithfully run an interactive program. |
| `host-open` | Sends an unauthenticated JSON line to a fixed loopback port. Any socket error is treated as a successful “queued” request. | There is no compositor implementation in the ZIP, no token, no protocol version, no response validation, and no explicit failure. An offline compositor still exits `0`. |

The review conclusion is to keep both as design work. The storage idea is separate
and is not a reason to accept either bridge.

## 2. Alpine rootfs contract

### 2.1 Provisioning and location

The rootfs is an external, owner-provided artifact. The terminal must not download,
install, copy, or modify it as part of command startup.

Resolution order:

1. `STITCHRIP_ALPINE_ROOT`, if set. It must be an absolute path.
2. Otherwise `<config-home>/alpine_rootfs`, where the terminal already chooses the
   config home from `STITCHRIP_HOME`, platform config directories, or its fallback.

The resolved path must:

- be a real directory, not a file or broken link;
- not be `/`, the host home directory, or a parent of either;
- contain an executable `/bin/sh`;
- contain `/etc/alpine-release` with a recognizable Alpine release marker;
- contain `/etc/apk/arch` whose value matches the host architecture mapping; and
- have a sibling `<rootfs>.json` provisioning record (for example
  `/.../alpine_rootfs.json`) naming its source, release, architecture, and SHA-256
  digest. The record is data; it is never executed.

The rootfs contents are not committed to this repository. A future installer or
image may provision one, but that is a separate contract with its own licensing,
checksum, and update rules.

### 2.2 Runner

The first supported runner is PRoot on Linux and Android. The command requires:

- a discoverable `proot` executable;
- a rootfs that passes the checks above;
- the same CPU architecture inside the rootfs and on the host;
- explicit binds for `/dev` and `/proc` only; and
- no implicit bind of the host home, the terminal VFS, or the current directory.

Windows and macOS are **unsupported in this contract**. They must fail explicitly.
A future WSL or native runner may be added only after its own rootfs mapping,
permission model, and tests exist. There is no BusyBox or `cmd.exe` fallback.

### 2.3 Execution

The command runs an argument vector directly, without joining arguments into a host
shell string:

```text
alpine <program> [argument ...]
```

For example, `alpine apk info` passes `apk` and `info` as separate arguments to the
rootfs. A caller that needs shell syntax invokes the rootfs shell explicitly, for
example `alpine /bin/sh -lc '...'`.

Contract:

- `stdin`, `stdout`, and `stderr` are inherited and streamed, not captured.
- The child receives `TERM` and `LANG` from the parent, with `HOME=/root` and the
  rootfs `PATH`.
- Host `STITCHRIP_*` secrets and the compositor token are not passed through.
- The current directory inside the rootfs is `/`.
- The command returns the child’s exit status.
- The command never falls back to `/bin/sh`, `sh`, `busybox`, or `cmd.exe` on the
  host.
- A missing dependency or unsupported platform fails before any child is started.

### 2.4 Failure surface

Failures use normal shell exit statuses and an explicit message naming the missing
dependency. No failure is reported as success.

| Condition | Result |
|---|---|
| no arguments | usage error, status `2` |
| rootfs missing, invalid, or wrong architecture | `E_ROOTFS`, status `69` |
| PRoot missing or unusable | `E_RUNNER`, status `69` |
| unsupported platform | `E_UNSUPPORTED`, status `69` |
| program not found in the rootfs | `E_NOT_FOUND`, status `127` |
| program not executable | `E_NOT_EXEC`, status `126` |
| child exits nonzero | return the child’s status |

The message must identify the path or executable that is missing and must not print
a command that was never run.

### 2.5 Acceptance tests for a future implementation

- A fake rootfs and fake PRoot record the exact argv and prove that spaces and
  quoted arguments survive as separate arguments.
- A missing rootfs, missing PRoot, unsupported platform, wrong architecture, and
  rootfs `/` all fail without invoking the host shell.
- A child exit status of `42` is returned as `42`.
- `stdin` and output are not captured or reordered.
- The command is absent from the registry until these tests and the provisioning
  contract exist.

## 3. Compositor IPC contract

### 3.1 Ownership and discovery

The compositor owns host window creation and the permission prompt. The terminal is
only a client; it must not launch the target application itself.

The default endpoint is:

```text
tcp://127.0.0.1:47921
```

`STITCHRIP_COMPOSITOR_ENDPOINT` may override it, but a future implementation must
continue to require a loopback address. Non-loopback endpoints are refused.

The client reads a per-user token from `STITCHRIP_COMPOSITOR_TOKEN_FILE`.
Defaults are `$XDG_RUNTIME_DIR/stitchrip/compositor.token` on POSIX and
`%LOCALAPPDATA%\stitchrip\compositor.token` on Windows; an unset or unusable
default is a failure, not a reason to fall back to an unauthenticated request.
The token:

- is written by the compositor, never by the terminal;
- is never placed in a command line, log, exception, or repository file;
- is checked before any capability request is processed; and
- is paired with owner-only file permissions.

No token, no request. There is no unauthenticated fallback.

### 3.2 Wire protocol

One connection carries one newline-terminated UTF-8 JSON request and one
newline-terminated JSON response. The connection closes after the response.
Maximum request and response size is 64 KiB.

Request:

```json
{
  "v": 1,
  "id": "a unique request id",
  "token": "the per-user token",
  "op": "host.open",
  "target": "an application id or URI",
  "display_mode": "freeform",
  "require_user_prompt": true
}
```

Rules:

- `v` must be `1`; incompatible versions fail with `E_VERSION`.
- `id` is echoed unchanged; it is not reused for a different request.
- `op` must be `host.open`.
- `target` is a non-empty string of at most 4,096 characters with no NUL byte. The
  compositor owns target validation and any allowlist; the terminal does not
  interpret or execute it.
- `display_mode` is exactly `freeform` or `overlay`.
- `require_user_prompt` must be `true`. A compositor must not accept a request that
  asks to skip the prompt.
- The compositor always presents the capability prompt. There is no remembered
  blanket permission in this contract.

Response:

```json
{"v":1,"id":"...","ok":true,"state":"opened","window_id":"..."}
```

Failure:

```json
{"v":1,"id":"...","ok":false,"error":{"code":"DENIED","message":"..."}}
```

Success requires `ok: true`, `state: "opened"`, and a non-empty `window_id`.
There is no “queued” success and no local payload that is reported as delivered.

### 3.3 Failure surface

| Condition | Result |
|---|---|
| endpoint missing, refused, or unreachable | `E_UNAVAILABLE`, status `69` |
| token missing, unreadable, or rejected | `E_AUTH`, status `77` |
| wrong protocol version or malformed JSON | `E_VERSION` / `E_PROTOCOL`, status `65` |
| invalid target or display mode | usage error, status `2` |
| user denies the prompt | `E_DENIED`, status `1` |
| response deadline expires | `E_TIMEOUT`, status `75` |
| compositor returns an internal failure | `E_INTERNAL`, status `1` |
| opened successfully | status `0` |

Connect timeout is 1 second; the total request deadline is 30 seconds. A timeout
closes the connection and fails. The terminal does not retry automatically because
a retry could produce a second prompt.

### 3.4 Acceptance tests for a future compositor integration

- A fixture compositor accepts a valid token, prompts, and returns an opened window.
- An offline compositor, missing token, wrong token, malformed response, wrong
  version, invalid mode, invalid target, denial, and timeout each return the
  documented nonzero status.
- No failure path launches the target directly or reports a queued request as
  success.
- The endpoint and token files are owner-only and no token appears in output.
- The command is absent from the registry until the fixture and the real compositor
  speak the same contract.

## 4. Integration gate

Neither command may be added to `stitchreaperos/terminal/commands.py` until all of
the following are true:

1. The Alpine rootfs provisioning record and a test rootfs exist.
2. A supported runner exists and the failure tests above pass.
3. A compositor fixture implements the IPC contract and the token/endpoint checks.
4. The command failure paths return the documented statuses.
5. The command reference is regenerated only after the commands are actually
   registered.

Until then, the ZIP handlers remain reference/source material, not code to merge.
The current terminal registry has no `alpine` or `host-open` command.
