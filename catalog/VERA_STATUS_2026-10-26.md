# VERA BISHOP — what exists, what is missing, 2026-10-26

Updated after the memory-lifecycle pass; recollection and body sections below are
from the passes that preceded it. Every number here is reproducible from this
tree; the command is given next to it.

---

## 1. What runs today

`python -m unittest discover -s vera_bishop/tests -t .` → **315 tests, OK, 5 skipped**
(18 test files). Runtime code is 10,244 lines of Python outside `tests/`; the
vendored codex is included in that count and is itself unchanged.

| Layer | Modules | What it actually does | Proof |
|---|---|---|---|
| `root/` | identity, brogue, laws, manifest | who she is, the voice register, seven invariants, a manifest that imports every layer | `test_laws.py`, `test_brogue.py` |
| `bark/` | contracts, workspace, ports, errors | every value that crosses a branch is a typed contract; workspace refuses entries without provenance | `test_services.py` |
| `trunk/` | loop, kernel, bus, bridge | one ordered tick: sense → attend → verify → appraise → decide → act → learn → remember | `test_loop.py` (150-tick run) |
| `perception/` | 5 organs + `big_five` | sight, hearing, touch, scent, taste, four phases each, failures isolated | `test_senses.py` |
| `cognition/` | attention, appraisal, mobius, lattice | bounded attention, distance-weighted appraisal, two-pass verification, residual activation | `test_mobius.py`, `test_lattice.py` |
| `memory/` | codex_bridge, working, recollection, lifecycle | durable Codex store, bounded working memory, **recalled records → cues → movement**, and **decay → gist → trace → residue with rehearsal and force-recall** | `test_recollection.py`, `test_memory_lifecycle.py`, `test_services.py` |
| `affect/` | personality | OCEAN traits modulating Plutchik emotions, valence/energy, relationship | `test_loop.py`, `test_brogue.py` |
| `learning/` | reinforcement | prediction error → reliability for `action@context` | `test_loop.py` |
| `expression/` | avatar, anatomy, face, rig, voice | intent → pose program → anatomy clamp → solved frame (39 bones + 7 face bones); 58 joints with kinds, ranges, injury and healing | `test_body.py`, `test_avatar.py`, `test_godot_rig` |
| `action/` | executive, router, front | one intent per tick with a reason; deterministic routing in front of a model | `test_services.py`, `test_tools.py` |
| `limbs/` | godot bridge, terminal, android, stitchrip, tools | bodies and hosts; the wardrobe rig extended to 39 bones; arithmetic/units/algebra/curriculum as checked tools | per-tool tests |
| `tools/` | recovery_smoke, router_eval, memory_probe, extend_rig, verify_godot_rig, godot_live_check | harnesses that measure rather than promise | run them |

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

Reference repos also arrived (`ChatGPT-main`, `cocos2d-x`, `espeak-ng`,
`awesome-machine-learning`, `cryptography`, `conda`, `airflow`…). They are
reading material, not dependencies; nothing from them is copied into the tree.

## 4. What is still missing

Statuses follow the project's own register: **open** (real work owed),
**seamed** (boundary exists, thing behind it does not), **blocked** (needs an
asset or device only the owner can supply).

| # | Gap | Status | Why it matters |
|---|---|---|---|
| 1 | **Consolidation** — the Codex log never compresses | half open | The lifecycle store now compresses its own ageing copies (25 → 18 → 13 → 6 bytes) and keeps nothing deleted. Verbatim Codex originals still accumulate at ~3 per tick by Law 4; clustering them into summaries with evidence ids is still unbuilt. |
| 2 | **Lessons do not survive a restart** | open | `Reinforcement` is constructed fresh in `build()`; reliability is in memory only, while everything else persists. She relearns the same lesson every launch. |
| 3 | **The sandbox has no consequences** | open | `CONSUME` and `TOUCH` return `ok=True` whether or not anything happened, and nothing hurts. A learner with no failure can only learn that everything works. |
| 4 | **No goals** | open | Each tick decides from scratch with a dwell-breaker for repetition. She reacts well and pursues nothing. |
| 5 | **The archive is not merged** (~210 scripts) | open | Register C: three passes, one per branch cluster. Only the thought lattice has been ported. |
| 6 | **No real sensors** | blocked | Camera, microphone, accelerometer, chemical sensors. An organ implements `SensePort`; that boundary is already right. |
| 7 | **No LLM / no conversation** | deliberate seam | Language is template-built from percepts, so it cannot hallucinate. `direct` and `code` routes refuse instead of inventing. |
| 8 | **Rig, then APK** | rig **done**, APK still blocked | The missing clips no longer matter: poses are solved from her anatomy instead of imported, and the rig now has 39 bones including jaw, eyes, brows, lips and fingers. What remains is the APK — never compiled, and needing export templates plus a JDK/Android SDK. |
| 9 | **No C++ terminal bridge** | open | StitchRIP is Python; a C++ host would bind through the same `vera` builtin. Not started, and not needed while the terminal is deferred. |

## 5. The next three passes, in order

**Pass 1 — Codex consolidation.** The ageing half of gap 1 is built (lifecycle,
rehearsal, force-recall). What remains is the log: cluster repeated `label:`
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

Blocked on the owner: real sensors (gap 6); the APK build (gap 8, needs tooling
only a real machine can install); and splitting `Vera stuff.zip` if it holds
anything not already in the tree.

The five missing clips are no longer a blocker. That decision has been made by
building past it: a pose is a motor program clamped by her anatomy, so the four
shipped clips are unused. The wardrobe project targets Godot 4.7.2 and Vera's
body targets 4.3; the character was imported into Vera's project, which is the
direction that keeps the bridge and the pose names on her side.

## 6. How to check any of this

```bash
python -m unittest discover -s vera_bishop/tests -t .     # 315 tests, OK, 5 skipped
python -m unittest vera_bishop.tests.test_memory_lifecycle -v   # 31 memory tests
python -m vera_bishop.leaves.headless --ticks 40          # watch her live
python -m vera_bishop.tools.memory_demo                   # bytes, fidelity, force-recall
python -m vera_bishop.tools.memory_probe --ticks 200      # recollection numbers
python -m vera_bishop.tools.router_eval                   # routing accuracy
python -m vera_bishop.tools.recovery_smoke                # recovered archive status
python -m vera_bishop.tools.verify_godot_rig              # scene + rig contract
python -m vera_bishop.tools.extend_rig --source <in.glb> --check <out.glb>   # bind proof
```
