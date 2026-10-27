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

## 2. What is not done

| # | Item | State | Why it is not done | Nearest concrete step |
|---|---|---|---|---|
| 1 | **The tick's stores are separate files** | **done (5.2.16)** | `trunk/commit.py` stages all ten JSON stores into `tick.json` and applies them from that render; `build()` replays a journal left by a cut-short apply before opening any store. The probe cuts the apply between `body.json` and `memory_lifecycle.json`, shows body=11 / memory=10 / zero tick-11 records, then recovery landing all ten on 11 with the records restored and a second replay byte-identical. The Codex stays outside the journal by stated boundary (live SQLite, its own transactions). | Nothing owed. `tests/test_tick_commit.py` (13 tests) pins the contract; `tools/tick_commit_probe.py` reproduces the numbers. |
| 2 | **A goal cannot be about something out of sight** | **done (5.2.16), by the trust rule** | Derivation may propose a `move` goal from a remembered point only when that point's last flag is `known:true`. The owner's rule replaced the design question with a gate: trust is the last known point being true, never a guess; a point found false cannot seed a goal, and it abandons one already open. | Nothing owed. `tests/test_point_trust.py` (23 tests) covers derivation, due/abandon, cue gating and the spoken objection. |
| 3 | **QAZ Phase 4 — track adapters** | gated | The Phase 3 measurement attributed the 46% paraphrase miss to corpus vocabulary, not ranking. An adapter is only worth building where it beats BM25F on the gold set, and the synonym-layer-versus-embeddings choice is still the owner's. | Choose synonym layer or embeddings; then measure the adapter against the committed gold set before building it. |
| 4 | **Android host protocol** | gated | No JDK, Kotlin compiler or Android SDK here, so no Kotlin can be built or verified. Pass 3 names a Python reference implementation as the next testable piece. | Specify the host protocol and implement the Python reference against it; the Kotlin port follows on a machine with the toolchain. |
| 5 | **Checkpoints (107), entity identity (109)** | parked by owner | The loop already persists its state; labels are canonical, so alias resolution changes no decision. Pass 2 is closed until a concrete observable behaviour exists. | Do not start without that definition. |
| 6 | **Real sensors** | blocked | Needs hardware. | `SensePort` is the right boundary; no work here. |
| 7 | **APK / terminal C++ bridge** | blocked / deferred | Needs export templates, JDK and Android SDK; the terminal is deferred while Vera is unfinished. | None until the toolchain exists. |
| 8 | **LLM conversation** | deliberate seam | Language is template-built from percepts so it cannot hallucinate; the router refuses the direct/code routes. | A model client is a design decision, not a missing adapter. |
| 9 | **Grok archives, `Vera stuff.zip`, Notebook 102 leftovers** | blocked / done | Archives are absent from this workspace; 102's repair is proven and committed. | Owner must upload anything that is still missing. |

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
