# VERA BISHOP — what exists, what is missing, 2026-10-26

Written after reading the two new uploads and building the recollection pass.
Every number here is reproducible from this tree; the command is given next to it.

---

## 1. What runs today

`python -m unittest discover -s vera_bishop/tests -t .` → **247 tests, OK, 5 skipped**
(16 test files). Runtime code is 10,244 lines of Python outside `tests/`; the
vendored codex is included in that count and is itself unchanged.

| Layer | Modules | What it actually does | Proof |
|---|---|---|---|
| `root/` | identity, brogue, laws, manifest | who she is, the voice register, seven invariants, a manifest that imports every layer | `test_laws.py`, `test_brogue.py` |
| `bark/` | contracts, workspace, ports, errors | every value that crosses a branch is a typed contract; workspace refuses entries without provenance | `test_services.py` |
| `trunk/` | loop, kernel, bus, bridge | one ordered tick: sense → attend → verify → appraise → decide → act → learn → remember | `test_loop.py` (150-tick run) |
| `perception/` | 5 organs + `big_five` | sight, hearing, touch, scent, taste, four phases each, failures isolated | `test_senses.py` |
| `cognition/` | attention, appraisal, mobius, lattice | bounded attention, distance-weighted appraisal, two-pass verification, residual activation | `test_mobius.py`, `test_lattice.py` |
| `memory/` | codex_bridge, working, recollection | durable Codex store, bounded working memory, **recalled records → cues → movement** | `test_recollection.py`, `test_services.py` |
| `affect/` | personality | OCEAN traits modulating Plutchik emotions, valence/energy, relationship | `test_loop.py`, `test_brogue.py` |
| `learning/` | reinforcement | prediction error → reliability for `action@context` | `test_loop.py` |
| `expression/` | avatar, voice | accepted intent → kinematic step + Godot frame; speech built from real percepts | `test_avatar.py`, `test_godot_bridge.py` |
| `action/` | executive, router, front | one intent per tick with a reason; deterministic routing in front of a model | `test_services.py`, `test_tools.py` |
| `limbs/` | godot bridge, terminal, android, stitchrip, tools | bodies and hosts; arithmetic/units/algebra/curriculum as checked tools | per-tool tests |
| `tools/` | recovery_smoke, router_eval, memory_probe, godot_live_check | harnesses that measure rather than promise | run them |

## 2. What changed today

**Recollection.** The loop already recalled every tick and used `len(hits)`;
the records themselves were discarded. Now:

- `codex_bridge.remember_percept` writes `label:<subject>` and `at:x,y` as tags,
  so memory can be read back without parsing prose;
- `branches/memory/recollection.py` turns tagged records into `MemoryCue`s —
  sighting counts, newest point wins, confidence capped at 0.8;
- the loop asks memory about the residual thought first, then about what has
  left the room, and only then about what is visible. Asking about the thing in
  front of her returns records of the thing in front of her: a mirror, not a
  memory;
- `executive.decide(..., cues=...)` gains rule 6b: move to a remembered point
  with the sighting count in the reason. One return trip per subject, spent when
  used, which removed a measured 26-tick pacing loop.

Measured, with the command that reproduces it:

```bash
python -m vera_bishop.tools.memory_probe --ticks 200
```

```
ticks 200 · codex records 789 · recall calls 200 · with any hit 8
memory-guided moves 1   (tick 24, 'lamp', 4 sightings)
```

One return trip in 200 ticks is honest and small, and the reason is the sandbox:
things rarely leave it. The mechanism is exercised properly in
`tests/test_recollection.py` (12 tests), which removes an object from the world
and asserts she walks back to where she saw it, then proves the cue survives a
restart. The test count went 235 → 247.

## 3. What the new uploads contained

| Upload | Verdict |
|---|---|
| `Vera Bishop Brain.zip` (60 KB) | **Scaffold, not source.** 210 files, only 13 non-empty. Two "master" text files are generic Python/C++ syntax cheat-sheets. The only real content is a socket bridge sketch: Python holds short-term memory, C++ holds long-term, `memory_transfer.py` loops data across. That is the `backdoor.cpp` idea from `TOODO.txt`, and it is already superseded by the Codex. **Not merged.** |
| `StitchReaperApp.zip` (7.8 KB) | Stub Android app: `MainActivity` + five empty fragments (game, terminal, file manager, lessons, settings). UI only, no logic. Kept as a layout reference. |
| `ArcaneWardrobeRPG-*.zip` (14 files, 8 distinct builds, 13–81 MB) | **The wardrobe is present, and it is the real one.** `ArcaneWardrobeRPG-Full-Project-v0.7.0` is `ArcaneWardrobeRPG-v7`: a Kotlin/Jetpack-Compose creator plus a Godot 4.7.2 gameplay slice, carrying **1,279 `.glb` modules** (638 selectable assets in the app, the same set mirrored under `godot_gameplay/assets/`), five body profiles, six glTF morph targets and a weighted skeleton. |
| **No APK anywhere readable** | The project's own README says it plainly: *"a compiled APK is not included… No APK has been successfully compiled in this authoring workspace."* An Android CI workflow is present so GitHub Actions can build one. So the APK was never uploaded because it was never built — see §4, gap 8. |
| `Vera stuff.zip` (**5.2 GB**) | **Unread.** The Drive download tool refuses anything that large for its staging area, and the direct URL needs a browser login. Split it into parts under ~4 GB and it can be read the same way as the rest. |

