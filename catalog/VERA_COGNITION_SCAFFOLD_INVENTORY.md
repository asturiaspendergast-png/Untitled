# Vera cognition scaffold — inventory, implementation, wiring

**Date:** 2026-10-26
**Scope:** modules 068 and 070–079 under `core/cognition/`, and their live
counterparts in `vera_bishop/branches/cognition/`.
**Source of record:** `v5.2.0/vera_src/kernel/VERA_BISHOP_BUILD_211_RUNTIME_KERNEL/core/cognition/`
and `docs/VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260_v2.md`, scripts 068–079
(lines 1236–1615) plus the 070 conversation revision note (line 4417).

This note records what the archive actually contained before the work, what the
master document says each module is for, and exactly where the live
implementation and its wiring now live. It is an inventory and a map, not a
claim that the modules are a complete cognitive architecture.

## 1. What was there

Module 069 is the one real implementation in the group and was left alone. The
rest were either absent or stopped before they did the thing their name says.

| # | Archive file | Lines | What the body actually did |
|---:|---|---:|---|
| 068 | `core/cognition/__init__.py` | 0 | Empty package marker. |
| 069 | `core/cognition/attention.py` | 115 | Real bounded attention: candidate fields, score, decay, task boost, `select`, `primary`, `explain`. **Unchanged.** |
| 070 | `core/cognition/causal.py` | 3 | `CausalModel.relate()` returned `{"cause": cause, "effect": effect, "strength": 0.0}`. No evidence, no types, no direction check. |
| 071 | `core/cognition/cellular_memory.py` | 45 | A real synchronous field step, but no seed/read/serialise surface and no bound on what is stored. Docstring: "A generalized cellular field inspired by local-interaction systems. It is NOT Conway's Game of Life. Cells carry semantic/continuous state." |
| 072 | `core/cognition/concepts.py` | 17 | `get_or_create` and a one-way `link`; no activation step, traversal, bound or serialisation. |
| 073 | `core/cognition/hypotheses.py` | 15 | A dataclass and `rank()`; no add, support, contradict, prune or persistence. |
| 074 | `core/cognition/metacognition.py` | 8 | Returned a dict with `needs_verification = confidence < 0.6`; no verdict, reason, or boundary handling. |
| 075 | `core/cognition/planning.py` | 10 | `build(goal)` returned one `PlanStep`; it could not advance, complete or abandon. |
| 076 | `core/cognition/prediction.py` | 3 | `predict(state)` returned `{"prediction": None, "confidence": 0.0}`. A true stub. |
| 077 | `core/cognition/reasoning.py` | 4 | `infer(facts)` returned `conclusion: None`; the docstring said "start with explicit, inspectable rules". No rules existed. |
| 078 | `core/cognition/thought_lattice_adapter.py` | 10 | Called `seed_concept` / `active_concepts`, names the v4.7 lattice used; neither method exists on this tree's `ThoughtLattice` (`seed` / `active`). |
| 079 | `core/cognition/working_memory.py` | 32 | Bounded working memory with `time.time()` in `created_at` and in `activation()`. The formula was real; the clock made eviction unreplayable. |

The eleven entries in `tools/recovery_smoke.py`'s `GAPS` are ten of these
placeholders (070–079, 3–45 lines each) plus 069, which is not a placeholder at
all: `archive_extract/vera_core_v1` never received `attention.py`, while the
canonical copy is the complete 115-line implementation. The recovered file is
still a placeholder; the live package is a rewrite. Those are different objects
and the tool now says so. Line counts in both the tool and this table are
`len(text.splitlines())` of the canonical copy, not `wc -l`.

## 2. What the master document specifies

The master document reproduces the same bodies for 068–079, so it is not a
second implementation. Two places add design intent:

- **070 conversation revision (line 4417):** a "substantially expanded bounded
  symbolic causal model": provenance-aware evidence, competing support and
  opposition, temporal relations, bounded confidence/strength, explanations,
  prediction-support queries, conflict inspection, serialisation/restoration,
  graph-facing support. The governing rule retained explicitly: *correlation
  does not automatically become causation.*
