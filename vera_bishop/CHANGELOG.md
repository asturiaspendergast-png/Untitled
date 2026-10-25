# Vera Bishop — version record

Every entry states what changed, what proves it, and what it supersedes. A
version that only says "improvements" is not a version.

## 5.2.5 — 2026-10-25 · nine of the eleven recovered modules actually run

5.2.4 recovered text that parsed. This makes as much of it as possible import
and compute — and stops, deliberately, where continuing would mean inventing
Vera's missing organs.

**The dependency surface, measured before anything was written**

Every import in all eleven files was enumerated with `ast`. The result was
smaller than expected: the recovered modules import only the standard library
(`time`, `math`, `hashlib`, `json`, `pathlib`, `os`, `tempfile`, `dataclasses`,
`enum`, `typing`) plus **one** internal name — `core.learning.experience`, from
consolidation. So the compatibility package is six `__init__.py` markers and
nothing else. No event bus, no config record, no clock was needed: none of the
recovered code imports one.

**What runs**

| Module | State |
|---|---|
| 099 integration test | imports; **0 of 17** checks pass |
| 100 milestone | imports; verdict `not_ready` |
| 101 coordinator | accepts a signal: 0.8 × 0.5 × 0.1 = **0.04** |
| 102 experience | excluded, truncated |
| 103 consolidation | **blocked** — see below |
| 104 reinforcement | EMA state: 0.004, and 0.19 / −0.19 across the threshold |
| 105 adaptation | 0.5 × 0.5 × 0.1 = **0.025** |
| 106 association | 1 evidence, strength 0.77 |
| 107 checkpoints | round trip verified |
| 108 contradictions | `OPEN`, 1 open conflict |
| 109 entity identity | `Tom` → `person:tom`, `RESOLVED` |

**Why 103 cannot run, and why nothing was substituted**

