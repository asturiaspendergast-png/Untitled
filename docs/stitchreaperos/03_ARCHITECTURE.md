# 03 — Architecture: one system, four authorities

**The Lich is a mask and a covenant, not a new process.**

The estate already has a working division of labour. The temptation is to add a
"Lich service" that coordinates everything and slowly becomes a fourth brain with a
fourth memory. This document forbids that by design.

## The current executable map

```text
                         ┌──────────────────────────────┐
                         │          Operator            │
                         │   direction, consent, stop   │
                         └──────────────┬───────────────┘
                                        │
              ┌─────────────────────────▼─────────────────────────┐
              │        Godot session shell — os/                  │
              │  boot · login · desktop · left dock · terminal     │
              │  AvatarStage: main.tscn inside a SubViewport       │
              └──────────────┬──────────────────────┬──────────────┘
                             │ newline JSON         │ visual only
                             │ session.endpoint     │ (bridge opt-in)
              ┌──────────────▼──────────────┐       │
              │ Python session authority     │       │
              │ phase · profile · windows    │       │
              │ apps · PTY · cell frames     │       │
              └──────────────┬──────────────┘       │
                             │ real PTY             │
              ┌──────────────▼──────────────┐       │
              │ StitchRIP terminal           │       │
              │ screen · ANSI · shell · VFS  │       │
              └──────────────────────────────┘       │
                                                     │
   ┌───────────────────────┐      ┌──────────────────▼──────────────┐
   │ Vera Bishop (Python)  │      │ Canonical body (main.tscn)      │
   │ tick · memory · laws  │─────▶│ 39 bones · Godot 4.3             │
   │ senses · affect       │      │ bridge/probe opt-in; panel sep. │
   └───────────────────────┘      └─────────────────────────────────┘

   QAZ persona (split repo)       QAZ Academy (content/data)
   voice · permissions · lab      lessons · sources · validation

   Android host (read-only)       Math engine (workbook bridge)
```

The `os/` in the Godot project is **session chrome**. It is not the 20-layer
`StitchReaperguildOS` control scaffold from the Drive plan. Naming them both "OS" is
convenient and misleading; the gap audit keeps them separate.

## Authority table

| Surface | Authority | What it owns | What it must not own |
|---|---|---|---|
| Session | `stitchreaperos/session/` (Python) | Phase, profile, window geometry, app lifecycle, PTY, encoded frames | Rendering, Vera's decisions, QAZ's memory |
| Shell | `vera_bishop/limbs/godot_project/os/` (Godot) | Boot frames, login gate, desktop, dock, window chrome, input | A second terminal parser, a second body, session truth |
| Vera | `vera_bishop/` (Python) | One tick, senses, memory lifecycle, laws, body frame production | The session's window state, QAZ's learner records |
| QAZ persona | `split_repos/qaz-persona/` | Voice, permissions, tutor stance, ROE lab, its own memory | Vera's codex, the academy catalog's authority |
| QAZ app | `stitchreaperos/session/qaz_app.py` | Window-scoped registry entry; server-owned academy scope; local learner evidence and pathway | Rendering, Vera records, catalog edits |
| Academy | `qaz_academy/` | Catalog, lesson packs, syllabus, sources, validation | Learner state (owned by QAZ, not the academy), runtime memory |
| Lich | This document set | Framing, memory policy, status narration, consent | A fourth agent, a hidden memory, unilateral action |
| Android | `android_host/` | Read-only host protocol and APK seam | Writes, shared storage, sensors (not built) |

## The session path, concretely

1. `make session` starts the Python session server and writes `session.endpoint` with a
   random token.