- **099 cognitive integration contract
  (`archive_extract/vera_core_v1/tests/cognition/test_cognitive_integration.py`):**
  imports all cognition modules; requires `CausalEvidence`,
  `CausalRelationship`, `CausalModel`, `CausalGraph`, `CausalStatus`,
  `TemporalRelation`, `EvidencePolarity`; `relate()` preserves cause/effect;
  `observe()` and `to_dict`/`from_dict` round-trip an observation;
  directionality is one-way; strength stays in `[-1, 1]` and confidence in
  `[0, 1]`; `infer_temporal_relation()` distinguishes BEFORE, SIMULTANEOUS and
  AFTER.

For the other modules the archive bodies and docstrings are the only spec. Where
they were ambiguous, the implementation chooses the smallest faithful behaviour
and documents the choice in the module docstring.

## 3. What was wired before this pass

A live-tree grep **before the change** found no import of any of these modules
from `vera_bishop/trunk/`, `vera_bishop/branches/`, `vera_bishop/limbs/` or the
loop:

```bash
grep -rn --exclude-dir=archive_extract --exclude-dir=v5.2.0 \
  --exclude-dir=intake --exclude-dir=.archive-staging --exclude-dir=drive_dl \
  --exclude-dir=split_repos --exclude-dir=__pycache__ \
  -E 'cellular_memory|thought_lattice_adapter|cognition\.(causal|prediction|reasoning|concepts|planning|working_memory)' \
  vera_bishop
```

It returned no runtime import. `branches/cognition/` had no `__init__.py`; it
was a namespace package. Her attention came from a native rewrite
(`branches/cognition/attention.py`), and the live residual lattice is
`branches/cognition/lattice.py`. `split_repos/vera-bishop/` was a separate,
older snapshot when this inventory was written; since 2026-10-28 it is a
byte-identical mirror of this package (commit `516a765`), and the equality is
now enforced rather than remembered: `python -m vera_bishop.tools.mirror_check`
exits 1 on any difference (194 files compared by SHA-256, ignoring only
`__pycache__` and `*.pyc`), and `vera_bishop/tests/test_mirror.py` runs it in
the suite.

## 4. What was implemented

All live files are in `vera_bishop/branches/cognition/`.

| # | Live file | Completed behaviour |
|---:|---|---|
| 068 | `__init__.py` | Real package surface exporting every public class and function; `COGNITIVE_MODULES` and the explicit `MODULE_EXPORTS` number → module → required names table. |
| 069 | `attention.py` | Left unchanged, re-exported. |
| 070 | `causal.py` | `CausalEvidence`, `CausalRelationship`, `CausalModel`, `CausalGraph`, `CausalStatus`, `TemporalRelation`, `EvidencePolarity`; directed proposals, dated evidence, support/opposition, bounded strength/confidence, status, conflicts, `supports_prediction()`, `explain()`, `infer_temporal_relation()`, serialisation, capacity bound, self-cause rejection. |
| 071 | `cellular_memory.py` | Seed/read/step field with synchronous neighbours, bounded values, `active()`, `snapshot()`, `to_dict`/`from_dict`, dimension validation. |
| 072 | `concepts.py` | Co-occurrence links (one-way or symmetric), one-hop spreading activation with decay, activation cap, bounded concepts and associations, neighbours/top, serialisation. |
| 073 | `hypotheses.py` | Add/get, support and contradiction with diminishing arithmetic, ranked best, bounded set, explicit prune, serialisation. |
| 074 | `metacognition.py` | `MetaReview` with hold/verify/accept/reject and human-readable reasons; confidence and evidence-count thresholds are validated. |
| 075 | `planning.py` | Bounded plan with ordered steps, current/progress, advance, complete, abandon, no-op re-advance, serialisation. |
| 076 | `prediction.py` | Damped Holt-style level/trend predictor with error EMA, non-mutating `predict()`, explicit state forecasts, finite-value validation, serialisation. |
| 077 | `reasoning.py` | `Rule`, `Inference`, bounded forward chaining, weakest-premise confidence, fired-rule trace, explicit-negation conflicts, `default_rules()`, serialisation. |
| 078 | `thought_lattice_adapter.py` | One surface over both lattice vocabularies (`seed`/`seed_concept`, `active`/`active_concepts`), step, totals, dominant, snapshot, serialisation. |
| 079 | `working_memory.py` | Tick-clocked `WorkingItem.activation(now)`, capacity-bounded `note()` returning evictions, top/snapshot, duplicate-label refresh, serialisation. No wall clock. |

