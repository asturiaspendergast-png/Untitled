# The eight gap lessons: a plan, not a change

The id map left eight CI-02 topics with no academy counterpart. This note says what
adding them would cost, so the decision can be made before any prose is written.

**Status: proposal.** No lesson was authored, no count changed. The blocker is not
effort — it is that adding lessons moves published numbers.

## The eight, placed

Every programming module currently holds exactly three lessons (31 modules × 3 = 93),
so `-04` and `-05` are free in each. Placement follows the topic, not the vacancy.

| Gap | Proposed id | Module | Runnable example |
|---|---|---|---|
| Numeric precision | `PROG-L1-01-04` | Python: Values and Control | `labs/qaz_ci02_types_lab` (Decimal vs float) |
| Recursion and base cases | `PROG-L1-02-04` | Python: Functions and Data | none |
| Pure and impure functions | `PROG-L1-02-05` | Python: Functions and Data | `labs/qaz_ci02_functions_lab` |
| Test doubles and fixtures | `PROG-L1-04-04` | Testing and Craft | none |
| State machines and transitions | `PROG-L2-02-04` | Object-Oriented Design | `labs/qaz_ci02_state_lab` |
| Fuzzing and randomised inputs | `PROG-L4-02-04` | Security Engineering | none |
| Dependency injection and test seams | `PROG-L4-03-04` | Architecture and APIs | `labs/qaz_ci02_functions_lab` (injected formatter) |
| Coverage and its limits | `PROG-L4-07-04` | Performance, Profiling and Reliability | none |

Four of the eight already have a runnable example in `qaz_academy/labs/`, drawn from
the same pack. That is why they are the cheaper half: the behaviour exists and the
lesson is the missing part.

## The authoring path, verified

1. **`scripts/qaz_programming.py`** — the programming track's `build()` returns the
   modules and lessons. A new lesson is a dict with `id`, `title`, `minutes`, `focus`,
   `task`, `evidence`, `prereqs`, `tags`, `status` and `deep`.
2. **The pack** at the path named in `deep` — `qaz_academy/lessons/programming/<ID>.md`.
   `attach_deep_markdown()` in `scripts/build_qaz_data.py:25` reads that file into
   `deep_markdown`, and reports it as missing rather than shipping a stub.
3. **Rebuild** — `python scripts/build_qaz_data.py`, then `python -m qaz_academy build`
   for the explorer and catalog docs.
4. **Derived data** — `data/syllabus.json` is built by
   `qaz_academy.syllabus.build_syllabus`; `data/lesson_resources.json` is rebuilt by
   `python -m vera_bishop.tools.catalog_map --rebuild`.
5. **Corpus** — `python -m vera_bishop.tools.corpus --rebuild` before the resource map,
   because each new pack has to become a record before it can be cited.
6. **Census** — `make docs`, then `make check`.

## What breaks, by line

The counts are pinned deliberately, which is why this is a decision rather than an
edit. Verified with `rg`, not remembered:

| File | Line | Assertion |
|---|---:|---|
| `qaz_academy/tests/test_syllabus.py` | 36 | `stats["lessons"] == 360` |
| | 37 | `stats["citations"] == 360` |
| | 172 | `"360 lessons"` in CLI output |
| | 184 | syllabus units sum to 360 |
| `qaz_academy/tests/test_model.py` | 30, 31 | `lessons == 360`, `deep_lessons == 360` |
| | 122 | `len(packs) == 360` |
| `qaz_academy/tests/test_retrieval.py` | 51 | `len(lessons) == 360` |
| `qaz_academy/tests/test_lesson_resources.py` | 46 | `coverage["lessons"] == 360` |
| | 81 | `"360 lessons"` in CLI output |
| `qaz_academy/tests/test_site.py` | 72 | `"360"` in the curriculum block |

Prose carries the same numbers: `qaz_academy/README.md` lines 10, 11, 76, 80, 91 and
184; `docs/RELEASE_NOTES_V5_2.md:12-13`; `docs/MIGRATION_V5.md:86-88`.

## The arithmetic

| | Now | After |
|---|---:|---:|
| Programming lessons | 93 | **101** |
| All lessons | 360 | **368** |
| Modules | 120 | 120 |
| Modules holding three lessons | 31 | 24 |
| Learner hours | 357.8 | ≈ 365.8 (8 × the 60-minute average) |

The tidy property that every module holds exactly three lessons is lost: six modules
would hold four and `PROG-L1-02` would hold five. That symmetry is not enforced
anywhere, but it is visible in the catalog, so it is a design choice rather than a
side effect to discover later.

## Recommendation

Do it as one batch of eight, after a yes on the count change — and start with the
three that have labs, because a lesson with a runnable example has an acceptance test
already written.

Two of the eight are arguably overdue rather than optional: a testing track without
**test doubles** and without **coverage limits** is teaching the happy path. The other
six are genuine gaps, not padding.

The alternative is to leave the eight as recorded gaps. That is defensible: the map
already names them, and a gap that is written down is not a gap that was forgotten.
