# VERA BISHOP — what exists, what is missing, 2026-10-26

> **Historical status snapshot (2026-10-26); current status is the project register.** Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).

Updated after the point-trust and atomic-commit pass (5.2.16); the goal
derivation, recollection, body and memory-lifecycle sections below are from the
passes that preceded it. Every number here is reproducible from this tree; the
command is given next to it.

---

## 1. What runs today

`python -m unittest discover -s vera_bishop/tests -t .` → **480 tests, OK, 5 skipped**
(29 test files). Runtime code is 20,516 lines of Python outside `tests/`
(`find vera_bishop -name '*.py' -not -path '*/tests/*' | xargs wc -l`); that
includes `tools/` and the vendored codex, which is itself unchanged.

| Layer | Modules | What it actually does | Proof |
|---|---|---|---|
| `root/` | identity, brogue, laws, manifest | who she is, the voice register, seven invariants, a manifest that imports every layer | `test_laws.py`, `test_brogue.py` |
| `bark/` | contracts, workspace, ports, errors | every value that crosses a branch is a typed contract; workspace refuses entries without provenance | `test_services.py` |
| `trunk/` | loop, kernel, bus, bridge, commit | one ordered tick: sense → attend → verify → appraise → decide → act → learn → remember → consolidate; **ten stores staged into `tick.json` and committed by one rename** | `test_loop.py` (150-tick run), `test_tick_commit.py` |
| `perception/` | 5 organs + `big_five` | sight, hearing, touch, scent, taste, four phases each, failures isolated | `test_senses.py` |
| `cognition/` | attention, appraisal, mobius, lattice, contradiction, association | bounded attention, distance-weighted appraisal, two-pass verification, residual activation, **claims held open until two agreements**, **subject → outcome links for warnings** | `test_mobius.py`, `test_lattice.py`, `test_wiring.py` |
| `memory/` | codex_bridge, working, recollection, lifecycle, consolidation, points | durable Codex store, bounded working memory, **recalled records → cues → movement**, **decay → gist → trace → residue with rehearsal and force-recall**, **repeated subjects → one semantic record with evidence ids**, and **where a thing was, flagged true/false, trusted only while true** | `test_recollection.py`, `test_memory_lifecycle.py`, `test_consolidation.py`, `test_point_trust.py` |
| `affect/` | personality | OCEAN traits modulating Plutchik emotions, valence/energy, relationship | `test_loop.py`, `test_brogue.py` |
| `learning/` | reinforcement, adaptation | prediction error → reliability for `action@context`; **harm lowers a bounded exploration parameter**; both are written to disk and restored | `test_loop.py`, `test_consequences.py`, `test_wiring.py` |
| `expression/` | avatar, anatomy, face, rig, voice | intent → pose program → anatomy clamp → solved frame (39 bones + 7 face bones); 58 joints with kinds, ranges, injury and healing | `test_body.py`, `test_avatar.py`, `test_godot_rig` |
| `action/` | executive, router, front | one intent per tick with a reason; refuses an act it has learned to regret, an open conflict, or a warning; **a consolidated subject is not a destination**; deterministic routing in front of a model | `test_services.py`, `test_tools.py`, `test_consequences.py`, `test_wiring.py` |
| `limbs/` | godot bridge, terminal, android, stitchrip, tools | bodies and hosts; the wardrobe rig extended to 39 bones; arithmetic/units/algebra/curriculum as checked tools | per-tool tests |
| `sandbox/` | world, map graph, life grid | rooms, objects, heat, sharp edges and substances; **the world, not her motor commands, is the only source of injury** | `test_consequences.py` |
| `tools/` | recovery_smoke, router_eval, memory_probe, consolidation_probe, wiring_probe, body_probe, goal_derivation_probe, tick_commit_probe, point_trust_probe, extend_rig, verify_godot_rig, godot_live_check | harnesses that measure rather than promise | run them |

## 2. What changed today