2. Godot reads the endpoint, sends `hello`, receives `welcome` and `state`.
3. Boot plays generated frames; login sends a profile intent; the desktop appears.
4. Launching the terminal starts a real PTY running the StitchRIP shell.
5. Opening QAZ sends `launch` for the `qaz` app; the desktop requests `qaz.scope`,
   `qaz.pathway` and `qaz.state`; Python returns the academy facts, the
   `qaz-persona` / `qaz-academy` boundary, a next lesson derived from local
   completion evidence, and the learner-state projection. "Mark lesson done" sends
   `qaz.complete`; the updated pathway is the receipt.
6. Terminal bytes are encoded as frames; input is sent back as `terminal.input`;
   drag-end positions are sent as `move`; logout clears the child registry.
7. The child is real; the terminal is the existing StitchRIP implementation. There is
   no second parser and no second `.glb`.

This is the "tunic" that is already on. Its exact design is recorded in
[the session baseline](../superpowers/specs/2026-11-02-stitchreaperos-session-baseline-design.md).

## Memory map

| Memory | Home | Scope | Current integration |
|---|---|---|---|
| Session/profile/windows | `STITCHREAPEROS_HOME` store | Session | Working; geometry persists |
| Vera's codex and causal state | `VERA_HOME` | Vera | Working; separate tests |
| QAZ persona memory | Its split repo | QAZ | Reached through the `qaz` session app; no Vera read |
| QAZ learner evidence | `STITCHREAPEROS_HOME/qaz/learner-events.jsonl` | QAZ | Append-only completion ledger; writes are owner-only; no mastery claim |
| QAZ mastery evidence | `STITCHREAPEROS_HOME/qaz/mastery-events.jsonl` | QAZ | Append-only scored mastery claims; completion and mentor advance required; owner-only |
| QAZ learner state | `STITCHREAPEROS_HOME/qaz/learner-state-events.jsonl` | QAZ | Append-only relationship, mastery-state, quest and consented-memory events; a projection only, no Vera read |
| Academy corpus | `.corpus/qaz_codex` | Academy | 976 memory records at last measured; rebuildable |
| Lich memory | **Does not exist** | Would be a view over the above | Deliberately not a fourth store |

If the Lich ever needs a store, it should be a **consent and audit index** over the
existing stores: what was retained, why, for how long, and how to forget it. It should
not copy the records themselves.

## The Lich as an interface, not a service

The Lich can be implemented later as a read-only façade:

- `status`: what is running, what is unavailable, what changed;
- `recall`: a scoped query that names Vera/QAZ/session provenance;
- `remember` / `forget`: explicit, auditable operations;
- `why`: the evidence behind a recommendation;
- `next`: a proposed step with a reversible fallback.

It must not:

- choose actions on its own;
- merge memory scopes;
- hide a failed check behind a narrative;
- claim a perception that no sense produced;
- become the only path to the system.

That is enough Lich for a lifetime. More would be a fourth agent.

## Current executable status

| Check | Latest evidence |
|---|---|
| Session/QAZ suite | **522** tests pass |
| Vera suite | **714** tests, **0 failures**, 5 skipped; split mirror clean |
| QAZ Academy suite | **200** tests pass; validation **0 errors** |
| QAZ persona suite | **107** tests pass |
| Mirror check | **316 files identical** (exit 0) |
| Godot headless smokes | Avatar, shell, terminal, reconnect, QAZ, Vera panel and Vera 3D smokes exit 0 |
| Visual review | **Recorded 2026-11-07** — ten 1280×720 frames (seven shell fixtures, two live Vera states, one offline UI fixture) in [the visual set](visual/README.md) |

The session smoke also instantiates the terminal window, so the frame and window
scripts are parsed and mounted, not merely imported. The 2026-11-07 display pass
does prove static typography and 3D composition; it does not prove drag, resize,
focus or motion.

## Integration seams

