# QAZ Academy — version record

## 5.4.6 — 2026-10-30 · proportional reasoning closes with percent change

`MATH-L1-01-03` (Percent Change) now has an authored pack and a delivery script. The pack
explains why the original amount is the base, works an increase, a decrease, two successive
changes that do not cancel, and a reverse change, and defines percent change, base amount,
percent increase, percent decrease and growth factor.

- `data/teaching/MATH-L1-01-03.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check that recovers a `$60` original price from `$75` after a
  25% increase.
- The proportional reasoning module now has all three lessons authored; the persona integration
  test walks six real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.5 — 2026-10-30 · proportions are taught as scaling

`MATH-L1-01-02` (Proportions and Scaling) now has an authored pack and a delivery script. The
pack explains why every quantity must be multiplied by the same factor, why adding the same
amount breaks the relationship, and why cross-multiplication is a check rather than a separate
method. It works an algebraic proportion, a recipe scaled from 12 to 30 muffins, and a map
scale, and it defines proportion, scaling factor, equivalent ratios, cross-multiplication and
scale drawing.

- `data/teaching/MATH-L1-01-02.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check scaling a recipe to `7.5` cups.
- The persona integration test now walks five real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.4 — 2026-10-30 · proportional reasoning begins with ratios and unit rates

`MATH-L1-01-01` (Ratios and Unit Rates) is the first authored lesson of the proportional
reasoning module. The pack explains why ratio order matters, why totals cannot rank unlike
offers, and why a unit rate can. It works a ratio simplification, a price-per-kilogram
comparison where the larger bag wins despite costing more, and a speed-and-distance problem,
and it defines ratio, rate, unit rate, unit price and simplest form.

- `data/teaching/MATH-L1-01-01.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check that computes both unit prices and selects the cheaper
  bag at `$2.50/kg`.
- The persona integration test now walks four real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.3 — 2026-10-30 · the number module closes with decimals and percents

`MATH-L0-04-03` (Decimals and Percents) now has an authored pack and a third delivery script.
The pack explains the three notations for one value, why % means /100, and why converting moves
the point two places. It works a fraction-to-percent conversion, a small percent that becomes
0.006, and an ordering that would fail if the written numbers were compared directly, and it
defines decimal, percent, place value, terminating decimal and repeating decimal.

- `data/teaching/MATH-L0-04-03.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check converting `7/8` to `87.5%`.
- The fractions-and-decimals module now has all three lessons authored and deliverable.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.2 — 2026-10-30 · unlike denominators are taught, not asserted

`MATH-L0-04-02` (Add and Subtract Fractions) now carries an authored pack and a second
delivery script. The pack explains why 2/3 + 1/4 is not 3/7, works through an addition, a
mixed-number sum and a subtraction that crosses zero, and defines common denominator, least
common denominator, least common multiple, mixed number and simplest form.

- `data/teaching/MATH-L0-04-02.json` — opening question, two worked examples, three practice
  items with hints, and a mastery check accepting `19/15` or `1 4/15`.
- The persona test suite now walks every real script in this checkout through
  `TeachingSession` to completion, using each item's own accepted answers.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.1 — 2026-10-30 · the first lesson is taught, not templated

`MATH-L0-04-01` (Equivalent Fractions) is no longer a generic 13-part pack. It now carries
a written rationale, three checked worked examples, a general cross-multiplication test and
five defined terms, and it ships with the first structured teaching script:

- `data/teaching/MATH-L0-04-01.json` — opening question, two worked examples, three practice
  items with hints, and one mastery check that accepts any listed equivalent fraction.
- `tests/test_teaching_scripts.py` — every script must name a real catalog lesson, match its
  title and pack citation, and carry answers and hints; an orphaned script fails the suite.
- The delivery engine is `qaz_persona.teaching` 0.3.0 in `split_repos/qaz-persona`. It reads
  the script by path and never imports or merges this repository; the academy never imports it.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.0 — 2026-10-30 · the eight CI-02 gap lessons are taught

The id map left eight CI-02 topics with no academy counterpart. All eight now have a
lesson and a full 13-part pack:

| Lesson | Title | Module |
|---|---|---|
| `PROG-L1-01-04` | Numeric Precision | Python: Values and Control |
| `PROG-L1-02-04` | Recursion and Base Cases | Python: Functions and Data |
| `PROG-L1-02-05` | Pure and Impure Functions | Python: Functions and Data |
| `PROG-L1-04-04` | Test Doubles and Fixtures | Testing and Craft |
| `PROG-L2-02-04` | State Machines and Transitions | Object-Oriented Design |
| `PROG-L4-02-04` | Fuzzing and Randomised Inputs | Security Engineering |
| `PROG-L4-03-04` | Dependency Injection and Test Seams | Architecture and APIs |
| `PROG-L4-07-04` | Coverage and Its Limits | Performance, Profiling and Reliability |