**One tick, one commit; a point is trusted only while true — 5.2.16.** The
last crash window is closed: `trunk/commit.py` stages all ten JSON stores into
`tick.json` and applies them from that staged text, and `build()` replays a
journal left by a cut-short apply before opening any store. The probe cuts the
apply between `body.json` and `memory_lifecycle.json` — body=11, memory=10,
zero records for tick 11 — then shows recovery landing all ten on 11 with the
three records restored and a second replay byte-identical. The Codex stays
outside the journal (live SQLite, its own transactions).

`branches/memory/points.py` adds the owner's trust rule: every observed point
carries `known:true` or `known:false` plus `deceived`/`reverified` history, and
trust is exactly the last flag being true. Untrusted points cannot become move
goals or recollection cues; a true point found empty underfoot flips, abandons
its goal on that tick, and owes one spoken objection (`speak`, target
`deception`). Seeing the thing again re-trusts the new point without erasing
that it lied. Flags and objections persist in `points.json`, inside the same
commit. Thirteen tests in `tests/test_tick_commit.py`, twenty-three in
`tests/test_point_trust.py`; two `test_body_persistence` cases were rewritten
to the new contract (their old failure mode no longer exists) and the rest of
the suite was not weakened.

**Three recovered behaviours crossed into the tick.** 5.2.8 wires adaptation
(105), association (106) and contradiction (108) through `build()`, with 24 new
tests. All three are native rewrites, not imports: each keeps a tick clock, a
bounded state, an atomic JSON file and an idempotence guard.

- **Adaptation** moves one parameter the executive reads, `exploration`: harm
  −0.12 (−0.06 more at 30 J), success +0.002 (+0.02 on contact), bounded to
  [0.05, 0.95]. It ran 0.55 → **0.24** in 40 ticks, and the executive's touch
  rule now requires `exploration ≥ 0.3`, so a hurt agent stops reaching;
- **Association** counts subject → outcome links (256 maximum, weakest evicted)
  and saves them. It produced 5 links and **4 warnings** in 40 ticks; the
  executive says the warning, reinforcement separately avoids the act;
- **Contradictions** holds a claim open while the traversals disagree and closes
  it after two verified traversals, saved to `contradictions.json`. The forced
  scenario opens at tick 2, refuses at ticks 2 and 3, then acts at tick 4.

A consolidated summary now changes a choice: `known_subjects()` removes familiar
things from the executive's destination list. The test waits for the real tick-12
summary and shows the same percept set choose `cat` without it and `spoon` with
it. On the 40-tick probe there are 9 summaries and 3 known subjects, and the
first decision that uses one is tick 13.

```bash
python -m vera_bishop.tools.wiring_probe --ticks 40
```

```
normal run            40 ticks
adaptation            0.55 -> 0.24 (40 updates)
actions               {'consume': 1, 'look': 2, 'move': 28, 'speak': 5, 'touch': 4}
association links     5 {'tea': 'burn', 'kettle': 'burn', 'knife': 'cut'}
warnings              4
contradictions        open 0, closed 0 (none in this circuit)
summaries / known     9 / ['cat', 'knife', 'lamp'] (first used at tick 13)
after restart         tick clock 48 · adaptation 0.24 -> 0.256
                      warnings 3 · consume@tea 0.35, 0 attempts in 8 ticks
forced disagreement   tick 2 open 1, speak contradiction · tick 4 closed 1, consume tea
```

The persistence is real, not a file that loads and freezes: after the restart
the tick clock resumes at 48, adaptation keeps moving (the eight resumed safe
acts raise it to 0.256), and the restored association fires warnings at ticks 42
and 43. `leaves/headless.py` and `limbs/godot_server.py` now assemble through
`build(home)` for the same reason.

**Checkpoints (107) and entity identity (109) remain unwired, deliberately.**
The loop already persists its own state, so a checkpoint manager would write a
second copy with no observable effect; and every label in this world is already
canonical, so alias resolution would add a table and change no decision.

**Repetition became a claim, and the room got consequences.** 5.2.7 added the
missing projection over her life records and the first causes in the sandbox.

- `branches/memory/consolidation.py` groups records by subject every twelve
  ticks. Five experiences across three ticks, mean salience ≥ 0.35 and a score
  ≥ 0.5 produce one `semantic` record citing up to eight evidence ids. The
  originals are not edited or deleted; consumed ids are persisted, so a repeat
  run and a restart are both idempotent;
