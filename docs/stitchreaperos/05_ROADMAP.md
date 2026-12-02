# 05 — From tunic to armor

> **HISTORICAL planning page.** Kept for design rationale. Current sequencing:
> [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md) and
> [V02](../../documentation/volumes/V02_SHELL_SESSION_FRONTEND/V02.00_ROADMAP.md).
> Its status lines are a 2026-11 snapshot, not the current register.

**The tunic is on. The armor is earned in layers.**

This is not a date-driven plan. It is a dependency order with an exit test for every
phase. A phase is done when its test is true, not when a document says it is.

## The transformation map

| Form | What it means | Current state | The test |
|---|---|---|---|
| **Tunic** | A functional shell over the real components | Boot → login → desktop → dock → terminal → logout is wired; headless smokes pass | Visually boot, work and leave without a crash |
| **Cloth** | Interface and recovery | Plain editorial layout; retry/reconnect works headlessly; 1280×720 visual pass recorded | A person can recover from a dead endpoint and a bad window |
| **Plate** | Connective authority: QAZ, Vera, learner state | QAZ is reachable with server-owned scope, local completion/mastery ledgers, eligibility matrix v1 and the T01–T12 target evaluator; opt-in Vera codex panel and 3D feed with a separate switch; four-catalog view with typed edges; 8 method records with provenance; domain coverage 121/224 (103 gaps) | The system can answer "what next?" from evidence without merging scopes |
| **Armor** | Installable, recoverable OS surface | No installer/image; no art tokens; no 20-layer scaffold | Clean-machine install, boot, backup, rollback, uninstall |
| **Enchantment** | Consented continuity and explainable guidance | Local state exists; no Lich memory policy | Leave for 14 days, return, and still own the thread |

The order is deliberate. **Armor over an unproven body is costume.** The Lich does not
wear costume.

## Current working-tree refresh — 2026-11-14

Added since the phase list below was last reconciled:

- QAZ hint writes now keep generic `qaz.*` failures in the active window, preserve
  loaded learner state and restore the hint control; request-id reuse is rejected
  centrally across event types and relationship/memory kinds.
- QAZ completion, mastery and learner-state ledgers have restart and two-home tests.
- Gem topology is a mode of the calculator panel rather than a separate window. It
  supports pointer, touch, a TrackPoint-style nib, arrow keys and a gamepad left stick,
  with a settings menu for vertical inversion, reduced motion and reset.
- The QAZ academy release-A catalog, four-catalog projection, domain map and method
  records are in the working tree with their own test suite.

Still open or only planned:

- Native packaging and the external-format bridge: the Linux-first track now lives
  in `linux/` (Debian 13.8, the current point pin; GNOME, Plasma, and Hyprland editions, Calamares), but no image has
  been built or booted on a clean machine; Windows 10+ `.exe` handoff/WSL2 is unbuilt;
  Android has a read-only Kotlin `vera-host/1` service and build pipeline, but no APK
  in the tree, no device install, and no write/sensor bridge; macOS is deliberately deferred.
- Deferred host bridges: the ZIP's `alpine` and `host-open` commands are reviewed but
  not integrated. Their rootfs and compositor IPC contracts, explicit failure rules
  and entry gates are in [the deferred bridge spec](../superpowers/specs/2026-11-17-alpine-and-host-open-contracts.md);
  neither command is registered until those dependencies exist.
- Godot QAZ topology/graph interaction and free-form window geometry.
- Reference-desktop terminal scope and Vera/Godot integration beyond the read-only
  reference panel; name the two remaining feature gaps before claiming a terminal
  slice complete.
- Specialist review, learner efficacy and the platform test matrix.

Refinement rule: remove duplicate policy paths and obsolete panels before adding a
new surface. The target is the same capacity with fewer branches, smaller scripts and
one authoritative implementation per concept.

## Phase 0 — Truth (immediate)

**Goal:** make the current tunic visible and make the documents stop lying about
counts.

Work:

- ~~run the 1280×720 visual pass: boot, login, desktop, dock, terminal, logout;~~ **Done in the working tree.** See [the visual set](visual/README.md).
- ~~record the result, including what is ugly;~~ **Done in the working tree.** The review names the covered body, the QAZ fold and the plain room.
- ~~fix the obvious layout/typography/avatar composition defects;~~ **Done in the working tree.** The Z-up body and login overlap are fixed.
- ~~add an endpoint retry/reconnect path with a clear "nothing was lost" state;~~ **Done in the working tree.** The login card now offers Retry; `smoke_reconnect.gd` proves recovery from a new endpoint.
- replace stale “current test count” prose with commands or generated tables;
- keep the archive snapshots frozen.

Exit test:

- a person boots the system on a machine with Godot 4.3 and reaches the desktop;
- killing the Python server produces a retry screen, not a fake terminal;
- the documentation's current-state page names the same commit and counts as the
  commands;