| Seam | Current state | Safe next step | Exit test |
|---|---|---|---|
| Live Vera panel | The opt-in `vera` codex panel has a desktop window behind `--vera`; `--vera-3d` starts the same panel's loopback motor feed when the panel opens. The panel reports codex live/offline and body `LIVE`/`WAITING`/`OFFLINE`; `VeraBridge`/`VeraProbe` stay disabled unless the 3D flag is set, and the feed stops when the panel closes | Keep the codex and 3D switches separate; add a visual/motion review | Panel status/ask/kill and 3D frame round-trip smokes pass; visual/motion check remains |
| QAZ in the session | Registered `qaz` app; `qaz.scope` returns catalog facts plus the four-catalog counts, typed edges and integrity. The QAZ view renders a `CATALOG / INTEGRITY` section with `Knowledge`/`Skills`/`Methods`/`Roadmaps`, total edges with the `requires`/`applies`/`recommends` split, and the error count; it never recomputes them. A missing `catalogs` object renders `Catalog integrity unavailable.`; partial fields render `—`, a missing edge-types block shows only the total, and a missing integrity block renders `Integrity unavailable.` `qaz.pathway` applies eligibility matrix v1; `qaz.eligibility` enforces Notion T01–T12; `qaz.state` serves the learner-state projection and the window records one hint interaction through `qaz.hint`; `qaz.mastery` gates separate scored claims and the window’s claim form submits them; `vera_bishop/limbs/godot_project/os/tests/smoke_qaz.gd` covers the rendered catalog facts, learner-state summary, hint receipt, eligible, blocked, rejection, mastery, loss and retry states | Port the Notion event model; the four-catalog typed edges are now derived | T01–T12, pathway, mastery and `qaz.state` round-trip tests pass; no Vera read |
| Learner state | Local append-only completion, mastery and learner-state ledgers; matrix v1 projects the next eligible lesson; T01–T12 evaluates target eligibility; mastery requires a separate assessment gate and claim form; the learner-state model separates relationship, quest, mastery-state and consented-memory evidence; `qaz.state` serves it, the QAZ window summarizes it, and one hint observation writes through `qaz.hint` | Port the Notion event model | Replay is idempotent; matrix, T01–T12, mastery, learner-state and `qaz.state` round-trip tests pass; Notion event model remains open |
| Four catalogs | **Derived in the working tree:** `qaz_academy/catalogs.py` projects knowledge, skills, methods and roadmaps from `academy.json` with 1,118 typed edges | Keep `academy.json` canonical; add explicit `recommends` data only when a reviewer supplies it | `qaz_academy catalogs` reports 0 integrity errors; deduplication and reference tests pass |
| Installer/image | Absent | Decide the Linux base and a reproducible image | Clean-machine boot reaches desktop |
| Lich status | No code | Read-only aggregator with consent ledger | No write path except explicit remember/forget |

## QAZ eligibility matrix v1

The server evaluates every uncompleted lesson in catalog order. It returns the first
eligible lesson, or `next: null` and a `blocked` list with one decision per rejected
lesson. A completion request names that next lesson; duplicates and non-next lessons
are rejected as domain receipts, not transport failures.

| Gate | Implemented rule | Codex source |
|---|---|---|
| Prerequisite closure | Every lesson in `Academy.prerequisites(lesson.id)` except the target must be in the ledger | `V15.30`; `Academy.prerequisites` |
| Lesson specification | `focus`, `task` and `evidence` must be non-empty | `V15.33`; catalog validator |
| Review status | `candidate`, `authored`, `reviewed` and `revised` may be taught; `candidate`/`authored` are non-canonical and carry a caveat; unknown status is blocked | `qaz_academy/docs/GOVERNANCE_AND_REVIEW.md` review vocabulary |
| Evidence vs mastery | The completion event records `claim=completion`, the required evidence and review status; it never records a mastery claim | `qaz_academy/README.md`; `qaz_academy/docs/ASSESSMENT_AND_MASTERY.md` |
| Mastery | Separate `qaz.mastery` ledger and claim gate; a record needs a completed lesson, task/product, verification test and failure path, 3–6 sentence defence with limitation, archive note, rubric scores and an `advance` mentor decision | `qaz_academy/docs/ASSESSMENT_AND_MASTERY.md`; `V15.26` |
| Tie-break | First eligible lesson in catalog order, including catalog track/module/lesson order | Codex requires determinism; order is a local decision |
| Completion target | The request must name the current next lesson; `already_completed` and `lesson_not_next` are explicit rejections | Codex is silent; local decision |
| Blocked path | All uncompleted lessons are evaluated; reasons include `prerequisites_incomplete`, `lesson_spec_incomplete`, `unknown_review_status` and `prerequisite_graph_invalid` | Codex is silent on the rejection shape; local decision |

