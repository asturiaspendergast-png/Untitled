# VERA BISHOP — done, not done, and what to build next

**Written:** 2026-10-26, after the standing-goals pass (5.2.13) and the owner's
decision to park Pass 2; **revised after 5.2.16** closed the crash and trust
items. **Basis:** `VERA_STATUS_2026-10-26.md`, the pass list in §5 of that
document, `CHANGELOG.md` through 5.2.16, and the current test suite.

Statuses: **done** (behaviour in the tick, tested), **open** (real work owed and
unblocked), **gated** (needs a measurement or a decision first), **blocked**
(needs an asset or tool only a machine/owner can supply).

## 1. What is done and actually running

| Area | State | Proof |
|---|---|---|
| One ordered tick: sense → attend → verify → appraise → decide → act → learn → remember → consolidate | done | `test_loop.py` (150 ticks), `test_services.py` |
| Five senses with isolated failures; attention bounded | done | `test_senses.py` |
| Möbius two-traversal verification; contradictions held open | done | `test_mobius.py`, `test_contradictions.py` |
| Memory lifecycle: verbatim → gist → trace → residue, rehearsal, force-recall, restart | done | `test_memory_lifecycle.py`, `docs/MEMORY.md` |
| Consolidation: repeated subjects become one semantic record with evidence ids | done | `test_consolidation.py` |
| Recollection: a thin memory becomes a cue and moves her | done | `test_recollection.py` |
| Reinforcement, adaptation, association, contradiction engines: persisted, idempotent | done | `test_wiring.py` |
| Cognition scaffold 068–079: implemented, run each tick, telemetry | done | `test_cognition_scaffold.py` |
| One steering channel: harmful contact demotes that action on that subject, decays, persists, replay-safe | done | `test_causal_suppression.py`, `test_causal_persistence.py` |
| Standing goals: up to three, look/move only, preconditions, deadlines, persisted | done | `test_goals.py`, `goal_probe.py` |
| Body: anatomy, joints, injury/healing, face, 39-bone rig, Godot bridge | done in Python and scene; engine run needs `GODOT_BIN` | `test_body.py`, `test_godot_rig.py` |
| Body persistence: position, energy, pose, injuries and the healing clock survive a restart; the tick has a commit order | done | `test_body_persistence.py`, `body_probe.py` |
| Intentions from consolidation: a default run derives one goal per tick from a summary, pursues it, keeps it across restarts and re-derives a lost write | done | `test_goal_derivation.py`, `goal_derivation_probe.py` |
| One tick, one commit: ten JSON stores staged into `tick.json`, applied as a set, replayed by `build()` after a cut-short apply, byte-identical on replay | done | `test_tick_commit.py`, `tick_commit_probe.py` |
| Point trust: `known:true`/`known:false` flags, trust only while true, goals and cues gated, a false point owes one spoken objection | done | `test_point_trust.py`, `point_trust_probe.py` |
| QAZ Academy: 360 lesson packs, BM25F retrieval with line-accurate citations | done; Phase 4 gated | `qaz_academy` tests, `catalog/BLOB_INDEX_PLAN.md` §10 |

The suite at this snapshot: **480 tests, OK, 5 skipped** (29 test files). No
runtime dependency outside the standard library.

## 2. What is closed, and what is not done

**Closed in 5.2.16** — implementation `99a5a57`, snapshot index `23cd345`:

| Item | What closed it | Proof |
|---|---|---|
| The tick's stores were separate files | `trunk/commit.py` stages all ten JSON stores into `tick.json` and applies them from that render; `build()` replays a journal left by a cut-short apply before opening any store. The Codex stays outside the journal by stated boundary (live SQLite, its own transactions). | `tests/test_tick_commit.py` (13 tests); `tools/tick_commit_probe.py` shows body=11 / memory=10 / zero tick-11 records before recovery, then all ten on 11 with the records restored and a second replay byte-identical. |
| A goal could not be about something out of sight | The owner's trust rule replaced the design question with a gate: derivation may propose a `move` goal from a remembered point only when its last flag is `known:true`; a point found false cannot seed a goal and abandons one already open. | `tests/test_point_trust.py` (23 tests) covers derivation, due/abandon, cue gating and the one spoken objection. |

