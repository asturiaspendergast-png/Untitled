# Where the originals are — Vera core modules 068–109

**Date:** 2026-10-25
**Scope:** module 102 (`core/learning/experience.py`) and the eleven
`core.cognition.*` modules 068–079.
**Question asked:** is 102 truncated, and can it be reassembled in chunks the way
the Notion transfer was? And were 068–079 ever transferred anywhere else?

**Answer in one line:** 102 was never truncated — one stray fence quote made it
look so, and removing it recovers the complete module with its author's
self-test passing 6/6. Modules 068–079 exist nowhere as implementations: the
archives hold 4–46 line placeholders, Notion holds an intent register with empty
page bodies, and GitHub holds no Vera source at all.

---

## 1. Module 102 — the truncation was an artifact

### What the record said

`archive_extract/vera_core_v1/PROVENANCE.json` recorded module 102 as:

```
lines 1098   parses false   truncated true
parse_error "unterminated triple-quoted string literal (detected at line 1097)"
copies_found 10   copies_parsing 0
```

`copies_found: 10` read as ten chances to find a longer paste. It was not.

### What the ten copies actually are

| Copy | Archive |
|---|---|
| `VERA/VP (19).txt` | `VERA.zip`, ×5 snapshots |
| `VERA/New Text Document (10).txt` | `VPmodules.zip`, ×5 snapshots |

Ten hits, **one `sha256`**: `6210be2548d10c34bb8a5c02168d2030bf0a179f88a4da1f0447ffc8e2ed9330`.
Two files, mirrored across `.archive-staging/`, `v0.4.0/` and `v5.2.0/`. There is
no variant with more content, so chunk-stitching had nothing to work with — the
technique that worked for Notion was not available here, not because it was
skipped but because the premise (differing partial copies) was false.

### What the defect is

The 63 occurrences of `"""` in the file are odd in number. The last three lines
are:

```
    print(
        "Vera Bishop Module 102 — "
        "ExperienceBuffer self-test passed."
    )
"""
```

The docstring at line 1 is closed at line 65. SECTION 8 — `if __name__ ==
"__main__":` and the full self-test — is intact and terminates properly. The
final `"""` is the **paste's own closing fence quote**, captured as a line of
code. It opens a string that never closes, which is what `compile()` reports.

Removing exactly that line makes the whole 1,096-line body compile, and the
module's own author-written test then passes:

```
accepted_record_inserted  True
buffer_size               True
target_lookup             True
replay                    True
consolidation             True
round_trip                True                        6/6
```

Nothing was written. One artifact line was removed, and the author's own test is
the evidence that the body is whole.

### How the repair is constrained

`vera_bishop/tools/text_modules.py` gained `repair()`, which strips a trailing
quote only when all three conditions hold:

1. the body does not compile as it stands;
2. its final non-empty line is exactly `"""`;
3. deleting that line makes the body compile.

A module genuinely cut off inside a docstring fails condition 3 and stays
`truncated`. `select()` now also judges candidate copies by what would be
written, so a long repairable copy is not beaten by a short copy that happened to
parse as pasted. `PROVENANCE.json` records `repaired`, keeps the paste digest as
`sha256_recovered` and the written digest as `sha256`, and no longer lists any
module as truncated.

---

## 2. Modules 068–079 — present as files, absent as implementations

All twelve names exist as real `.py` files in `kernel.zip` and in `vera/core/`.
Line counts, measured:

| Module | Path | Lines | What it is |
|---|---|---|---|
| 069 | `core/cognition/attention.py` | **116** | **real** — `AttentionKind`, `AttentionCandidate.score()` weighted 0.20/0.20/0.15/0.25/0.15/0.05 with time decay, `AttentionController.select()` bounded by capacity |
| 070 | `core/cognition/causal.py` | 4 | `CausalModel.relate()` returns `{"strength": 0.0}` |
| 071 | `core/cognition/cellular_memory.py` | 46 | genuine but shallow field stepping |
| 072 | `core/cognition/concepts.py` | 18 | `Concept`, `ConceptNetwork.link()` |
| 073 | `core/cognition/hypotheses.py` | 16 | `Hypothesis`, `HypothesisSet.rank()` |
| 074 | `core/cognition/metacognition.py` | 9 | `MetaCognition.review()` returns a dict |
| 075 | `core/cognition/planning.py` | 11 | `Planner.build()` returns one step |
| 076 | `core/cognition/prediction.py` | 4 | `Predictor.predict()` returns `None, 0.0` |
| 077 | `core/cognition/reasoning.py` | 5 | `Reasoner.infer()` returns `None, 0.0` |
| 078 | `core/cognition/thought_lattice_adapter.py` | 11 | thin delegation to a lattice that does not exist here |
| 079 | `core/cognition/working_memory.py` | 33 | `BoundedWorkingMemory`, wall-clock activation |