- the split mirror is byte-identical to the package (`mirror_check`: 316 files identical), including generated artifacts.

Do not start the learner engine or an installer in this phase. The point is to see the
tunic before adding plate.

## Phase 1 — Cloth (session shell)

**Goal:** make the first surface worth living in.

Work:

- finish the dark editorial layout: boot, login card, dock, window frame, terminal;
- make the terminal window comfortable: one-window baseline, resize policy, focus and
  keyboard discipline;
- add a visible status line for server/Vera/QAZ availability;
- add a logout confirmation only if it is reversible; otherwise make logout safe by
  default;
- add a "repair" path for a corrupt profile/window store.

Exit test:

- three consecutive launches preserve profile and geometry;
- a deliberate endpoint kill and restart recovers without losing the session store;
- **Done in the working tree:** a 1280×720 screenshot set exists and is linked from [the visual review](visual/README.md);
- no second terminal parser, no duplicate body, no hidden network dependency.

## Phase 2 — Plate (connective tissue)

**Goal:** turn the separate products into one system.

Work, in order:

1. **QAZ in the session — done in the working tree.** A registered `qaz` app requests
   `qaz.scope`; the server returns the academy facts and the scope boundary. It may read
   the academy corpus and its own memory; it may not read Vera's records.
2. **Learner state.** **Local slice done in the working tree:** append-only
   completion, mastery and learner-state ledgers with a deterministic projection over
   relationship, quest, mastery-state and consented-memory evidence, served by
   `qaz.state`, summarized in the QAZ window, and writable only through the
   `qaz.hint` action. Porting the Notion event model
   remains open; replay must be idempotent and every transition must name its evidence.
3. **Eligibility and pathway.** **Matrix v1 and the Notion T01–T12 evaluator done in
   the working tree:** prerequisite closure, lesson specification/evidence, review
   status, hard/soft/uncertain dependencies, retention, transfer, workload,
   equivalence, graph integrity, deterministic order and explicit rejection reasons.
   The four-catalog view now derives 1,118 typed edges; method records and a second 121/224 domain coverage pass are in the working tree.
   Same state + same catalog → same pathway.
4. **Four catalogs — done in the working tree.** `qaz_academy/catalogs.py` normalizes
   knowledge, skills, methods and roadmaps, joining 374 lessons and 121 modules by ID;
   `qaz_academy catalogs` proves referential integrity over 1,118 typed edges.
5. **Assessment and method records.** **Local mastery record path done in the working
   tree:** a claim needs completion evidence, a task/product, a verification test and
   failure path, a short defence with limitation, an archive note, rubric scores and an
   advance mentor decision. The QAZ-window form submits those fields. Eight
   Notion-sourced method records with per-record provenance are in the working tree;
   one is mapped and seven stay explicitly unmapped.
6. **Domain map.** **Second pass done in the working tree:** 121/224 subtopics mapped
   (22 full, 99 partial), with 103 explicit gaps. The remaining work is content, not
   another mapping pass.
7. **Review pipeline.** Named specialists, a rubric, a review queue. The number
   `0 of 374` becomes a measured trend, not a confession.

Exit test:

- a learner asks "what next?" and receives a pathway traceable to evidence;
- the local matrix returns the same next lesson and rejection reasons for the same ledger;
- QAZ refuses a scope violation and an unsafe exploit request from inside the shell;
- a replay of the event ledger produces the identical state;
- the four catalogs pass a referential-integrity check;
- one lesson is signed by a named specialist and one mastery record is produced.

This is the highest-value phase. The estate already has the content and the
specification; the missing piece is the connective engine.

## Phase 3 — Armor (OS surface)

**Goal:** make the system installable and recoverable.

Work:

- **Live Vera panel.** The opt-in codex panel has a desktop window with
  live/offline state, an ask field and a kill switch. `--vera-3d` starts the
  same panel's loopback motor feed and ticks the same Vera loop; the panel
  reports `LIVE`/`WAITING`/`OFFLINE`, and closing the panel stops the bridge.
  The body remains `main.tscn`; no duplicate rig. Visual/motion review remains.
- **Lich status and consent.** A read-only status surface, a scoped recall surface,
  explicit remember/forget, and an audit of retention. No fourth store.
- **Installer/image — Linux-first decision made 2026-11-14.** Debian 13.8 "trixie"
  is the base (the pin was 13.7 when the decision was made); `linux/` contains separate GNOME 48, Plasma 6.3, and Hyprland editions, a
  live-build + Calamares recipe, branding, migration manifests, and staging tests.
  Build, boot, install, backup, rollback and uninstall remain unproven until a
  root-capable build host runs `make iso-gnome`/`make iso-plasma`/`make iso-hyprland` and the installed
  disk boots. Not a kernel from scratch.