**070 semantics.** `relate()` is a proposal; `observe()` is evidence. Strength is
`(support − opposition) / (support + opposition + 1.0)`, so a single confident
observation cannot claim certainty. Confidence rises with support and is not a
calibrated probability. A relationship with both support and opposition is
`CONTESTED`; opposition alone is `REFUTED`. Timestamps are caller-supplied tick
units; when omitted, the model advances its own integer clock. There is no
`time.time()` in any new module.

## 5. Where the wiring lives

| Evidence | Location |
|---|---|
| Package exports and number registry | `vera_bishop/branches/cognition/__init__.py:37` (`COGNITIVE_MODULES`), `:57` (`MODULE_EXPORTS`) |
| Manifest nodes (import verification) | `vera_bishop/root/manifest.py` — `branches.cognition` through `branches.cognition.working_memory`, plus `branches.cognition.scaffold` |
| Per-tick pass | `vera_bishop/branches/cognition/scaffold.py:118` (`ScaffoldCognition`), `:281` (`observe`), `:435` (`status`) |
| Causal demotion | `scaffold.py:62` (`SUPPRESSION_WINDOW`), `:79` (`HARM_ACTIONS`), `:191` (`_suppression_for`), `:244` (`suppressions`), `:262` (`suppression_status`) |
| Causal persistence | `vera_bishop/branches/cognition/causal.py:42` (`SAVE_NAME`), `:426` (`save`), `:445` (`open`); `scaffold.py:148` (`bind_lattice`), `:158` (`open`), `:167` (`save`) |
| Executive skip | `vera_bishop/branches/action/executive.py:116` (`_demoted`), applied at `:291` (`consume`) and `:314` (`touch`) |
| Loop construction | `vera_bishop/trunk/loop.py:28` (import), `:136` (`self.scaffold = scaffold if scaffold is not None else ScaffoldCognition()`), `:137` (`bind_lattice`); `vera_bishop/__init__.py:83` (`ScaffoldCognition.open(home)`) |
| Candidate filter | `vera_bishop/trunk/loop.py:286` (`suppressions(tick, percepts.labels())`), passed at `:303` |
| Loop tick call | `vera_bishop/trunk/loop.py:370` (`scaffold_frame = self.scaffold.observe(...)`) |
| Per-tick save | `vera_bishop/trunk/loop.py:519` (`self.scaffold.save()`) |
| Tick telemetry | `vera_bishop/trunk/loop.py:502` (`TickReport.mobius["scaffold"]`) |
| State telemetry | `vera_bishop/trunk/loop.py:574` (`state()["scaffold"]`, read at the loop's tick) |
| Tests | `vera_bishop/tests/test_cognition_scaffold.py` — 26 tests, including the import registry, manifest agreement, determinism, and four real ticks; `vera_bishop/tests/test_causal_suppression.py` — 5 tests for the one steering channel; `vera_bishop/tests/test_causal_persistence.py` — 11 tests for the restart and replay paths |

The scaffold is **advisory except for one demotion**. It observes the tick after
the executive has already chosen an action, and publishes a frame. It does not
select an action, rewrite a claim, or bypass `MobiusCircuit`. The frame contains
the dominant label, top concepts, field total, working labels, plan and current
step, energy forecast, leading hypothesis, metacognitive verdict, rule
inference, causal relationship (when the world answered) and the lattice's
active concepts.

**The one exception.** A harmful contact writes a second causal link, keyed by
action and subject: `"<action>:<subject> -> harm"` (only `touch` and `consume`,
the two actions this world can answer with injury). While that link is supported
and young enough, `ScaffoldCognition.suppressions()` returns a bounded
`suppress` signal for exactly that pair, and the executive may skip the
candidate. Skipping is the whole mechanism: the ladder falls through to the
next rule it already had, so no candidate is invented. The signal decays
linearly across `SUPPRESSION_WINDOW = 60` ticks from the last harmful
observation and stops demoting below `SUPPRESSION_FLOOR = 0.25`. Measured:
8 J is demoted for 21 ticks, 18 J for 24, 60 J for 29; a second harmful
observation restarts and lengthens the window. Contrary evidence (`opposes`)
withdraws the signal. No wall clock and no randomness.

**It survives a restart.** The causal model — relationships *and* the dated
evidence behind them — is written to `causal.json` after every tick and reopened
by `build()`. The scaffold's other state (concepts, cell field, working set,
plan, hypotheses) is deliberately per-run: it is a reading of the current room,
not a lesson. Evidence carries an identity — channel, tick and direction — and
is accepted once, so replaying a tick after a reopen (or opening a store that
already contains a duplicate) leaves one observation and one demotion window.
Because the evidence keeps its tick timestamps, the decay clock resumes where
it stopped; `state()` reads the restore at the loop's current
tick, so the demotion is visible before the first post-restart tick. A link
learned at tick 10 from a harm = 18 J observation is still demoting at 34 and
expired at 35, before or after a reopen. `reset()` clears the lessons but keeps
the store address, so forgetting is not undone by the next launch.