- `World.apply` now returns a typed `Outcome`. Hot tea burns (8 J, energy −0.02)
  and stays in the cup to cool; the kettle is 0.92 hot; the knife delivers 60 J
  to `wrist_r` and the anatomy grades the injury;
- `Reinforcement` saves to `reinforcement.json` on every tick and `build()`
  restores it. Specific lessons (`consume@tea`, `touch@knife`) steer the
  executive; the general `action@verdict` estimate still learns alongside them.

```bash
python -m vera_bishop.tools.consolidation_probe --ticks 60
```

```
ticks 60 · codex 0 -> 297 · life 189 records (6396 bytes)
consolidation runs 5 · summaries 18 · sources 151 · summary bytes 1137
source/summary 5.63 · mean support 8.39
sample 'repeatedly saw: lamp — 10 times between tick 46 and tick 57'
hurt: tick 2 consume tea 8 J (burn) · tick 5 touch kettle 18 J
      tick 9 touch knife 60 J -> sprain wrist_r (heals tick 39)
lesson consume@tea 0.35 · touch@knife 0.3875
after restart consume@tea 0.35, 0 consumes in 12 ticks
```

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
restart.

**Memory with an age.** The Codex keeps what happened; it never loses anything,
so it cannot say what she can still bring back. `branches/memory/lifecycle.py`
is a second, deliberately destructive store: a record is written whole, then
compressed one-way through four levels as ticks pass. Each level holds strictly
fewer bytes than the one above and the floor still names the event. Recalling is
rehearsal and slows decay (the spacing effect); force-recall pays rising effort
for a reconstruction that is close, never lossless, and gets worse with
repetition. Same seed and tick sequence produce byte-identical output, and a
process restart keeps both level and decay anchor.

```bash
python -m vera_bishop.tools.memory_demo
```

```
verbatim   25 bytes  fidelity 1.000  saw cat — at (3.1, 2.0)
gist       18 bytes  fidelity 0.912  saw cat (3.1, 2.0)
trace      13 bytes  fidelity 0.826  saw cat 3 1 2
residue     6 bytes  fidelity 0.213  cat|t0
unrehearsed  trace 85.71 eff.age · rehearsed (×3)  verbatim 21.82 eff.age
force recall  fidelity 0.455 → 0.440 → 0.213 at cost 2 → 3 → 4
```

The loop writes up to two attended percepts, actions, utterances and real energy
losses per tick, rehearses the thinnest memory whose subject is in front of her,
and — executive rule 4b — says a degraded memory out loud once per record per
level. Voice carries what is left: `I remember it thin: saw cat 3 1 2.` The
headless Godot run now reports the store on every pass:

```
subtitle  ... I remember it thin: saw cat 3 1 2. This.
memory    686 records, levels {'verbatim': 154, 'gist': 342, 'trace': 186, 'residue': 4}
PASS
```

The model, the decay math, the effort costs and the deliberate omissions are in
`vera_bishop/docs/MEMORY.md`. 31 tests cover the rules, including the negative
ones: nothing reaches zero presence, force-recall never reaches 1.0, and rehearsal
never restores what compression dropped.

**A body with a face.** The Godot swap happened in the direction that was
agreed: the wardrobe character was imported into Vera's project, not the other
way round. The asset could not do what she needs — no jaw, eye, brow or finger
bone — so seventeen bones were added by `tools/extend_rig.py` and the
thirty-three affected meshes re-bound. Verified, not assumed:

```bash
python -m vera_bishop.tools.extend_rig \
  --source vera_bishop/limbs/godot_project/assets/characters/wardrobe_sorceress_source.glb \
  --check vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb
```

```
bind error 4.98e-07 m over 4010 vertices, 39 bones
jaw isolation -0.0404 m (negative = upper lip still, lower lip moving)
OK
```