Matrix v1 is the narrowest executable reading of the documented pathway policy. We
chose the transitive closure because the codex calls the prerequisites a chain; we
allow `candidate`/`authored` completion because the review vocabulary says they may
be taught; and we reject duplicate or non-next completion explicitly.

The separate `qaz.eligibility` intent implements the Notion T01–T12 matrix against a
target, learner snapshot, graph snapshot and planning snapshot. It is read-only and
cannot award mastery. Each of the twelve named tests in `stitchreaperos/tests/test_qaz_eligibility.py`
drives that intent through the real `SessionServer` socket; none calls the evaluator
helper directly. Each asserts the documented decision and reason code, and a
per-rule mutation check confirmed that a wrong rule fails its named test.

| Case | Condition | Server decision | Reason |
|---|---|---|---|
| T01 | All hard dependencies demonstrated; no other constraints | `ELIGIBLE` | None |
| T02 | One hard dependency missing | `BLOCKED` | `hard_dependency_missing` |
| T03 | Only a soft dependency missing | `CONDITIONAL` | `soft_dependency_missing` |
| T04 | Dependency marked uncertain | `UNCERTAIN` | `uncertain_dependency` |
| T05 | Dependency marked unsupported/rejected | `ELIGIBLE` | `unsupported_dependency_ignored` |
| T06 | Target mastered but retention failed | `RETAIN` | `retention_required` |
| T07 | Application demonstrated, transfer not demonstrated | `TRANSFER` | `transfer_required` |
| T08 | Dependencies satisfied, projected load over capacity | `REPLAN` | `workload_exceeds_capacity` |
| T09 | Hard prerequisite satisfied by validated equivalent evidence | `ELIGIBLE` | `equivalent_evidence` |
| T10 | Hard-prerequisite cycle | `INTEGRITY_FAILURE` | `hard_prerequisite_cycle` |
| T11 | Target references a missing node | `INTEGRITY_FAILURE` | `missing_node` |
| T12 | Bypassable soft dependency | `CONDITIONAL` with ≥2 routes | `soft_dependency_missing` |

The suite fixes outcomes but not every wire field. The server therefore uses the
narrow explicit inputs `demonstrated`, `mastered`, `retention_failed`,
`application_demonstrated`, `transfer_demonstrated`, `equivalents`, and
`planning.projected_load` / `planning.capacity`. Omitting a fact means the constraint
is absent, not that it passed. An edge with no strength is treated as hard; a
rejected, unsupported or deprecated edge status is ignored for blocking. Candidate
routes are the direct target route and the conservative soft-dependency-first route.
These are input encodings, not additional eligibility rules.

**Narrowest-reading cases, marked in code and tests:** T06 uses `mastered` plus
`retention_failed`; T07 uses `application_demonstrated` plus
`transfer_demonstrated`; T08 compares `planning.projected_load` with
`planning.capacity`; T09 accepts a non-empty `equivalents` entry as approved
equivalent evidence; T10 checks hard cycles reachable from the target; T11 checks
target-incident edges for missing nodes; and T12 represents routes as direct and
conservative candidates. The Notion pages define the outcomes, not these wire
shapes, so these are the narrowest explicit readings.