**Still open, in the owner's requested order:**

| # | Item | State | Why it is not done | Nearest concrete step |
|---|---|---|---|---|
| 1 | **QAZ Phase 4 — track adapters** | gated | The Phase 3 measurement attributed the 46% paraphrase miss to corpus vocabulary, not ranking. An adapter is only worth building where it beats BM25F on the gold set, and the synonym-layer-versus-embeddings choice is still the owner's. | Choose synonym layer or embeddings; then measure the adapter against the committed gold set before building it. |
| 2 | **Android host protocol** | gated | No JDK, Kotlin compiler or Android SDK here, so no Kotlin can be built or verified. Pass 3 names a Python reference implementation as the next testable piece. | Specify the host protocol and implement the Python reference against it; the Kotlin port follows on a machine with the toolchain. |
| 3 | **Checkpoints (107), entity identity (109)** | parked by owner | The loop already persists its state; labels are canonical, so alias resolution changes no decision. Pass 2 is closed until a concrete observable behaviour exists. | Do not start without that definition. |
| 4 | **Real sensors** | blocked | Needs hardware. | `SensePort` is the right boundary; no work here. |
| 5 | **APK / terminal C++ bridge** | blocked / deferred | Needs export templates, JDK and Android SDK; the terminal is deferred while Vera is unfinished. | None until the toolchain exists. |
| 6 | **LLM conversation** | deliberate seam | Language is template-built from percepts so it cannot hallucinate; the router refuses the direct/code routes. | A model client is a design decision, not a missing adapter. |
| 7 | **Grok archives, `Vera stuff.zip`, Notebook 102 leftovers** | blocked / done | Archives are absent from this workspace; 102's repair is proven and committed. | Owner must upload anything that is still missing. |

## 3. Recommended order

1. **QAZ Phase 4 decision** — needs the owner: synonym layer or embeddings.
   Bring the Phase 3 numbers to that decision rather than building both.
2. **Android host protocol** — the only Android work that can be verified here;
   specify it and implement the Python reference. Kotlin waits for a toolchain.
3. **Checkpoints (107) / identity (109)** — remain parked until the owner names
   an observable behaviour they should produce. No code should guess one.
4. **Real sensors, APK, LLM conversation** — blocked or deliberate seams, not
   work items for this tree.

The crash and trust items are closed; the next decision is the owner's, so the
order above starts with the smallest question that needs an answer rather than
with more code.
   Larger than 1 and 2, and it does not make Vera more capable; schedule after.

Items 5–9 stay parked or blocked; each has an explicit reason above, and none is
counted as done.

## 4. Update — 2026-10-27 (5.2.18–5.2.19)

- **Folder ingestion is done and measured.** `CodexBridge.ingest_folder` and
  `python -m vera_bishop.tools.ingest` read only allow-listed UTF-8 text, with a
  256 KB per-file cap and an 8 MB per-run cap. `--chunk-over-cap` streams a
  larger text file in parts (120k characters each, 64 MB/1000 parts maximum),
  each part carrying exact offsets and a parent hash. QAZ, fresh codex: **397
  files / 10,132,172 bytes / 57 parts / 452 records, 0 failed**, then **397
  files and 57 parts unchanged** on re-run. The two generated files are no
  longer skipped: `academy.json` 29 parts, `site/index.html` 28. Suite: **509
  tests, OK, 5 skipped**. Proof: `test_ingestion_bridge.py` (19 tests),
  `catalog/INGESTION_AND_QAZ_2026-10-27.md`.
- **The Drive folder `Ai models to eat` was empty** (0 children) at read time;
  no model file was eaten. Weights are not text and are refused by design;
  model cards/configs are the ingestible part.