Underneath it, `anatomy.py` gives her 58 joints in six mechanical kinds, with
named axes and ranges; her own motor commands are clamped at a limit and
reported, and only an impact can sprain, dislocate or fracture. A swelling knee
narrows its arc, a dislocation locks until it is reduced after 8 ticks, a
fracture holds at zero for 240. `face.py` drives 17 FACS units from her actual
Plutchik state, her pain and the letters she is saying, with deterministic
blinks. `rig.py` is the channel table between the two skeletons.

The frames changed shape: protocol **v2** carries the solved body — 39 bone
rotations and 7 face channels — and the Godot project no longer has an
`AnimationPlayer` or an `AnimationTree` at all.

Godot 4.3 was then downloaded and the project actually run, headless, against
her loop. Three defects came out of it that no static check could see: a parse
error in the probe (`:=` on an untyped node), a bridge that never retried if
Godot opened before the server, and an asset with no normals or UVs that made
importer LOD and tangent generation fail on all 514 primitives. All three are
fixed — the last in `extend_rig`, which now writes area-weighted normals and a
planar UV set.

```bash
GODOT_BIN=/path/to/godot python -m vera_bishop.tools.godot_live_check --ticks 200
```

```
frames 200 sent, 141 replies, 141 arrivals
poses look -> idle -> look -> walk -> ... · moved 1.95 units
subtitle  I can see the cat, I can see the lamp and I can see the window_frame.
bones     chest swing 1.2 deg, jaw swing 7.1 deg
PASS
```

That jaw number is the point: the probe reads the bone back out of the
`Skeleton3D`, so the face is not just arriving in a packet. **What remains
unseen** is a rendered frame — no display or X server here, so materials,
lighting and cloth intersections are unverified. The README says so.

The test count went 235 → 247 (recollection) → **284** (body).

## 3. What the new uploads contained

| Upload | Verdict |
|---|---|
| `Vera Bishop Brain.zip` (60 KB) | **Scaffold, not source.** 210 files, only 13 non-empty. Two "master" text files are generic Python/C++ syntax cheat-sheets. The only real content is a socket bridge sketch: Python holds short-term memory, C++ holds long-term, `memory_transfer.py` loops data across. That is the `backdoor.cpp` idea from `TOODO.txt`, and it is already superseded by the Codex. **Not merged.** |
| `StitchReaperApp.zip` (7.8 KB) | Stub Android app: `MainActivity` + five empty fragments (game, terminal, file manager, lessons, settings). UI only, no logic. Kept as a layout reference. |
| `ArcaneWardrobeRPG-*.zip` (14 files, 8 distinct builds, 13–81 MB) | **The wardrobe is present, and it is the real one.** `ArcaneWardrobeRPG-Full-Project-v0.7.0` is `ArcaneWardrobeRPG-v7`: a Kotlin/Jetpack-Compose creator plus a Godot 4.7.2 gameplay slice, carrying **1,279 `.glb` modules** (638 selectable assets in the app, the same set mirrored under `godot_gameplay/assets/`), five body profiles, six glTF morph targets and a weighted skeleton. |
| **No APK anywhere readable** | The project's own README says it plainly: *"a compiled APK is not included… No APK has been successfully compiled in this authoring workspace."* An Android CI workflow is present so GitHub Actions can build one. So the APK was never uploaded because it was never built — see §4, gap 8. |
| `Vera stuff.zip` (**5.2 GB**) | **Unread.** The Drive download tool refuses anything that large for its staging area, and the direct URL needs a browser login. Split it into parts under ~4 GB and it can be read the same way as the rest. |
| `Random find` (populated 2026-10-26 06:02) | **No new source.** A 210-script archive and master document byte-identical to `v5.2.0/vera_src`, a Java/Chaquopy Android reference that embeds a separate Build 211 tree, and a root-only Vite workspace with no `src/`. The Android package's own import sweep and bridge tests pass here (1 + 5 tests); its Build 211 pytest suite and Gradle build were not run. See `catalog/INTAKE_2026-10-26_RANDOM_FIND.md`. |

Reference repos also arrived (`ChatGPT-main`, `cocos2d-x`, `espeak-ng`,
`awesome-machine-learning`, `cryptography`, `conda`, `airflow`…). They are
reading material, not dependencies; nothing from them is copied into the tree.

## 4. What is still missing