The four-catalog projection now emits 1,118 typed edges: 370 `requires` and 748 `applies`. The `recommends` type is accepted but unused because the catalog has no soft-edge data; method records are present with per-record provenance, and the second domain coverage pass maps 121/224 subtopics (22 full, 99 partial; 103 gaps remain).

### Mastery record gate

`qaz.complete` and `qaz.mastery` are separate paths. A mastery claim is accepted only
for a lesson with completion evidence and writes one `lesson.mastered` event to
`qaz/mastery-events.jsonl`. The record includes the rubric scores, scope, assessment
date, optional re-assessment date, product, verification test, failure path, defence,
limitation, archive note and mentor decision. A `revise` or `reenter` decision is a
routing rejection, not a mastery record. The QAZ window provides a claim form for the
most recently completed lesson; it sends the scored fields through `qaz.mastery`,
displays the resulting record count and receipt, and closes on success.

### Learner state model

`stitchreaperos/session/qaz_state.py` projects four evidence domains from
`STITCHREAPEROS_HOME/qaz/learner-state-events.jsonl`. It composes with the completion
and mastery ledgers; it does not replace or widen them.

| Domain | Recorded fact | Boundary |
|---|---|---|
| Relationship | One observable interaction moves six dimensions (`trust`, `rapport`, `respect`, `concern`, `friction`, `autonomy_support`) on a 0–100 scale from a 50 baseline | Never awards mastery; only a repair lowers friction, so a hint, a decline or a missed challenge is never punished |
| Mastery state | `unknown → introduced → practicing → provisional → demonstrated → retained → transferable` | `introduced`/`practicing` cite completion evidence; `provisional` and above cite a scored mastery record at M0/M4/M5/M7 floors; a recorded state cannot regress or repeat |
| Quest | `locked → available → offered → accepted → active → blocked → ready_to_turn_in → completed/failed/abandoned/archived` | Every transition names the state the caller saw; a stale choice is rejected without a write |
| Memory | `world_fact`, `player_action`, `learning_evidence`, `preference_explicit`, `relationship_event`, `open_question`, `correction`, `quest_commitment` | Explicit consent is required; a correction names its target and keeps the original in the projection; Vera claims are out of scope |

Every event carries a caller-supplied request id. Replaying it returns the stored
event, identical duplicate lines project once, and conflicting payloads for one id
are refused. `QazApp` owns the model and exposes `learner_state()`; the
`qaz.state` intent serves it, and the QAZ window renders relationship,
quest, mastery-state and memory counts; the only write path is the
`hint_requested` observation through `qaz.hint`. The Notion event model
import remains open. `test_qaz_state.py` covers the boundaries above, including
save/load and no Vera scope; `test_session_server.py` covers the round trip.

## Invariants

1. **One terminal.** StitchRIP is the terminal; the Godot view is a renderer.
2. **One body.** `main.tscn` is canonical; no duplicate `.glb` or second avatar rig.
3. **Python owns the session and PTY.** Godot does not invent phase or window truth.
4. **One scope per agent.** Vera, QAZ and the session do not read each other's records
   without an explicit contract.
5. **No hidden model.** There is no language model in the loop by default; adding one
   is a product decision with a provenance cost.
6. **Every action has a receipt.** A claim names its evidence; a recommendation names
   its inputs; a failure names its next check.
7. **Reversible first.** Destructive actions are staged, backed up or refused.
8. **The Lich is optional.** The terminal and the files work if the narrative layer is
   removed.

## What is not here yet

- the Notion event model and the remaining 103 domain-map gaps (the local
  four-catalog view, completion/mastery/learner-state ledgers, matrix v1, the T01–T12
  evaluator, the relationship/quest/memory model and a second 121/224 domain pass
  exist; `qaz.state` exposes the model and one hint write exists);
- the 20-layer OS control tree;
- an installer, image or recovery path;
- an interaction and motion review of the body and desktop.

The gap audit records each one with evidence. The roadmap puts them in dependency
order.