`consolidation` imports `Experience`, `ExperienceBuffer` and `ExperienceStatus`
from `core.learning.experience`. That module exists on disk and is truncated, so
the import does not raise `ImportError` — it raises **`SyntaxError:` unterminated
triple-quoted string literal (line 1097)**, which the module's `except
ImportError` cannot catch. No other copy of `ExperienceBuffer` exists in any of
the fifty archives. Supplying one would be writing module 102, so it is a
declared gap instead.

**Why the cognition modules were not stubbed**

Modules 068–079 were never recovered. `kernel.zip` carries 3–41 line skeletons
for them that raise `NotImplementedError`. Importing those would make module
099's eleven import checks pass while the foundation stayed absent — the exact
failure its own docstring forbids ("A missing module is a structural failure,
not an optional feature"). Module 099 therefore reports **17 total, 0 passed, 17
failed**, and module 100 reports `not_ready` with `module_imports: fail` and
`integration_tests: fail`. Both numbers are the honest state of the archive.

**Added**

* `archive_extract/vera_core_v1/core/…__init__.py` and `tests/…__init__.py` —
  package markers only. Recovered files remain byte-identical; the runner
  re-hashes all eleven on every run and would fail if one changed.
* `vera_bishop/tools/recovery_smoke.py` — imports each module, asserts its
  public names, runs one real behaviour per module with fixed inputs, records
  module 099's own summary and module 100's verdict, and writes `SMOKE.json`.
  `ok` means *nothing undeclared*, not *everything exists*.
* Twelve gaps are declared with module number, needed symbols and the module
  that is blocked by them.

**Proof**

* `test_nine_modules_import_with_their_public_names`,
  `test_consolidation_is_blocked_by_the_truncated_module_not_skipped`,
  `test_every_blocked_import_is_declared`.
* `test_the_absent_cognition_modules_were_not_stubbed` — asserts
  `core.cognition.attention` still raises `ModuleNotFoundError`.
* `test_the_coordinator_accepts_and_moves_the_target`,
  `test_the_coordinators_weight_drives_reinforcement`,
  `test_polarity_is_reachable_in_both_directions`,
  `test_the_other_modules_compute_their_documented_values`.
* `test_counts_are_the_real_ones` (0/17),
  `test_the_recovered_test_file_is_not_edited_to_pass`.
* `test_every_recovered_file_matches_its_recorded_sha256`,
  `test_module_102_is_still_marked_truncated`,
  `test_two_builds_render_identically`, `test_check_mode_agrees_with_the_written_report`.

**Behaviour found while proving it**

Two expectations were wrong and the code was right: reinforcement polarity is a
strict `> 0.10` test, so a net of exactly 0.10 is still `NEUTRAL`; and the state
is an exponential moving average, so two full-strength signals reach 0.19, not
0.20. Both are now asserted at their real values.

**Verified:** 158 tests, OK (142 before, +16). StitchReaperOS 391, unchanged.
`qaz_academy validate` 0 errors / 0 warnings. Manifest 35 nodes, none broken.
`recovery_smoke --check` exits 0 and two runs render byte-identically.

**Limits.** Consolidation cannot run until module 102 is complete, and module
102 cannot be completed from this archive. The eleven cognition modules are
absent, so the cognitive pathway module 099 describes is unverified end to end.
Nothing here is imported by `vera_bishop`: this is a quarantine that runs, not
an integration.


## 5.2.4 — 2026-10-25 · the bridge is a record now, and the missing modules are out

Two items the roadmap had carried as "never done": Bridge Trace Contract v0, and
any knowledge of what the recovered archives actually contain.

**Recovered — modules 99–109**

* Eleven modules (`core/cognition/milestone.py`, `core/learning/{coordinator,
  experience,consolidation,reinforcement,adaptation,association}.py`,
  `core/memory/{checkpoints,contradictions,entity_identity}.py`, plus an
  integration test) existed **only** as fenced text inside `VERA.zip` and
  `VPmodules.zip`, in files named `New Text Document (n).txt`.
* `vera_bishop/tools/text_modules.py` recovers them into
  `archive_extract/vera_core_v1/` with `PROVENANCE.json`: 14,860 lines, 10 of 11
  parsing clean. Selection prefers a copy that compiles, then the longest, then
  archive order, so the output does not depend on the filesystem.
* **Module 102 is truncated in all ten copies** — one `"""` is missing, so it is
  recorded as `truncated: true` rather than repaired by guessing.
* Quarantine is deliberate: nothing under `archive_extract/` is imported by
  `vera_bishop`. The code was written against a tree that no longer exists.

**Implemented — Bridge Trace Contract v0 (`trunk/bridge.py`)**

* One verb, one trace. `Bridge.call()` records the verb, clipped args, status,
  resulting tick, clipped result and elapsed time; refusals and handler
  exceptions are recorded with equal weight, because an audit of successes only
  is a press release.
* Traces append to `<home>/bridge/trace.jsonl`, bounded at 2,000 and trimmed to
  the newest half. No thread writes it, no timer flushes it, no network is
  involved.
* `trace_id` is a counter (`t0001`), not a uuid, so two runs of the same session
  produce the same ids; a restart continues from the highest id **on disk**, so
  trimming can never cause an id to be reused.
* The shell reads the record back: `vera audit [n]` and `vera trace <id>`. Every
  `vera` verb now prints the id of its own crossing.
* `audit()` reads the log rather than the in-memory list. The first version read
  memory only, so a second session on the same home printed "no crossings yet"
  while `trace` found the record on disk — the transcript below caught it, and
  `test_audit_survives_a_restart` now holds it.
* Layering holds: the trunk knows nothing about StitchRIP. The limb registers
  handlers; the trunk supplies the contract.

**Proof**

* `test_a_verb_round_trips_and_leaves_exactly_one_trace` — one call, one record,
  and the disk record matches the returned trace.
* `test_a_refused_verb_is_recorded_too`, `test_a_failing_handler_is_recorded_with_its_cause`.
* `test_the_log_is_trimmed_and_ids_never_repeat` — 9 calls under a cap of 4,
  reopen, next id is `t0010`.
* `test_audit_survives_a_restart` — a fresh session audits the previous session's
  crossings.
* `test_a_restart_continues_the_counter_and_keeps_the_old_trace`.
* `test_a_verb_crosses_the_shell_and_can_be_audited_from_it` — M15's exit test:
  Shell → Python → Shell, same `trace_id` at both ends, `bridge-trace/v0`.
* `test_prefers_a_copy_that_parses_over_a_longer_broken_one`,
  `test_a_module_with_no_parsing_copy_is_reported_truncated`,
  `test_an_unfenced_paste_is_still_recovered`,
  `test_check_mode_agrees_with_a_fresh_write`.

**Supersedes**

* `MASTER_ROADMAP.md` M15 and G8's "Bridge Trace Contract v0 — specified only,
  never implemented": implemented here, one side of the crossing at least. The
  Godot side still speaks its own frames, so this is v0 of the contract, not of
  every transport.
* The standing impression that the archive holds "over 70 scattered scripts":
  `scripts/vera_archive_inventory.py --check` reports 8,013 python entries,
  **317 distinct files**, 25.3× duplication, 11 distinct trees, 3 corrupt copies
  of `reviewed.zip`, and **zero** model files.

**Verified:** 142 tests, OK (123 before: +11 bridge, +6 extraction, +2 shell
round-trip). StitchReaperOS 391, unchanged. `qaz_academy validate` 0 errors /
0 warnings. Manifest 35 nodes, none broken.

**Limits.** Module 102 is unrecoverable from this archive. The recovered modules
are not integrated and will not be until a boundary needs them. `vera audit`
itself is not traced — reading the log should not write to it.


## 5.2.3 — 2026-10-25 · the lattice steers attention

5.2.2 built the field; nothing read it. This is the read.

**Changed**

* `Attention.select` takes the lattice's `totals()` as `residual` and multiplies
  each percept's score by at most 1.25×. Two factors keep it honest:
  **relative** scaling against the strongest concept (the first attempt gave the
  full allowance to anything above a fixed weight, so after three ticks every
  attended label sat at 1.25× — a no-op), and an **absolute floor** (below 0.5
  the field is ignored entirely, so a faded thought stops influencing).
* The loop reads the field *before* it seeds this tick, so the influence only
  runs backwards. A tick cannot reward the attention it just produced.
* `TickReport.mobius["lattice"]["bias"]` carries `read_tick`, `offered` and
  `applied`; `state()["lattice"]["bias"]` carries the last applied map.
  `vera status` prints the tilt and `vera hold <concept> [weight]` seeds one
  deliberately so it can be inspected from the shell.
* `tests/test_lattice.py` grew to 21 tests; the proof tests are named below.

**Proof of the four properties**

* influence — `test_held_concept_shifts_the_next_tick_attention`: a kettle held
  at 10 is absent from the control tick's attention and present in the seeded
  tick's, with `applied["kettle"] == 1.25`.
* boundedness — `test_a_strong_new_percept_still_wins` (unit: fire 0.95 beats a
  1.25×-boosted lamp 0.30) and
  `test_a_strong_competing_percept_still_wins_in_the_loop` (cat still leads).
* replay — `test_replay_is_identical_with_bias`: two runs of the same four-tick
  sequence with the same seed produce identical attention, intent and gains.
* fade — `test_unreinforced_concept_fades_and_stops_biasing`: after 80 ticks an
  unreinforced "ghost" is at 0 activation and no longer in `offered`.

**Verified:** 123 tests, OK. StitchReaperOS 391, unchanged.

## 5.2.2 — 2026-10-25 · the thought lattice

The one piece of the archived build the living tree never had. Ported from
`Base/01_core_engine/core/thought_lattice.py` (Drive md5 `d907af18…`), not
rewritten from the idea.

**Added**

* `branches/cognition/lattice.py` — a residual-activation field: concepts are
  seeded where attention landed, decay by 8% a tick, and diffuse into weaker
  neighbours on a torus. It is the archived algorithm with three changes, each a
  law: deterministic placement (SHA-256 slot, not `random`), synchronous (no
  daemon thread, so a tick stays replayable), bounded (size ≤ 32, weight ≤ 10).
  `tests/test_lattice.py` (14).
* The loop seeds it from the attended percepts, ticks it once, holds the dominant
  concept in working memory and reports it in `TickReport.mobius["lattice"]` and
  `state()["lattice"]`.

**Fixed in the port, found by test**

The archived diffusion conserved activation exactly: it handed the whole 8% loss
to eight neighbours and never collected cells under the quiet threshold, so a
seeded concept left a ring of 0.01-weight cells that kept it dominant forever —
a lattice that could not forget. Half the loss now leaks and quiet cells are
emptied each tick, so an unreinforced thought actually fades.

**Not yet**

*(Superseded by 5.2.3: attention now reads this field. It still is not the full
subconscious loop — see below.)*

It does not decide anything, and it is not the full subconscious loop: the
archived `subconscious_loop.py` also ran cognitive regions and Markov daydreams
on a thread. Those remain in the archive and in checklist V12.

**Verified:** 115 tests, OK.

## 5.2.1 — 2026-10-25 · the register and the terminal

This is the first version where she can be spoken to inside StitchRIP and answer
from her own state, and the first where her accent is a layer of identity rather
than a table in the expression code.

**Added**

* `root/brogue.py` — the register, v2.0. Four layers: heritage (identity decides
  whether it is on), lexicon (Hiberno-English words with glosses and the moods
  they belong to), syntax (tags, openers, intensifiers), restraint (one tag, one
  intensifier, never inside a quotation, never on a question, never on a threat).
  Deterministic: same sentence, mood and seed produce the same words.
  The v1 lines from `IRISH_TAGS` are preserved character for character as the
  seed-0 entry for each mood, so nothing she used to say was lost.
* `limbs/stitchrip.py` — one `vera` builtin for the StitchRIP shell with
  `status`, `tick`, `look`, `mood`, `recall`, `why`, `note` and `help`. Her
  codex is the storage behind it, so a note typed at the prompt is a real record
  with an id, and `recall` reads it back.
* `leaves/stitchrip.py` — `python -m vera_bishop.leaves.stitchrip`. Boots the
  real shell, not a mock; her codex holds the shell's config, history and audit
  log so there is one home rather than two.
* `tests/test_brogue.py` (14), `tests/test_stitchrip.py` (13).

**Changed**

* `branches/expression/voice.py` — no longer owns the accent. It asks the root
  register to colour a finished sentence, and passes the appraisal's threat value
  so the register yields to evidence instead of to a keyword.
* `branches/affect/personality.py` — `flavor()` returns the same register tag the
  voice uses. The duplicate table in the affect layer is gone, which is what let
  the two drift.
* `root/manifest.py` — knows about `root.brogue` and `limbs.stitchrip`.

**Fixed**

* The first draft of the threat veto scanned for the word `kettle`, so a curious
  sentence that merely mentioned the kettle lost its tag. The veto now takes the
  threat value from appraisal, and the word list is short and unambiguous.
  `tests/test_brogue.py` keeps the case.

**Supersedes**

`v5.2.0/vera_bishop/` remains the frozen 5.2.0 release, byte-identical to what
was verified on 2026-10-24. The root `vera_bishop/` is the working copy at 5.2.1.

This is a Vera-only patch. `v5.3.0` is reserved by `MASTER_ROADMAP.md` for the
next whole-repo snapshot (qaz_engine, os/, workspace/, art/, game layer), which
will absorb this tree as `vera_bishop/` rather than fork it.
Do not edit the frozen copy; diff against it.

**Verified**

```
python -m unittest discover -s vera_bishop/tests -t .   # 100 tests, OK
python -m unittest discover -s stitchreaperos/tests -t . # 391 tests, OK
printf 'vera tick 3\nvera mood\n' | python -m vera_bishop.leaves.stitchrip --no-banner
```

**Still not done** — stated so it is not mistaken for done: no C++ side of the
bridge (the terminal binding is Python only), no real sensors, no LLM, no APK
rebuild, and the Godot body is still the placeholder rig.

## 5.2.0 — 2026-10-24 · the living tree

One runnable system: root/bark/trunk/branches/limbs/leaves/sandbox, five sense
organs behind one pipeline, Möbius verification, a vendored Codex for memory,
an avatar that moves under Godot, seven checkable laws, and 70 tests. Drive
folders reduced to five lineage buckets; the old 91-folder layout retired.