**Measured redundancy, recorded rather than hidden.** A first harmful contact
also drives reinforcement's estimate for that pair to 0.3875 (touch) or 0.35
(consume), below the executive's 0.4 contact gate. In the shipped default the
loop therefore already refuses the repeat before the demotion is consulted, and
`TickReport.mobius["scaffold"]["suppression"]["demoted"]` stays empty while
`offered` is non-empty. The channel is the deciding reason only when that
estimate is neutral; the loop-level test holds it neutral in both branches for
that reason. This is one channel, not a general influence system.

`state()["scaffold"]` additionally exposes counts, the current plan, the
predictor's next forecast, the active demotions (`suppression.active`, with
expiry), the store address (`causal_store`) and the last frame, so the pass can
be inspected without reading a report list.

## 6. Verification

```bash
python -m unittest vera_bishop.tests.test_cognition_scaffold -v   # 26 tests, OK
python -m unittest vera_bishop.tests.test_causal_suppression -v   # 5 tests, OK
python -m unittest vera_bishop.tests.test_causal_persistence -v    # 11 tests, OK
python -m unittest discover -s vera_bishop/tests -t .             # 545 tests, OK (skipped=5), 2026-10-28
python -m vera_bishop.tools.recovery_smoke --check                 # SMOKE.json is current
```

Measured after the replay guard: the full suite ran **409 tests,
`OK (skipped=5)`**, zero failures — the previous 404 plus the 5 new ones. The
five skips are the pre-existing ones. The five new tests pin idempotent
evidence: a repeated tick is one observation with the same strength and expiry;
burn → save → reopen → re-observe → save is byte-identical with no `.tmp`; a
later burn at tick 40 still counts; a store containing a duplicate is collapsed
on open; and contrary evidence at the same tick is not mistaken for a replay. The restart test's own measurement: two copies of one home,
identical except that one lacks `causal.json`, both look at tick 3; at tick 4 the
restored home publishes `suppress` for `touch:hearth_stone` and looks, while the
twin touches the stone and takes 18 J again — with the action streams asserted
equal up to that tick. `recovery_smoke` still exits 0 and reports 11 archive gaps;
its output states that those describe the archive and that the live
implementations are in `branches/cognition`.

A real four-tick loop run (temporary home, `default_world()`) produced a frame
with `dominant='cat'`, six working labels, 256 field cells, forecast
`0.834172544` at `samples=4`, hypothesis `cat is present` at `0.586`, verdict
`verify`, and conclusion `be_cautious` from four fired rules; `state()["scaffold"]`
reported one causal relationship recorded on an earlier answered tick. That is
telemetry from the real tick path, not a module self-test.