- **QAZ persona scope was decided: tutor + ROE-first lab.** P01 voice/register/
  boundaries, P03 tutor policy, P06 simulated no-host lab, the P04 scope
  contract and the P02 session core are built in the separate `qaz-persona`
  repository (47 tests). P02's StitchRIP binding, P05's track generator and
  Vera's side of P04 remain open. The lab is a simulator, deliberately.
- No blanket rewrite of every script was attempted. The vendored reader's
  missing `Any` import, its under-counted `max_files_limit`, and the refusal of
  `VERSION` were fixed; a wholesale rewrite without a measured defect would be
  a regression risk, not a strengthening.

## 5. Update — 2026-10-27 (5.2.20) — QAZ is at the prompt

- **P02, P04 and P05 are closed on the persona side.** The `qaz` builtin lives
  in `vera_bishop/limbs/qaz.py` and is attached by `leaves/stitchrip.py`; a turn
  runs through `QazSession`, prints its move, citation and `qaz-persona` scope.
- **Citations resolve to ingested records.** `qaz cite PROG-L0-01-01` names the
  stored pack (`file:qaz_academy/lessons/programming/PROG-L0-01-01.md`, 8,306
  chars) and the `academy.json#part-0007-of-0029` chunk with charset offsets
  `760386..760401`. A lesson not in the record set is reported as not ingested.
- **P05 track:** 93-lesson programming graph over 360 lessons, prerequisite
  order, fail-closed on unknown ids and cycles. `qaz done PROG-L0-01-01` writes
  a completion record in `qaz-persona`; only that shortens the track. An
  ingested pack is availability, not mastery.
- **P04 proved both ways:** `ScopedSearch` refuses `vera-bishop` before any
  query; a test writes records in both scopes and attempts the crossing read.
  Bug found and fixed: `CodexBridge.count()` counted the whole codex file, so
  with the QAZ corpus in the same home `vera status` claimed 452 records as
  Vera's. Counts are scoped now: Vera reports **0** of 452.
- **Lab stays off by default:** an ROE alone returns `lab_locked`; enablement is
  a separate typed act; an action is refused until both exist.
- **Measured:** `python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full`
  exits 0 with the output quoted in `catalog/INGESTION_AND_QAZ_2026-10-27.md`.
  Main suite **531 tests, OK, 5 skipped**; persona repository **86 tests, OK**.
- **Still open:** Android host (no toolchain here), QAZ Phase 4 adapter decision
  (synonym layer vs embeddings), real sensors, LLM conversation seam. The
  persona's own repo now says exactly what remains; nothing above is claimed as
  done that is not tested.

## 6. Update — 2026-10-28 (5.2.21–5.2.22) — the engine check exists, and the counts are true

- **The Godot avatar was run, not just read.** Godot 4.3.stable is installed at
  `~/godot-tools/`; `python -m vera_bishop.tools.godot_live_check --ticks 200`
  exits 0: 39 bones, no capsule fallback, four poses, 2.06 units moved, chest
  swing 1.2°, jaw swing 7.7°, 18 subtitles, 148 arrivals, a `self_image` palette
  reaching the scene light, 625 memory records. No display, so still no rendered
  frame — a behavioural proof, not a visual one.
- **Every suite in the workspace was run together:** 1,644 tests, 0 failures —
  545 (workspace core), 545 (split repo, 66 declared skips), 391 (StitchReaperOS),
  86 (QAZ persona), 77 (QAZ Academy). `recovery_smoke --check` and
  `mirror_check` both exit 0.
- **Version and counts corrected:** `VERSION` said 5.2.17 while the changelog
  had reached 5.2.21; it is now 5.2.22. `docs/MEMORY.md` and the cognition
  inventory advertised 480/409 tests; both name the measured 545.
- **The split-repo copy is now guarded by a test**, not by memory
  (`tools/mirror_check.py`, `tests/test_mirror.py`, 194 files by SHA-256).
- **Next workstream, by the owner's direction:** the educational packages and the
  QAZ Academy syllabus, integrating what already exists. The ordered list is
  `catalog/VERA_STATUS_2026-10-28.md` §5; the QAZ Phase 4 adapter choice remains
  the owner's decision.
