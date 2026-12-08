# 06 — Contracts and risks

The projects share six seams. A seam is a promise one project makes to another. If a
seam changes, every consumer is a breaking change until proven otherwise.

---

## 1. Session wire contract

**Owner:** `stitchreaperos/session/`. **Consumers:** Godot shell, UE5 client, StitchRIP
CLI, tests.

### 1.1 Endpoint discovery

1. `STITCHREAPEROS_ENDPOINT` if set.
2. Otherwise `~/.stitchreaperos/session.endpoint`.

The file is JSON: `{"port": <int>, "token": "<string>", "pid": <int>}`. Host is
`127.0.0.1`. The token is required; a missing or wrong token is a visible error.

### 1.2 Handshake

Client sends one line:

```json
{"type":"hello","protocol":1,"token":"<token>","client":"<name>"}
```

A client that cannot complete the handshake reports the failure and stops. **No
silent fallback, no retry loop.**

### 1.3 Messages

| Direction | Type | Payload |
|---|---|---|
| server → client | `terminal.frame` | window grid: rows, cols, cursor, dirty runs |
| client → server | `terminal.input` | `window`, `data` (base64) |
| client → server | `terminal.resize` | `window`, `rows`, `cols` |
| client → server | `intent` | `name`, optional arguments |
| server → client | `window` | id, app, x, y, w, h, z |
| server → client | `close.result` | window, app, exit_status, clean, method |
| server → client | `qaz.*` | scope, pathway, eligibility, state, hint, complete, mastery |
| server → client | `vera.*` | status, ask, panel state |

Rules:

- Framing is one JSON object per line, UTF-8, newline-terminated.
- A line over **256 KiB** is discarded, and the connection records the discard; it is
  not a crash.
- At most **4** clients share one service; the fifth is refused with `server_full`.
- One window is at most **32** open windows, one frame at most **1 MiB**.
- An optional `request_id` (1–64 printable characters) may not be reused on one
  connection (`duplicate_request`); `qaz.hint` is the deliberate exception, where
  the id is an idempotency key and a replay returns the same receipt.
- Unknown message types are ignored by clients, not fatal.
- `qaz.*` and `vera.*` are separate memory scopes; a QAZ payload must not carry Vera
  records and vice versa.
- Disconnect is visible. The client does **not** auto-reconnect; `Connect()` retries.

### 1.4 Terminal frame

```json
{"type":"terminal.frame","window":"win-1","rows":30,"cols":100,
 "cursor":{"row":0,"col":12,"visible":true},
 "dirty":[[0,[["text",[7,0,0]],["  ",[null,null,0]]]]]}
```

- `dirty` lists only changed rows as `[row_index, runs]`.
- A run is `[text, [fg, bg, flags]]`; `null` means unset; fg/bg are xterm index 0–255
  or an RGB triple; flags are masked to the low 7 bits (bold 1, dim 2, italic 4,
  underline 8, blink 16, reverse 32, strike 64).
- The server pads non-blank rows to full width; blank rows are `[]`.
- Applying a frame is atomic: an invalid frame leaves the previous grid intact.
- The first valid frame binds the window id.

**Frozen fixture:** `ue5/tests/fixtures/terminal_frame_v1.json`. A change to the shape
requires a fixture bump and a client change in the same commit.

### 1.5 Conformance

Both clients must pass the same frame fixture and the same handshake negative tests:
missing token, wrong protocol, oversized line, unknown type, mid-frame disconnect.

---

## 2. Payload contract

**Owner:** `linux/migration/manifest.json`.

```text
/opt/stitchreaperos/
├── desktop/          host, reference shell, Gem
├── art/              references and concept board
├── math_engine/      workbook generator and bridge
├── qaz_academy/      catalog, package, offline site
├── vera_bishop/      Vera package
└── stitchreaperos/   StitchRIP terminal and session
```

Rules:

- Copy by allow-list; never copy the repository.
- The payload is read-only. User state lives in the user’s home.
- Every app has exactly one source path and one installed target.
- Launchers are `stitchreaperos-*.desktop`, one shared launcher binary, upstream apps
  called directly.
- The local host binds `127.0.0.1:8788` only and serves only allowed roots.
- Staging excludes `__pycache__`, `.git`, tests, build output and caches.
- A staged host that cannot read its catalog is a failed stage.

---

## 3. QAZ catalog contract

**Owner:** `qaz_academy/`.

- Catalog IDs and lesson IDs are stable; renaming is a migration.
- Every lesson resolves to a source record; unmapped is explicit, never guessed.
- Four catalogs (knowledge, skills, methods, roadmaps) are joined by ID; edges are
  typed (`requires`, `applies`, `recommends`).
- Mastery claims require an artifact and a defence; a score alone is not mastery.
- Learner state is event-sourced and app-owned; the OS does not duplicate it.

---

## 4. Vera contract

**Owner:** `vera_bishop/`.

- Identity, register and laws live only in `root/`.
- Every percept and action is written verbatim with provenance; contradictions are
  stored as contradictions.