Module 099 needs far more than these provide. Its causal checks alone require
seven public types, `relate(cause, effect, strength=, confidence=,
temporal_relation=)`, `observe(..., polarity=, confidence=, source=)`,
`to_dict()`/`from_dict()`, `get()`, `CausalRelationship.observations`, and a
`CausalModel.infer_temporal_relation(a, b, tolerance_seconds=)` classmethod —
against four lines that return a constant.

`attention.py` is the one real implementation. It is **not** inserted into the
quarantine. Seeding one module of eleven would flip one of module 099's seventeen
checks for reasons unrelated to the recovery, and the honest number is worth more
than the green check. It is recorded here as the obvious first candidate when the
cognitive layer is actually assembled.

---

## 3. Notion — an intent register, not an archive

Notion account `notion_unform-nobody` holds a module database
(`72c45c63-1f8e-4ac4-86cc-4ddc97fba042`) with one row per module: `Module`,
`Number`, `Path`, `Source State`, `Status`, `Notes`, `Tests`.

**What it contains**

* Row **070 — `core/cognition/causal.py`**, `Source State: Conversation
  Revision`, `Status: Expanded`, notes: *"Expanded bounded symbolic causal model
  with evidence provenance, competing support/opposition, temporal relations,
  explainability, prediction support, bounded storage, serialization, graph
  facade, and dependency-light self-test."*
* Row **102 — experience buffer**, `Status: Needs Review`, notes: *"Expanded
  conversational module; preserve revision separately from workbook scaffold."*
* Rows for 001–070 and 099–109.

**What it does not contain**

* **No code.** `NOTION_GET_PAGE_MARKDOWN` on row 070 returns `markdown: ""`. The
  register records that a module was written and what it was meant to do; the
  body is empty.
* **No rows for 071–079.** Sorted ascending by `Number`, the register runs 070 →
  099. Modules 071–079 were never registered, so they cannot be sitting in
  Notion unread.

So the Notion transfer was not "less complete than we thought" for these modules
— it was complete as a *register*, and the register never held the 071–079
implementations. What 070's note does give is the **specification** for the
missing causal module, which is the useful input for authoring it fresh.

---

## 4. GitHub — eight repositories, no Vera source

Account `asturiaspendergast-png` (Thomas), 6 public + 2 private.

| Repository | Visibility | Size | Contents |
|---|---|---|---|
| `Untitled` | private | 31 MB | mirror of this workspace: `.qaz_import`, `catalog`, `qaz_academy`, `scripts`, `v0.4.0`, `v5.2.0`, `vera_bishop` |
| `TEST1` | private | 15 MB | push-reachability test; `v0.4.0`, `v5.2.0` |
| `StitchReaperOS` | public | **0** | empty |
| `Vera-Bishop` | public | **0** | empty (marked as a template) |
| `triton` | public fork | 804 MB | OpenAI Triton — MIT |
| `konsole` | public fork | 218 MB | KDE terminal — NOASSERTION |
| `terminator` | public fork | 37 MB | GNOME Terminator — GPL-2.0 |
| `mempalace` | public fork | 28 MB | memory system — MIT |

`Untitled` and `TEST1` carry the same archives already analysed locally, so they
add no new module sources. `Vera-Bishop` and `StitchReaperOS` — the two
repositories named for the project — are empty.

**The four forks are reference material and stay that way.** They are other
people's work under their own licences: MIT, GPL-2.0 and NOASSERTION. Nothing
from them is vendored, copied, adapted or imported anywhere in this repository,
and no test depends on them being present. Where their ideas are useful —
Terminator's multi-pane model, MemPalace's memory organisation, Triton's
kernel-compilation approach — the implementation here is written independently
and in this project's own terms. Reading for understanding is not a licence to
reuse; the licence on each repository governs any actual reuse, and none has been
taken.

---

## 5. What this changes, and what it does not

**Changed**

* All eleven recovered modules now import; module 103 runs.
* The coordinator → experience → consolidation path executes real behaviour
  deterministically: 0.04 applied weight, `exp-00000001` at weighted priority
  0.5, `QUALIFIED` at score 0.6 with reason `REPLAY_SUPPORTED`.
* Module 102 and 103 self-tests pass 6/6 and 8/8.
* `PROVENANCE.json` lists no truncated module.

**Not changed**

* Module 099 remains **17 total, 0 passed, 17 failed**. Every failure is the
  absence of the eleven cognitive modules.
* Module 100 remains `not_ready`, with `module_imports: fail` and
  `integration_tests: fail`.
* Nothing under `archive_extract/` is imported by `vera_bishop`.
* No stub, placeholder or invented implementation was added to any gap.

**The remaining work, named**

`core.cognition.causal` is the gate. It is the only module whose full contract is
written down (module 099's checks plus Notion row 070's note), and five of module
099's seventeen checks depend on it alone. The right way to build it is as an
original implementation against that contract — not by filling in the four-line
placeholder, and not by copying a causal-inference library. Modules 069, 071–079
have no written contract beyond their names, so they should not be authored until
099's expectations for them are established the same way.
