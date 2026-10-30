# The eight gap lessons: authored and closed

**Status: closed, 2026-10-30.** The id map left eight CI-02 topics with no academy
counterpart. All eight now have a lesson, a full 13-part pack, and a `direct` row in
[`CI02_ID_MAP.csv`](CI02_ID_MAP.csv) that names the lesson instead of an empty cell.

## The eight, placed

| Gap | Lesson | Module | Minutes | Runnable example |
|---|---|---|---:|---|
| Numeric precision | `PROG-L1-01-04` | Python: Values and Control | 60 | `labs/qaz_ci02_types_lab` (Decimal vs float) |
| Recursion and base cases | `PROG-L1-02-04` | Python: Functions and Data | 60 | none |
| Pure and impure functions | `PROG-L1-02-05` | Python: Functions and Data | 60 | `labs/qaz_ci02_functions_lab` |
| Test doubles and fixtures | `PROG-L1-04-04` | Testing and Craft | 60 | none |
| State machines and transitions | `PROG-L2-02-04` | Object-Oriented Design | 60 | `labs/qaz_ci02_state_lab` |
| Fuzzing and randomised inputs | `PROG-L4-02-04` | Security Engineering | 60 | none |
| Dependency injection and test seams | `PROG-L4-03-04` | Architecture and APIs | 60 | `labs/qaz_ci02_functions_lab` (injected formatter) |
| Coverage and its limits | `PROG-L4-07-04` | Performance, Profiling and Reliability | 60 | none |

Placement follows the topic, not the vacancy: `-04` and `-05` were free because every
programming module held exactly three lessons.

## How they were authored

Each lesson is a dict in `scripts/qaz_programming.py` with authored `focus`, `task`,
`evidence`, `why`, `example`, `terms`, `minutes` and `tags`. That is the route v5.2
used for its 45 new lessons: `qaz_packgen.ensure_packs` renders the 13-part pack from
those fields, so the prose is specific to the lesson rather than generic filler, and
the 31 hand-authored flagship packs are untouched.

No lesson needed a schema change. `build_qaz_data.py` attaches the generated pack,
`qaz_academy.syllabus.build_syllabus` derives the unit and citation rows, and
`catalog_map` re-derives the lesson-to-record map. All three are generated, so none
was hand-edited.

## What changed, by the numbers

| | Before | After |
|---|---:|---:|
| Programming lessons | 93 | **101** |
| All lessons | 360 | **368** |
| Modules | 120 | 120 |
| Modules holding three lessons | 31 | 24 |
| Full QAZ-standard packs | 360 | **368** (31 hand-authored, 337 generated) |
| Learner hours | 357.8 | **365.8** |
| CI-02 topics mapped | 59 of 67 | **67 of 67** |
| CI-02 `direct` / `related` / `none` | 32 / 27 / 8 | **40 / 27 / 0** |
| Programming lessons touched by the pack | 39 | **47** |
| Lesson resources mapped | 360/360 | **368/368** (67 section, 301 family) |

The tidy property that every module holds exactly three lessons is lost: six modules
now hold four and `PROG-L1-02` holds five. Nothing enforces that symmetry, but it is
visible in the catalog, so it is recorded here rather than discovered later.

## The counts that were pinned

Fourteen assertions across six test files moved with the catalog, because the numbers
are pinned deliberately:

| File | Assertions |
|---|---|
| `qaz_academy/tests/test_model.py` | track totals (programming 31/101), `lessons == 368`, `deep_lessons == 368`, `len(packs) == 368` |
| `qaz_academy/tests/test_syllabus.py` | `lessons == 368`, `citations == 368`, `"368 lessons"` in CLI output, units sum to 368 |
| `qaz_academy/tests/test_lesson_resources.py` | `coverage["lessons"] == 368`, `"368 lessons"` twice |
| `qaz_academy/tests/test_retrieval.py` | `len(lessons) == 368` |
| `qaz_academy/tests/test_site.py` | `"368"` in the curriculum block |
| `qaz_academy/tests/test_cli.py` | `"368 lessons"` in CLI output |

The bank's own guard moved too: all 67 items now map, so `test_bank.py` expects
67 mapped, 0 unmapped, 47 distinct lessons.

## Rebuild and verify

```bash
python scripts/build_qaz_data.py                      # academy.json + generated packs
python -m qaz_academy build                           # site and catalog docs
python -c "from qaz_academy import build_syllabus, load_catalog, write_syllabus; \
write_syllabus(build_syllabus(load_catalog()))"       # syllabus.json
python -m vera_bishop.tools.corpus --rebuild          # new packs become records
python -m vera_bishop.tools.catalog_map --rebuild     # lesson -> record map
make check                                            # suites, probes, docs-check
```

At the close of this change the map printed:

```
coverage 368/368 lessons · 67 section-level · 301 family-level · 0 unmapped
state   ok: every lesson resolves to the same recovered record
```

## What is still not claimed

The eight lessons are `authored`, not `reviewed`. No subject specialist has run their
examples in a delivered runtime or piloted their assessments, and the 67 bank items
remain `draft_item_needs_review`. The gap was a curriculum hole, not a review gate;
closing it does not close the review.