Programming goes from 93 to **101** lessons and the catalog from 360 to **368**; hours
from 357.8 to **365.8**. Modules stay at 120, so six modules now hold four lessons and
`PROG-L1-02` holds five. The tidy promise that every module holds exactly three is
gone deliberately, not by accident.

Each lesson carries authored `why`, `example` and terminology fields, so its pack is
specific rather than generated filler; the 31 hand-authored flagship packs are
untouched. The CI-02 map closes with it: **67 of 67** topics now map, 40 `direct` and
27 `related`, none `none`, onto **47** of the 101 programming lessons. The draft bank
follows the map, so all 67 items now name a lesson while staying
`draft_item_needs_review`.

Derived data rebuilt: `syllabus.json` (120 units, 368 lessons), `labs` untouched,
`lesson_resources.json` at **368/368** — 67 section-level, 301 family-level, 0 unmapped
— and the Codex corpus at 1006 records. Fourteen count assertions across six test
files moved with the catalog, and `catalog/CI02_GAP_LESSONS.md` records the change
instead of proposing it.

## 5.3.2 — 2026-10-29 · the CI-02 question bank, carried as drafts

67 items from the superseded v2.3 pack now live in `data/ci02_bank.json`, each
attached to an academy lesson through the authored map in
`catalog/CI02_ID_MAP.csv` — 59 mapped, 8 with no counterpart. `bank.py` loads them
and **refuses any status other than `draft_item_needs_review`**, so the file cannot
be read as reviewed material and a future review has to change the data, not the
code.

Sidecar only: `academy.json` is untouched, the 360 lessons and 120 modules are
unchanged, and nothing in the bank is reachable from the catalog's own lesson walks.

## 5.3.1 — 2026-10-29 · the nine CI-02 labs, carried over

The v2.3 CI-02 pack is superseded as curriculum and is not imported: its 67
records, question bank and explorer stay in intake. Its nine labs are a different
case — standalone stdlib scripts with assertions, and the catalog had no `labs/` at
all. They now sit in `qaz_academy/labs/`, **byte-identical to the archive**, with
`PROVENANCE.json` pinning each digest and `tests/test_labs.py` running the pack's
own assertions under `make test-qaz`.

No catalog change: `academy.json` is generated, the 360 lessons and 120 modules are
untouched, and `Module.lab` stays the prompt string it already was. The pack's gap
register still lists 12 review gates, so the labs carry the pack's status —
candidate, not reviewed teaching material.

## 5.3.0 — 2026-10-28 · the syllabus is data, and every citation resolves

The catalog already said what is taught and in what order. It did not say, for
any one of the 360 lessons, what the learner should be able to do afterwards,
which part of this package the lesson exercises, or which stored record the
lesson cites. That layer now exists as `data/syllabus.json`, generated from the
catalog by `qaz_academy.syllabus.build_syllabus` and validated on load.

```
$ python -m qaz_academy syllabus
QAZ Academy syllabus 5.2.0
4 tracks · 120 units · 360 lessons · 357.8 learner hours
10 package surfaces · 360 distinct citations
```

Each of the 120 units carries its module's big idea and outcomes, the package
surfaces its lessons use — all importable from this package: `Academy`,
`Academy.search`, `Academy.prerequisites`, `Academy.module_for`,
`load_catalog`, `retrieval.search`, `Retriever`, `sitegen.build`,
`docsgen.build_docs`, `cli.main` — and a catalog citation. Each of the 360
lessons carries its objective (the catalog's own `focus`), one of those package
targets, and `file:qaz_academy/lessons/<track>/<id>.md`: the exact string the
Codex stores as a record source, so a citation resolves by source lookup rather
than by convention.

Validation refuses a syllabus that drops a lesson, names an undeclared package,
points a citation anywhere else, or puts a prerequisite after the lesson that
needs it. Sixteen tests in `tests/test_syllabus.py` cover the counts, referential
integrity, ordering, the negative cases, and the CLI.

The ingested corpus was rebuilt for this release: **400 files → 455 records, 0
failed** (`academy.json` in 29 parts). `python -m vera_bishop.tools.qaz_probe
--home /tmp/qaz_codex_full` exits 0 and its new syllabus check shows the first
lesson resolving to a stored record:

```
-- qaz syllabus --
units 120, lessons 360, first lesson LANG-L0-01-01
  citation file:qaz_academy/lessons/languages/LANG-L0-01-01.md
  resolves to a stored record: True
```

Not claimed: this release adds no new lesson text, and the package targets are
this package's own surfaces. `math_engine` is JavaScript and the persona is a
separate repository, so neither is named as importable here.

## 5.2.0 — 2026-10-25

The v5 catalog: 4 tracks, 120 modules, 360 lessons, 47 sources, the offline
explorer, the retrieval layer and the mathematics bridge notes.