Reference repos also arrived (`ChatGPT-main`, `cocos2d-x`, `espeak-ng`,
`awesome-machine-learning`, `cryptography`, `conda`, `airflow`…). They are
reading material, not dependencies; nothing from them is copied into the tree.

## 4. What is still missing

Statuses follow the project's own register: **open** (real work owed),
**seamed** (boundary exists, thing behind it does not), **blocked** (needs an
asset or device only the owner can supply).

| # | Gap | Status | Why it matters |
|---|---|---|---|
| 1 | **Consolidation** — nothing ever compresses memory | open | 789 records in 200 ticks is ~4 per tick, unbounded. The 2024 brief says compress at five similar observations; that rule was never built. She will drown in her own log. |
| 2 | **Lessons do not survive a restart** | open | `Reinforcement` is constructed fresh in `build()`; reliability is in memory only, while everything else persists. She relearns the same lesson every launch. |
| 3 | **The sandbox has no consequences** | open | `CONSUME` and `TOUCH` return `ok=True` whether or not anything happened, and nothing hurts. A learner with no failure can only learn that everything works. |
| 4 | **No goals** | open | Each tick decides from scratch with a dwell-breaker for repetition. She reacts well and pursues nothing. |
| 5 | **The archive is not merged** (~210 scripts) | open | Register C: three passes, one per branch cluster. Only the thought lattice has been ported. |
| 6 | **No real sensors** | blocked | Camera, microphone, accelerometer, chemical sensors. An organ implements `SensePort`; that boundary is already right. |
| 7 | **No LLM / no conversation** | deliberate seam | Language is template-built from percepts, so it cannot hallucinate. `direct` and `code` routes refuse instead of inventing. |
| 8 | **Real rig + APK** | blocked, and smaller than it looked | Vera's bridge drives seven poses. The wardrobe rig ships **four clips — Idle, Walk, Run, Cast** — so `look`, `talk`, `reach`, `drink` and `rest` have no source animation to import yet. The meshes are its own README's "iterative blockout assets, not artist-finished sculpts". The APK has never been compiled. |
| 9 | **No C++ terminal bridge** | open | StitchRIP is Python; a C++ host would bind through the same `vera` builtin. Not started, and not needed while the terminal is deferred. |

## 5. The next three passes, in order

**Pass 1 — Consolidation.** Written as the next engineering step because gap 1
compounds: every tick makes the log less usable. Cluster repeated `label:`
records into one `semantic` summary with evidence ids and support count, never
revising an original (Law 4), idempotent against a watermark. Deliverable: a
compression ratio from a committed command, plus a test that a summary exists
only when support ≥ 5 and that originals are untouched.

**Pass 2 — Consequences, then persisted learning.** Give the world the ability
to say no: hot kettle, sharp knife, bitter substance. Tag action records with
`outcome:` and `room:`, then let recollection use them, and store
`Reinforcement.reliability` in the Codex so a restart keeps the lesson. This is
what makes passes 1 and today's recollection worth having.

**Pass 3 — Goals.** One to three standing intentions with preconditions, a
source, and an abandonment rule. The executive consults them after survival and
before exploration. This is the difference between a loop that reacts and an
agent that is doing something.

Blocked on the owner: authoring the five missing animation clips or accepting
four poses and a `look`/`talk`/`reach` fallback (gap 8); real sensors (gap 6);
and splitting `Vera stuff.zip` if it holds anything not already in the tree.

One compatibility note for gap 8: the wardrobe's Godot slice targets **4.7.2**,
while Vera's placeholder rig targets **4.3**. The character should be imported
into Vera's project rather than the other way round, because the bridge and the
pose names live on Vera's side.

## 6. How to check any of this

```bash
python -m unittest discover -s vera_bishop/tests -t .     # 247 tests, OK, 5 skipped
python -m vera_bishop.leaves.headless --ticks 40          # watch her live
python -m vera_bishop.tools.memory_probe --ticks 200      # recollection numbers
python -m vera_bishop.tools.router_eval                   # routing accuracy
python -m vera_bishop.tools.recovery_smoke                # recovered archive status
```
