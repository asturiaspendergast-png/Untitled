# StitchReaperOS session protocol — version 1

**Status:** frozen · **Owner:** `stitchreaperos/session/` · **Protocol:** 1
**Frame fixture:** [`ue5/tests/fixtures/terminal_frame_v1.json`](../../../ue5/tests/fixtures/terminal_frame_v1.json)
**Contract summary:** [`documentation/06_CONTRACTS_AND_RISKS.md`](../../../documentation/06_CONTRACTS_AND_RISKS.md) §1

This is the spec a client is written from. If a client needs something not
described here, the spec is wrong and must change first (see §9).

---

## 1. Transport

- TCP on `127.0.0.1` only. No TLS: the token is the boundary and the socket
  never leaves the loopback interface.
- One JSON object per line, UTF-8, terminated by `\n`. No length prefix, no
  batching, no multi-line values.
- A line longer than **256 KiB** is discarded and reported (§6); it is not a
  crash and does not close the connection. The client resynchronises by sending
  the newline that ends the discarded line, then its next message.
- The server accepts at most **4** concurrent clients and refuses the fifth
  with `server_full`.

## 2. Endpoint discovery

1. `STITCHREAPEROS_ENDPOINT`, if set, names the endpoint file.
2. Otherwise `<home>/session.endpoint`, where `home` is `STITCHREAPEROS_HOME`
   or `~/.stitchreaperos`.

The file is JSON, mode `0600` in a mode `0700` home:

```json
{"port": 41234, "token": "<urlsafe>", "pid": 991}
```

Rules:

- A missing or unreadable file is a visible error. The client reports the path
  and stops; it does not guess a port.
- A `pid` that is not alive means the endpoint is stale. Delete the file and
  start the service; do not connect to whatever now owns the port.
- A second service started against the same home whose owner is still alive
  refuses to start and names the pid.

## 3. Handshake

The client's first line is the only line accepted before a welcome:

```json
{"type":"hello","protocol":1,"token":"<token>","client":"<name>"}
```

- `protocol` must be the integer `1`. `"1"`, `1.0` and `true` are refused with
  `unsupported_protocol`.
- `token` must match exactly. It is compared in constant time and never echoed
  back in an error.
- `client` is optional, printable, at most 64 characters.
- A handshake must complete within **5 seconds** of connect, or the connection
  is closed silently.

On success the server sends exactly two lines:

```json
{"type":"welcome","protocol":1,"phase":"login","profile":"default",
 "capabilities":{"protocol":1,"apps":["qaz","terminal"],
                 "clients":[{"name":"godot"}],
                 "limits":{"windows":32,"clients":4,"frame_bytes":1048576,
                           "line_bytes":262144}}}
{"type":"state", ...}
```

## 4. Messages

| Direction | `type` | Fields |
|---|---|---|
| client → server | `hello` | `protocol`, `token`, `client` |
| client → server | `intent` | `name`, plus that intent's arguments (§5), optional `request_id` |
| client → server | `terminal.input` | `window`, `data` (base64, standard alphabet, padded) |
| client → server | `terminal.resize` | `window`, `rows`, `cols` (positive integers) |
| server → client | `welcome` | `protocol`, `phase`, `profile`, `capabilities` |
| server → client | `state` | `phase`, `profile`, `windows`, `dock`, `last_app`, optional `vera` |
| server → client | `terminal.frame` | §7 |
| server → client | `close.result` | `window`, `app`, `exit_status`, `clean`, `method` |
| server → client | `session.capabilities` | the same object as `welcome.capabilities` |
| server → client | `qaz.*`, `vera.*` | §5 |
| server → client | `error` | `code`, `message` |

Rules:

- `state` is sent after every accepted intent, and to every connected client,
  so two views of one desktop cannot disagree.
- Unknown message types are answered with `bad_type`; a client ignores types it
  does not know.
- `qaz.*` and `vera.*` are separate memory scopes; neither payload may carry
  the other's records.
- Every `error` is final for that message. Nothing is retried on the client's
  behalf.

## 5. Intents and scopes

| Intent | Owner | Arguments | Errors |
|---|---|---|---|
| `boot_complete` | session | — | `bad_intent` when not booting |
| `login` | session | `profile` | `bad_intent` for an unknown profile |
| `logout` | session | — | `bad_intent` when not on the desktop |
| `shutdown` | session | — | `bad_intent` when not on the desktop |
| `launch` | session | `app` | `window_limit`, `bad_intent`, `vera_disabled`, `vera_already_open` |
| `close` | session | `window` | `bad_intent` for an unknown window |
| `move` | session | `window`, `x`, `y` | `bad_intent` |
| `resize` | session | `window`, `x`, `y`, `w`, `h` | `bad_intent` |
| `session.capabilities` | session | — | — |
| `qaz.scope` | QAZ | `window` | `no_window`, `qaz_scope_unavailable` |
| `qaz.pathway`, `qaz.complete` | QAZ | `window`, `lesson` | `no_window`, `qaz_pathway_unavailable` |
| `qaz.state` | QAZ | `window` | `no_window`, `qaz_state_unavailable` |
| `qaz.hint` | QAZ | `window`, `request_id` | `no_window`, `qaz_state_unavailable` |
| `qaz.eligibility` | QAZ | `window`, `target`, `learner`, `graph`, `planning` | `bad_eligibility` |
| `qaz.mastery` | QAZ | `window`, `lesson`, the rubric fields | `qaz_pathway_unavailable` |
| `vera.status`, `vera.ask`, `vera.disable` | Vera | `window`, `query` | `vera_disabled`, `no_vera_window` |