Statuses follow the project's own register: **open** (real work owed),
**seamed** (boundary exists, thing behind it does not), **blocked** (needs an
asset or device only the owner can supply).

| # | Gap | Status | Why it matters |
|---|---|---|---|
| 1 | **Consolidation** — the Codex log never compresses | **built as a projection** | Repeated subjects now become one `semantic` record with a support count, a tick window and evidence ids. The verbatim originals remain, by Law 4: the summary is an index, not a deletion, so the record count still grows. Grouping is by exact label, not meaning. |
| 2 | **Lessons do not survive a restart** | **built** | `reinforcement.json` is written atomically every tick and restored by `build()`. A restored `consume@tea` = 0.35 produced 0 consumes in 12 ticks. |
| 3 | **The sandbox has no consequences** | **built** | Hot tea burns, the kettle is hot to the touch, the knife cuts; the world names the impact and the anatomy grades it. The measured run produced one grade-1 wrist sprain. |
| 4 | **No goals** | **built, and now derived** | `branches/action/goals.py` keeps up to three standing intentions, each with a source, preconditions, a statement and a deadline. Rule 4d consults them after survival and social obligations and before exploration; only `look` and `move` are allowed, so a goal cannot bypass the reliability gate or a causal demotion. Goals persist in `intentions.json`, complete on looking/arriving, and are abandoned on the tick clock. Since 5.2.15 a default run derives one intention per tick from consolidated memory (support ≥ 5, seen within 60 ticks, visible now, 120-tick cooldown per subject), so the ledger is no longer host-only; `derive_goals=False` restores the reactive run. |
| 5 | **The archive is not merged** (~210 scripts) | **partly — four engines, plus the cognition scaffold** | Consolidation (103), adaptation (105), association (106) and contradiction (108) are rewritten into the live loop with tests. 068 and 070–079 are implemented and run once per tick as a `ScaffoldCognition` frame; 069 was already real and is unchanged. One scaffold output now steers: a harmful contact demotes that exact action on that subject for up to 60 decaying ticks. Checkpoints (107) and entity identity (109) remain unwired for stated reasons. |
| 6 | **No real sensors** | blocked | Camera, microphone, accelerometer, chemical sensors. An organ implements `SensePort`; that boundary is already right. |
| 7 | **No LLM / no conversation** | deliberate seam | Language is template-built from percepts, so it cannot hallucinate. `direct` and `code` routes refuse instead of inventing. |
| 8 | **Rig, then APK** | rig **done**, APK still blocked | The missing clips no longer matter: poses are solved from her anatomy instead of imported, and the rig now has 39 bones including jaw, eyes, brows, lips and fingers. What remains is the APK — never compiled, and needing export templates plus a JDK/Android SDK. A Chaquopy Android reference project arrived on 2026-10-26, but it embeds a separate Build 211 tree; its Gradle build was not run here. |
| 9 | **No C++ terminal bridge** | open | StitchRIP is Python; a C++ host would bind through the same `vera` builtin. Not started, and not needed while the terminal is deferred. |

### The recovered core: wired, rewritten, or still on the shelf

| Module | State in the live tick |
|---|---|
| 101 coordinator | reference only; its weight arithmetic is checked by `recovery_smoke` |
| 102 experience | the support/replay idea informs consolidation; the class is not imported |
| 103 consolidation | **rewritten** as `branches/memory/consolidation.py`, with tick clocks instead of wall clocks; summaries steer the executive |
| 104 reinforcement | the tree's own `branches/learning/reinforcement.py` persists; the recovered engine is reference only |
| 105 adaptation | **rewritten** as `branches/learning/adaptation.py`: one bounded `exploration` parameter, harmed down and success up, persisted |
| 106 association | **rewritten** as `branches/cognition/association.py`: subject → outcome links, used for warnings, persisted |
| 107 checkpoints | **not wired, deliberately** — the loop already persists its state; a second snapshot has no observable effect |
| 108 contradictions | **rewritten** as `branches/cognition/contradiction.py`: open on disagreement, close after two verified traversals, persisted |
| 109 entity identity | **not wired, deliberately** — every label in this world is canonical, so alias resolution would change no decision |
| 099–100 | run in `recovery_smoke`; still report the archive's 11 `core.cognition` placeholders because that tool measures `archive_extract/vera_core_v1`, not the live rewrite. The live package now has all eleven implemented. |
| 068–079 | **implemented and wired in the live tree**: 069 `attention` was already real and is unchanged; 068 is a real package surface with `MODULE_EXPORTS`; 070–079 are completed in `branches/cognition/`. `ScaffoldCognition` runs them once per tick and publishes `TickReport.mobius["scaffold"]` and `state()["scaffold"]`. Its one behavioural output is a decaying causal demotion of a harmful action on the subject that hurt her; in the default run reinforcement's own estimate usually refuses the repeat first. The archive copies remain the original placeholders. See `catalog/VERA_COGNITION_SCAFFOLD_INVENTORY.md`. |