- No silent rewrite, no summarisation that replaces evidence.
- Memory scopes are explicit; one scope cannot read another.
- The renderer holds no policy; it applies a solved frame.
- Local-only by default: no model download, no account, no network except the
  loopback renderer.

---

## 5. Application registry contract

**Owner:** `applications/registry.json`.

- Canonical source stays in its package; `applications/` holds status documents only.
- An approved entry has no blockers and at least one passing verification.
- An incomplete entry names at least one blocker.
- Evidence names the command and the result, not an adjective.
- Moving source into the OS is a separate act; update the migration manifest when it
  actually happens.

---

## 6. Documentation contract

**Owner:** this folder.

- Every planning file is listed in [`02_INDEX.md`](02_INDEX.md).
- Every item has a unique ID and an exit test.
- Every declared count matches the table below it; the checker enforces it.
- Generated documents say they are generated and name the generator.
- A hand-written document that disagrees with a generated count is the defect.

---

## 7. Risk register

Likelihood/impact: L/M/H. A risk with no trigger is a worry, not a risk.

| ID | Risk | L | I | Mitigation | Trigger to act |
|---|---|---|---|---|---|
| R01 | No Debian root build host is available | H | H | prepare host bootstrap; use a VM or CI runner (done: KVM guest plus host-side `xorriso`) | no ISO rebuild on a named Debian 13.8 host within 30 days |
| R02 | Debian 13 Calamares 3.3.14 lags upstream 3.4.x | M | M | stay on Debian package; test install offline; no module fork | installer bug reproduced on 3.3.14 |
| R03 | Offline BIOS/UEFI install fails on GRUB modules | M | H | narrow bootloader helper; keep both module sets; test blank disk | first install log shows missing module |
| R04 | Hyprland backports package disappears or breaks | M | M | pin version in build note; edition optional | package not resolvable |
| R05 | Secure Boot blocks the unsigned image | H | M | document limitation; test firmware matrix; plan signing | user reports boot refusal |
| R06 | GPU/Wi-Fi hardware unsupported by trixie kernel | M | H | named hardware matrix; backport firmware only with test | first hardware report |
| R07 | Payload staging copies state or secrets | L | H | allow-list; exclude env files; staging tests | any secret path in manifest |
| R08 | Local host escapes its roots | L | H | allowed-root checks; traversal tests; loopback only | any 200 outside roots |
| R09 | Two desktop authorities confuse users | M | M | decide reference shell vs upstream session (O01) | first installed-session test |
| R10 | UE5 never compiles in this environment | H | M | keep source-only; separate host; gates G-U1..U4 | 90 days with no engine host |
| R11 | UE5 asset import loses materials/textures | M | M | Blender dry run; manifest hashes; import log | first import diff |
| R12 | Terminal protocol drifts between clients | M | H | frozen fixture; conformance tests; one owner | any client-only field |
| R13 | Readline long-line redraw remains broken | M | L | document as limit; test short commands | user report on long commands |
| R14 | QAZ content is authored but not reviewed | H | H | specialist review gate; sample audit | any published mastery claim |
| R15 | Domain coverage gap (103/224) is mistaken for completeness | H | M | report mapped/unmapped explicitly | any coverage claim |
| R16 | Dictionary provenance bytes cannot be recovered | M | M | hash pass; quarantine copies; mark pilot | check gate stays red |
| R17 | Vera export/forget deletes evidence | L | H | export first, receipt, no silent delete | design review |
| R18 | Vera unwired engines are counted as integrated | M | M | keep “unwired” list in register | any capability claim |
| R19 | CI workflows drift from local gates | H | M | restore one workflow; run release-gate | first clean-clone run |
| R20 | Docs counts drift again | H | M | `check_plan.py`; generated counts; dated claims | checker failure |
| R21 | Version confusion recurs | M | M | version register; name the file | any “latest” in a doc |
| R22 | Scope expands before Linux E4 | H | H | freeze rule D-021; decision required to lift | new track proposal |
| R23 | Android mount decision stays open | M | M | read-only default; no writes | write request |
| R24 | Novel/corpus work distracts from OS | M | M | P3; no build until E4 | any corpus code change |
| R25 | Build reproducibility is claimed without a rebuild | M | H | two builds, compare payload hashes | release note without diff |
| R26 | Accessibility is asserted, not tested | H | M | Orca and keyboard-only run | release claim |
| R27 | Licensing of UE5/hero asset is unresolved | M | H | owner decision before distribution | any packaged build |
| R28 | Single maintainer bottleneck | H | H | written runbooks; exit tests; no tribal steps | any step only one person can run |
| R29 | Storage/checkpoint limits lose build artifacts | M | M | artifacts are reproducible; keep notes, not ISOs | workspace restore |
| R30 | The plan itself becomes another stale layer | M | H | checker, change log, dated verification | 60 days without an update |

---

## 8. Seam change procedure

1. Write the proposed change and its consumers.
2. Add or update a conformance test **first**.
3. Bump the fixture or protocol version.
4. Update every consumer in the same change.
5. Record the decision in [`05_DECISIONS.md`](05_DECISIONS.md).
6. Run the checker and the affected suites.