`request_id` is optional on any intent. When supplied it must be 1–64
printable characters, and reusing one **on the same connection** is refused
with `duplicate_request` before the intent runs. That is what makes a retry
after a lost reply safe to detect. The one exception is `qaz.hint`, whose
`request_id` is the observation's idempotency key: replaying it returns the
same receipt instead of a refusal, by design.

## 6. Errors

| `code` | Meaning | Client action |
|---|---|---|
| `bad_hello` | wrong token, missing fields | report and stop |
| `unsupported_protocol` | `protocol` is not 1 | report the version and stop |
| `bad_message` | not JSON, not an object, or too large | report; the line is skipped |
| `message_too_large` | over 256 KiB | the line was discarded; the session continues |
| `bad_type` | unknown message type | ignore |
| `bad_intent` | unknown intent or bad arguments | ignore |
| `bad_input` | `terminal.input` data is not valid base64 | ignore |
| `bad_resize` | rows or cols not positive integers | ignore |
| `bad_request_id` | `request_id` malformed | fix the id |
| `duplicate_request` | `request_id` already used on this connection | generate a new id |
| `no_window` | the named window is not open | refresh `state` |
| `window_limit` | the desktop already has its maximum windows | close a window first |
| `frame_too_large` | one frame exceeded `limits.frame_bytes` and was not sent | report; the previous grid stands |
| `server_full` | the service already has its client limit | close another client |
| `server_error` | the service caught an internal failure | report; the connection may close |

An error never carries the token, a path the client did not supply, or a
traceback.

## 7. Terminal frames

```json
{"type":"terminal.frame","window":"win-1","rows":30,"cols":100,
 "cursor":{"row":0,"col":12,"visible":true},
 "dirty":[[0,[["text",[7,0,0]],["  ",[null,null,0]]]]]}
```

- `dirty` lists only changed rows as `[row_index, runs]`. A resize or a fresh
  client makes every row dirty, because the previous grid is gone.
- A run is `[text, [fg, bg, flags]]`. `null` is unset; `fg`/`bg` are an xterm
  index 0–255 or an RGB triple; `flags` is the low 7 bits (bold 1, dim 2,
  italic 4, underline 8, blink 16, reverse 32, strike 64).
- The server pads non-blank rows to full width; a blank row is `[]`.
- Applying a frame is atomic: an invalid or oversized frame leaves the previous
  grid intact, and the first valid frame binds the window id.
- Frame shape is frozen by the fixture above. Changing it requires a fixture
  bump and a client change in the same commit.

## 8. Window lifecycle

- `launch` returns the new window in the next `state`, with `id`, `app`, `x`,
  `y`, `w`, `h`, `z`.
- `close` removes it from `state`, sends `close.result`, and the id is never
  reused within a session: the next window takes the next free `win-N`.
- A terminal window's `close.result` names whether the child exited on its own
  (`method` = `exit`), was already gone (`already-exited`) or had to be
  terminated (`terminated`), and `clean` is true only for status 0.
- `logout` closes every window and returns to `login`; `shutdown` closes every
  window and enters `exiting`.
- When the **last** client disconnects while on the desktop, the session logs
  out: windows are closed and the next start is clean. A client that never
  completed the handshake does not count.

## 9. No automatic reconnect

A client that loses the connection **does not** reconnect, retry, or fall back
to a second transport. It shows the disconnect, and the user's next explicit
`Connect` action may try again with a fresh `hello`. The rule exists because a
silent reconnect loop hides a dead service and multiplies a crash into a
connect storm; a user-visible retry is a decision, not a policy.

## 10. Change procedure

1. Write the change and list every consumer (Godot, UE5, StitchRIP CLI, tests).
2. Add or update the conformance case **first** — `tests/test_session_conformance.py`.
3. Bump `PROTOCOL_VERSION` and/or the frame fixture version.
4. Update every consumer in the same change.
5. Record the decision in `documentation/05_DECISIONS.md`.
6. Run `python3 -m unittest discover -s stitchreaperos/tests -t .` and the docs
   checker.

A field added to an existing message is compatible and does not bump the
version. A renamed or removed field, a changed type, or a new required field is
a bump.
