# vera-host/1 — the contract

A host serves **one storage root** to a client over loopback. Version 1 is
read-only. This document is the specification; `Host.kt` is the reference
implementation and `cases.tsv` is the executable part of the path rules.

## Transport

- TCP on `127.0.0.1`, default port `8787`. Nothing binds `0.0.0.0`.
- UTF-8, one request per line, one response per line, `\n` terminated.
- A connection may carry many requests. A client may open one connection per
  request; both are legal and neither is required.

## Framing

```
OK <payload>
ERR <CODE> <detail>
```

`OK` payloads are `;`-separated `key=value` pairs, except `LIST`, whose payload
is `count=N` followed by `|`-separated `name:type:size` records. Values escape
`%`, `|`, `:` and control characters as `%XX`; clients must unescape.

## Verbs

| Verb | Argument | Success payload |
|---|---|---|
| `PING` | — | `pong` |
| `CAPS` | — | `platform=…;read=true;write=false;sensors=none;root=app-private;protocol=vera-host/1` |
| `LIST` | relative path (empty = root) | `count=N|name:type:size|…`, sorted by name |
| `STAT` | relative path | `type=file|dir;size=N` |
| `READ` | relative path | `size=N;hex=<lowercase hex>`, at most 65536 bytes |

`CAPS` reports capability, not aspiration. A host with no sensor bridge says
`sensors=none`; it does not advertise a camera it cannot read.

## Path rules

A path is **relative to the root** and is rejected unless all of these hold:

1. not empty, at most 255 characters, no `\u0000`;
2. no leading `/` and no `\` anywhere (one separator, `/`);
3. no empty segment (`a//b`, `a/`, `/a`);
4. no `.` segment and no `..` segment;
5. after resolution, the canonical path is the root or lies beneath it.

Rule 5 is what catches a symlink that points outside the root: resolution is
canonical, so the target is compared, not the string. A client may not rely on
`..` being rewritten — it is refused.

## Error codes

| Code | Meaning |
|---|---|
| `E_EMPTY` | empty request line |
| `E_BADPATH` | any rule above, detail names which |
| `E_NOENT` | path does not exist |
| `E_NOTDIR` | `LIST` on a file |
| `E_ISDIR` | `READ` or `STAT` semantics on a directory where a file is required |
| `E_TOOBIG` | `READ` target exceeds 65536 bytes |
| `E_UNSUPPORTED` | unknown verb; the verb is echoed back |

## What version 1 deliberately does not decide

- **Where the root is.** The app uses its private directory; a desktop host
  points it at a folder. One root versus two stores (A02/A07) is a wiring
  question this protocol does not answer, and must not.
- **Whether storage is shared with `/sdcard`.** Out of scope until A02/A07.
- **Authentication.** Loopback only, one user, no token. If the port is ever
  exposed beyond loopback this contract is insufficient — say so before doing it.
- **Writes.** Not in v1. Adding them means a durable-write story, a conflict
  rule and a rollback, none of which exist.