This is the honest boundary of "all lost scripts". The recovered files all
import and compute, but importing is not the same as being part of her
behaviour. Four engines now cross that line — 103, 105, 106 and 108 — each with
a behavioural test through `VeraLoop.tick`, and one scaffold signal crosses it in
restricted form: the harmful-contact demotion, tested end to end in
`tests/test_causal_suppression.py`. Checkpoints and identity are left on the
shelf rather than wired to a counter — the owner confirmed that decision on
2026-10-26 (see Pass 2 below).

## 5. The passes, in order

**Pass 1 — Goals — built (5.2.13).** One to three standing intentions with
preconditions, a source and an abandonment rule, consulted by the executive
after survival and social obligations and before exploration. The ledger is in
`branches/action/goals.py`; only `look` and `move` are permitted, so a goal
cannot reach past a learned safety gate. It persists in `intentions.json`,
reports through `TickReport.mobius["goals"]` and `state()["goals"]`, and is
demonstrated by `python -m vera_bishop.tools.goal_probe`: a look goal fires at
tick 1, a move goal fires at ticks 2–3 and completes on arrival, tick 4 is her
own choice again, an unreachable goal is abandoned at tick 6, and all three
records reopen after a restart with their deadlines.

**Pass 1b — Derivation — built (5.2.15).** The ledger is no longer host-only:
`GoalDerivation` turns a consolidated summary into one intention per tick —
support ≥ 5, seen within 60 ticks, visible now, no open twin, no event or
namespaced label, 120-tick cooldown per subject — and the executive pursues it
through the same rule 4d. `python -m vera_bishop.tools.goal_derivation_probe`
shows `move:lamp:12` born from ten sightings and acted on at tick 13; a restart
on the derive tick keeps it open and still pursues it at 15 and 17; restoring
the pre-derive `intentions.json` (a lost goal write) leads to re-derivation at
tick 13 and the same pursuit. Eleven tests in
`tests/test_goal_derivation.py`; seventeen in `tests/test_goals.py`.

**Pass 2 — The rest of the recovered core.** Only checkpoints (107) and
entity identity (109) remain unwired, and both are waiting on a decision rather
than an adapter: checkpoints duplicate state the loop already persists, and
identity resolution has nothing to resolve while labels are canonical. Wiring
them just to move a row in a table would be dishonest.

**Parked by the owner on 2026-10-26.** Checkpoints (107) and entity identity
(109) stay unwired until a concrete observable behaviour is defined for one of
them. Re-opening this pass needs that definition, not an adapter; without it the
pass remains closed rather than quietly implemented as telemetry. The eleven
`core.cognition` modules (068–079) are no longer on that list: 069 was already
real, and this pass implemented 068 and 070–079 and runs them through
`ScaffoldCognition` once per tick, with telemetry in `TickReport.mobius` and
`state()`. One of their outputs now influences a choice, and only one: a harmful
contact's causal link demotes that exact action on that subject for up to 60
returning ticks. It is a filter over candidates the executive already had, it
decays, its evidence is persisted in `causal.json`, reopened by `build()`, and
recorded idempotently (channel + tick + direction), and it does not generalise.
Nothing else from the scaffold steers.