## 7. Deliberate limits

- **No learned semantics.** Concepts and associations are label/weight tables,
  not embeddings. The corpus vocabulary gap recorded for QAZ retrieval is not
  addressed here.
- **070 confidence is a heuristic, not a probability.** It is bounded and
  auditable, and it deliberately does not call a single observation certain.
- **071 is a leaky local field, not a memory store.** Labels ride on cells; the
  field does not persist across a process restart.
- **075 plans are shallow.** One or more named steps, no preconditions, no
  sub-goals, no repair when a step fails.
- **076 predicts one scalar.** In the loop it forecasts energy only.
- **077 has no model calls.** It derives only from explicit `Rule` objects.
- **The demotion is one pair at a time.** It names an action and a subject;
  it does not generalise to "hot things" or to the action class, and it never
  overrides a safety limit or a Möbius refusal. Its evidence is persisted in
  `causal.json`, so the decay clock survives a restart. Recording is
  idempotent: evidence identity is `(source, timestamp, polarity)`, so the same
  tick observed twice (a replay, a reordered save, or a store written before
  the guard) is one observation, not two, and a duplicate already on disk is
  collapsed on open. A crash between the lifecycle save and the causal save
  still loses that tick's evidence — the guard prevents double-counting, it
  does not reconstruct a missing observation — and evidence is capped at 32
  entries per link, so an observation older than the retained window can be
  recorded again if replayed.
- **079 is not the trunk's `branches/memory/working.py`.** The trunk's older
  working memory still holds action results and evictions. Module 079 is the
  recovered v5 cognitive working memory, now tick-clocked and used inside the
  scaffold frame. The two are intentionally separate until the trunk is
  refactored; merging them would be a behavioural change outside this pass.
- **The archive is untouched.** `recovery_smoke` still reports the eleven
  archive placeholders because it measures `archive_extract/vera_core_v1`, not
  the live rewrite. Its output now says that explicitly.

## 8. Android / Kotlin boundary

This pass did not touch it. There is still no JDK, Kotlin compiler or Android
SDK in this workspace, so there is no compiled Kotlin and no APK claim. The
route decision — adapt the Chaquopy shell to launch this tree's loop, or write a
thin Kotlin/Java client over the existing loopback host protocol — remains a
user decision. The intake audit (`catalog/INTAKE_2026-10-26_RANDOM_FIND.md`)
records the reference without merging it.


---

## Appendix A — the recovered bodies, verbatim

Quoted from the canonical copy at
`v5.2.0/vera_src/kernel/VERA_BISHOP_BUILD_211_RUNTIME_KERNEL/core/cognition/`.
These are what the archive contained before the work; the live files in
`vera_bishop/branches/cognition/` are rewrites. 069 is omitted because it is
already a real implementation and was not changed.

### 068 `core/cognition/__init__.py` — 0 lines — package marker

```python

```

### 070 `core/cognition/causal.py` — 3 lines

```python
class CausalModel:
    def relate(self, cause, effect):
        return {"cause": cause, "effect": effect, "strength": 0.0}
```

### 071 `core/cognition/cellular_memory.py` — 45 lines

```python
from dataclasses import dataclass

@dataclass
class CognitiveCell:
    activation: float = 0.0
    salience: float = 0.0
    confidence: float = 0.0
    decay: float = 0.05
    label: str | None = None

class CognitiveCellField:
    """
    A generalized cellular field inspired by local-interaction systems.
    It is NOT Conway's Game of Life. Cells carry semantic/continuous state.
    """
    def __init__(self, width=24, height=24):
        self.width = width
        self.height = height
        self.cells = [[CognitiveCell() for _ in range(width)] for _ in range(height)]

    def step(self):
        next_grid = [[CognitiveCell() for _ in range(self.width)] for _ in range(self.height)]
        for y in range(self.height):
            for x in range(self.width):
                cell = self.cells[y][x]
                neighbors = list(self._neighbors(x, y))
                neighbor_activation = sum(n.activation for n in neighbors) / max(1, len(neighbors))
                state = max(0.0, cell.activation * (1.0 - cell.decay) + neighbor_activation * 0.10)
                next_grid[y][x] = CognitiveCell(
                    activation=state,
                    salience=cell.salience,
                    confidence=cell.confidence,
                    decay=cell.decay,
                    label=cell.label,
                )
        self.cells = next_grid

    def _neighbors(self, x, y):
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                if not dx and not dy:
                    continue
                nx, ny = x + dx, y + dy
                if 0 <= nx < self.width and 0 <= ny < self.height:
                    yield self.cells[ny][nx]
```