- **20-layer scaffold.** Either build the `StitchReaperguildOS` layers with a purpose
  and status README for each, or record a decision to replace them with a smaller
  structure.
- **Workspace/GROK log.** Bring the live operating record into the repo, or archive it
  with a named decision.
- **Art and UI tokens.** A palette, type scale, spacing and motion token set consumed
  by the shell and the docs. No neon drift.
- **Android mount.** Decide one root or two stores, then add a scoped, tested write
  path. No host-wide access.

Exit test:

- a clean Linux machine installs and boots to the desktop;
- Vera can be switched live and off without breaking the session;
- the Lich can show what it remembers and forget it on request;
- a rollback restores the previous state;
- the art tokens are the only source of shell colours and spacing.

## Phase 4 — Enchantment (continuity)

**Goal:** make persistence feel like care rather than surveillance.

Work:

- cross-session "where you left off" with a short, explainable summary;
- a recommendation that always answers "why this next?" with evidence;
- export/import of the whole local state;
- a forget path that removes the record and the derived state;
- a backup/restore drill run on a schedule;
- a 14-day operator journal, no telemetry.

Exit test:

- the operator can leave for 14 days, return, and see a correct, scoped summary;
- every recommendation is traceable to a record or is labelled an inference;
- forgetting a memory removes it from recall and derived state;
- a restored backup reproduces the same session and learner state;
- the operator can say "no" to memory and still use the system.

## Historical priority queue (superseded)

This order is history. Current sequencing is [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md).

| Priority (historical) | Item | Depends on | Exit test |
|---:|---|---|---|
| 1 | Visual pass and layout fixes — **done in working tree** | Godot 4.3 + display | Recorded 1280×720 review |
| 2 | Endpoint retry/reconnect — **done in working tree** | Session client | Kill server; recover; no terminal lie |
| 3 | Live-state doc refresh | Current counts | One dated source of truth |
| 4 | QAZ session app + scope banner — **done in working tree** | Session registry | Scope violation refused in-session |
| 5 | Local learner-state event model (relationship, quest, mastery state, consented memory) — **done in working tree**; `qaz.state` read path and one hint write done, Notion import open | Four-catalog decision | Idempotent replay; stale choices rejected |
| 6 | Eligibility matrix v1 + T01–T12 evaluator + mastery record path and claim form — **done in working tree**; typed edges **done** | Learner state + graph | Same state → same pathway and rejection reasons; T01–T12 transport tests pass; scored mastery record |
| 7 | Four-catalog projection — **done**; domain map second pass **121/224** (103 gaps) | Content review | Referential integrity + coverage report |
| 8 | Review pipeline | Named reviewers | One signed lesson, one mastery record |
| 9 | Live Vera panel — codex window and opt-in 3D feed **done in working tree**; visual/motion review open | Session bridge | Panel round-trip with kill switch; 3D round-trip; visual/motion check |
| 10 | Installer/image + rollback | Linux base decision | Clean install, boot, restore |

## What not to build yet

- a kernel or an ISO from scratch;
- a cloud sync service;
- a multi-user account system;
- an LLM conversation layer by default;
- a fourth memory store called “the Lich”;
- generated art to fill the editable language-art cards;
- a 20-layer tree with empty folders and no purpose READMEs;
- a “screenshot” from a headless run.

## Risks and counters

| Risk | Symptom | Counter |
|---|---|---|
| Armor as costume | The UI gets prettier while the learner engine stays absent | Phase gates; no phase skips |
| Fourth agent | The Lich starts making decisions or holding private memory | Interface-only constraint; read-only façade; consent ledger |
| LLM creep | “Just add a model” becomes the answer to every gap | Explicit decision record; provenance and offline tests |
| Scope explosion | Every phase grows a new product | One exit test per phase; smallest reversible slice |
| Docs drift | Another stale count, another snapshot-versus-working-tree split | Generated counts; dated pages; commands over prose |
| Dependency on the builder | Only one person can boot it | Installer, recovery, logs, documented prerequisites |

## Definition of done for the first armor

1. Boot → login → desktop → terminal → logout is visually reviewed at 1280×720.
2. The terminal is StitchRIP; the body is `main.tscn`; no duplicate implementation.
3. Vera's opt-in codex panel is visible, live and switchable off; the 3D feed is a separate switch, reports live/waiting/offline and stops with the panel.
4. QAZ is reachable with a scope banner; its memory is separate from Vera's.
5. A learner pathway is traceable to evidence.
6. The local state can be exported, restored and forgotten.
7. A clean Linux machine can install, boot and roll back.

## The one-line next move

**The tunic has been seen and the opt-in body feed has a working bridge.** Its
static composition is recorded; the next honest move is interaction and motion
review, then the installer.

The Lich is not the thing that makes the plan impressive. It is the thing that makes
the plan honest.