**Pass 3 — The Android host.** The Kotlin boundary is named in the conversion
plan and the capability probe exists, but this workspace has no JDK, Kotlin
compiler or Android SDK, so no Kotlin service can be compiled or verified here.
A host protocol with a Python reference implementation is the next testable
piece; the Kotlin port follows on a machine that can build it.

The sequenced backlog that follows from this section is
`catalog/VERA_PRIORITIES_2026-10-26.md`. Its first item — body-state
persistence — closed in 5.2.14 with `branches/expression/body_store.py` and
`tools/body_probe.py`: position, energy, injuries and the healing clock survive
a restart, and the tick's save order makes causal evidence a write-ahead record
of the body commit. Its second — intentions derived from consolidated memory —
closed in 5.2.15: a default run now forms `move:lamp:12` from ten sightings,
pursues it on tick 13, keeps it across a restart, and re-derives it if the
`intentions.json` write is lost. Its third — one atomic commit for the tick's
stores — closed in 5.2.16: `trunk/commit.py` stages all ten JSON stores into
`tick.json`, and that single rename is the commit. A cut-short apply is
replayed by `build()` before any store is opened, so body, memory and every
other clock land on the same tick. The Codex stays outside the journal, by
stated boundary rather than omission.

**The trust rule (5.2.16).** `branches/memory/points.py` gives every remembered
point a flag tag, `known:true` or `known:false`, with `deceived` and
`reverified` as history. Trust is exactly the last flag being true: a false
point is never trusted and a point with no record is not trusted either. A
point that was true and is found empty underfoot flips to false, abandons any
move goal to it on that tick, and owes an objection she says once
(`speak`, target `deception`). Seeing the thing again at a new point re-trusts
the new point without rewriting the old history. The flag, the objection and
the acknowledgement persist in `points.json` and are part of the same commit.

Blocked on the owner: real sensors (gap 6); the APK build (gap 8, needs tooling
only a real machine can install); and splitting `Vera stuff.zip` if it holds
anything not already in the tree. The Grok workspace archives (§3 of the
conversion plan) are **not in this workspace**, so their contents could not be
classified or converted this pass.

The five missing clips are no longer a blocker. That decision has been made by
building past it: a pose is a motor program clamped by her anatomy, so the four
shipped clips are unused. The wardrobe project targets Godot 4.7.2 and Vera's
body targets 4.3; the character was imported into Vera's project, which is the
direction that keeps the bridge and the pose names on her side.

## 6. How to check any of this

```bash
python -m unittest discover -s vera_bishop/tests -t .     # 480 tests, OK, 5 skipped
python -m unittest vera_bishop.tests.test_point_trust -v        # 23 trust tests
python -m unittest vera_bishop.tests.test_tick_commit -v        # 13 commit tests
python -m unittest vera_bishop.tests.test_memory_lifecycle -v   # 31 memory tests
python -m unittest vera_bishop.tests.test_consolidation -v      # 12 consolidation tests
python -m unittest vera_bishop.tests.test_wiring -v             # 24 wiring tests
python -m vera_bishop.tools.consolidation_probe --ticks 60      # summaries, burns, restored lesson
python -m vera_bishop.tools.body_probe --ticks 10               # body across restart, both crash windows
python -m vera_bishop.tools.goal_derivation_probe               # a goal from memory, restart, lost write
python -m vera_bishop.tools.tick_commit_probe                   # a cut-short apply, recovery, byte-identical replay
python -m vera_bishop.tools.point_trust_probe                   # true -> false -> objection -> restart -> reverified
python -m vera_bishop.tools.wiring_probe --ticks 40             # three engines, summary, restart
python -m vera_bishop.leaves.headless --ticks 40          # watch her live
python -m vera_bishop.tools.memory_demo                   # bytes, fidelity, force-recall
python -m vera_bishop.tools.memory_probe --ticks 200      # recollection numbers
python -m vera_bishop.tools.router_eval                   # routing accuracy
python -m vera_bishop.tools.recovery_smoke                # recovered archive status
python -m vera_bishop.tools.verify_godot_rig              # scene + rig contract
python -m vera_bishop.tools.extend_rig --source <in.glb> --check <out.glb>   # bind proof
```