### 072 `core/cognition/concepts.py` — 17 lines

```python
from dataclasses import dataclass, field

@dataclass
class Concept:
    name: str
    associations: dict[str, float] = field(default_factory=dict)
    activation: float = 0.0

class ConceptNetwork:
    def __init__(self):
        self.nodes = {}

    def get_or_create(self, name):
        return self.nodes.setdefault(name, Concept(name))

    def link(self, a, b, strength=1.0):
        self.get_or_create(a).associations[b] = strength
```

### 073 `core/cognition/hypotheses.py` — 15 lines

```python
from dataclasses import dataclass, field

@dataclass
class Hypothesis:
    statement: str
    confidence: float = 0.5
    evidence: list[str] = field(default_factory=list)
    alternatives: list[str] = field(default_factory=list)

class HypothesisSet:
    def __init__(self):
        self.items: list[Hypothesis] = []

    def rank(self):
        return sorted(self.items, key=lambda h: h.confidence, reverse=True)
```

### 074 `core/cognition/metacognition.py` — 8 lines

```python
class MetaCognition:
    def review(self, conclusion, confidence, evidence):
        return {
            "conclusion": conclusion,
            "confidence": confidence,
            "evidence_count": len(evidence),
            "needs_verification": confidence < 0.6,
        }
```

### 075 `core/cognition/planning.py` — 10 lines

```python
from dataclasses import dataclass

@dataclass
class PlanStep:
    name: str
    status: str = "pending"

class Planner:
    def build(self, goal):
        return [PlanStep(name=f"work toward: {goal}")]
```

### 076 `core/cognition/prediction.py` — 3 lines

```python
class Predictor:
    def predict(self, state):
        return {"prediction": None, "confidence": 0.0}
```

### 077 `core/cognition/reasoning.py` — 4 lines

```python
class Reasoner:
    def infer(self, facts):
        """Start with explicit, inspectable rules; model calls can be added later."""
        return {"conclusion": None, "confidence": 0.0, "evidence": list(facts)}
```

### 078 `core/cognition/thought_lattice_adapter.py` — 10 lines

```python
class ThoughtLatticeAdapter:
    """Bridge the existing v4.7 ThoughtLattice into the v5 cognition layer."""
    def __init__(self, lattice):
        self.lattice = lattice

    def seed(self, concept, weight=1.0):
        self.lattice.seed_concept(concept, weight=weight)

    def active(self, top_n=5):
        return self.lattice.active_concepts(top_n=top_n)
```

### 079 `core/cognition/working_memory.py` — 32 lines

```python
from dataclasses import dataclass, field
import time

@dataclass
class WorkingItem:
    label: str
    salience: float = 1.0
    relevance: float = 0.5
    emotional_weight: float = 0.0
    source: str | None = None
    created_at: float = field(default_factory=time.time)

    def activation(self, now=None):
        now = now or time.time()
        age_minutes = max(0.0, (now - self.created_at) / 60.0)
        recency = 1.0 / (1.0 + age_minutes)
        return self.salience * (0.5 + self.relevance) * (1.0 + self.emotional_weight) * recency

class BoundedWorkingMemory:
    def __init__(self, capacity=7):
        self.capacity = max(1, int(capacity))
        self.items: list[WorkingItem] = []

    def note(self, item: WorkingItem):
        self.items = [x for x in self.items if x.label != item.label]
        self.items.append(item)
        self._trim()

    def _trim(self):
        while len(self.items) > self.capacity:
            weakest = min(self.items, key=lambda x: x.activation())
            self.items.remove(weakest)
```
