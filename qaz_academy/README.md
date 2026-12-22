# QAZ Academy v5.2

**One academy. Four tracks. One prerequisite graph. A paper trail for every claim.**

QAZ Academy is the education arm of the QAZ system: a curriculum that treats knowledge as
something a learner must reconstruct, practise, verify and archive — not a list of videos to
finish. v5 turns the scattered QAZ records into a single, testable catalog.

**Project detail.** Work is sequenced from
[documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md); the academy volume is
[V04](../documentation/volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md). Authored is not
specialist-reviewed.

```text
4 tracks      121 modules      374 lessons      373.2 learner hours
374 full QAZ-standard lesson packs
47 source records
36 editable language-art cards
0 external web dependencies in the explorer
```

The catalog is **authored**, not yet subject-specialist **reviewed**. Every lesson is a
review candidate until a specialist checks the claims, runs the examples in the declared
runtime and pilots the assessment. The distinction is deliberate and is enforced in the
status vocabulary.

## Quick start

```bash
# totals and per-track counts
python -m qaz_academy stats

# validate IDs, levels, prerequisites, cycles, source IDs and lesson fields
python -m qaz_academy validate

# derive the four catalogs and verify their typed edges
python -m qaz_academy catalogs

# find a lesson
python -m qaz_academy search "counterclaim"
python -m qaz_academy search "quantum" --track science --level L5

# inspect one lesson and its prerequisite closure
python -m qaz_academy show MATH-L4-01-03
python -m qaz_academy show MATH-L4-01-03 --full

# regenerate the offline explorer and catalog docs
python -m qaz_academy build

# export the whole academy
python -m qaz_academy export qaz_academy_export.json

# QAZ 4.0 knowledge architecture (ten catalogs, D00-D15 view, XC links, C0-C5 ledger)
python -m qaz_academy knowledge --check
python -m qaz_academy knowledge --domains

# 26-unit operator curriculum (Units 00-02 full 13-part; 03-25 scaffolds)
python -m qaz_academy operator --check
python -m qaz_academy operator --unit QAZ-U00 --full

# evidence-backed learning resume from recorded learner state
python -m qaz_academy resume learner-state.json --format markdown
```

Open [`site/index.html`](site/index.html) directly in a browser. It is a single file: curriculum,
search, progress, full lesson packs, sources, provenance and the language-art studio all work
offline. Progress and art cards live in `localStorage`; the studio exports them as JSON.

## Labs

Nine runnable labs live in [`labs/`](labs/), carried over from the CI-02 v2.3 pack
byte for byte ([`labs/PROVENANCE.json`](labs/PROVENANCE.json)). They are standalone
stdlib scripts with a `__main__` demo, and their assertions run in the normal suite.

```bash
python -m qaz_academy.labs.qaz_ci02_state_lab   # run one
python -m unittest qaz_academy.tests.test_labs  # or: make test-qaz
```

## Question bank

67 assessment candidates from the same superseded pack, carried as drafts in
[`data/ci02_bank.json`](data/ci02_bank.json) and attached to lessons by
[`catalog/CI02_ID_MAP.csv`](../catalog/CI02_ID_MAP.csv): all 67 map to a lesson, and the
eight topics that had no counterpart were authored as lessons on 2026-10-30. The loader refuses any item that does not say `draft_item_needs_review`,
so nothing here reads as reviewed material.

```bash
python -c "from qaz_academy.bank import load_bank; print(load_bank().summary())"
```

## Syllabus

The syllabus is the teaching layer over the catalog: `data/syllabus.json` gives
every one of the 374 lessons an objective, a package surface it exercises, and a
citation of the lesson pack.

```bash
python -m qaz_academy syllabus            # 4 tracks, 121 units, 374 lessons
python -m qaz_academy syllabus --unit PROG-L0-01
python -m qaz_academy syllabus --json     # the whole thing, as data
```

It is generated from the catalog, never hand-edited, and validated on load: a
lesson missing from it, a package that no longer imports, a citation that does
not point at a real pack, or a prerequisite placed after its dependent lesson is
refused by `tests/test_syllabus.py` and by the loader. The pack citation is
`file:qaz_academy/lessons/<track>/<id>.md` — the same string the Codex stores as
a record source, so it resolves by lookup. What a lesson *emits* is the recovered
record that holds its subject: `data/lesson_resources.json` maps all 374 lessons
into the ingested `qaz-academy` corpus (73 by section heading, 301 by the corpus's
own subject domain, 0 unmapped, 16 documents). `python -m qaz_academy syllabus
--unit PROG-L0-01` prints the recovered record on the `citation` line and the pack
on the `pack` line; a lesson without a map row keeps its pack citation. Regenerate
and verify it with `python -m vera_bishop.tools.catalog_map --rebuild` and
`--check`.

## Four catalogs

`python -m qaz_academy catalogs` derives four ID-joined collections from the canonical catalog:
knowledge statements, skill capabilities, module methods and track roadmaps. It emits 374
knowledge nodes, 374 skill nodes, 121 methods and 4 roadmaps, joined by 1,118 typed edges.

`requires` edges come from lesson prerequisites; `applies` edges join each skill to its
knowledge statement and each method to its module's skills. `recommends` is a reserved type
for explicit soft links, and no such links are invented here. `academy.json` remains the
single source of truth; the projection is derived, not a second curriculum. The integrity
gate rejects duplicate IDs, unresolved references, missing coverage, self-edges and
prerequisite cycles. Use `--json` when another tool needs the whole projection.

## Operator curriculum, knowledge architecture and resume

Three additions dated 2026-12-22 extend the academy without rewriting the
5.2.0 catalog or its counts:

- **Operator curriculum** — [`operator/`](operator/) holds QAZ-U00 to QAZ-U25.
  Units 00–02 are full 13-part packs; Units 03–25 are scaffolds with scope,
  topics, prerequisite edges and safety boundaries. See
  [`docs/OPERATOR_CURRICULUM.md`](docs/OPERATOR_CURRICULUM.md).
- **Knowledge architecture** — `python -m qaz_academy knowledge` projects the
  ten named catalogs, the D00–D15 view over all 224 live subtopics, typed
  relationships, XC-01–XC-12 links, legacy pilot IDs and a C0–C5 capability
  ledger at honest C0. See
  [`docs/KNOWLEDGE_ARCHITECTURE_ADOPTION.md`](docs/KNOWLEDGE_ARCHITECTURE_ADOPTION.md).
- **Learning resume** — `python -m qaz_academy resume` exports Markdown or JSON
  from recorded completion and mastery state. It refuses mastery without a
  product, verification test, defence and advance decision. See
  [`docs/RESUME_EXPORT.md`](docs/RESUME_EXPORT.md).

All three remain authored and unreviewed. A validator pass is not a specialist
review, and none of these commands awards mastery.

## Assessment, method and domain records

Two design stores sit beside the catalog. `data/assessments.json` holds eight assessment
designs; two are mapped to current lessons and none is a learner result. `data/methods.json`
holds eight Notion-sourced method records with per-record provenance, a claim, evidence and
a review stage; one is mapped to a current lesson and seven stay explicitly unmapped.

The 21-domain / 224-subtopic charter inventory is in `data/domains.json`. A second
focus-based coverage pass reviewed all 224 subtopics and links 121 to 374 lessons: 22
full and 99 partial. The other 103 remain explicit gaps because no current lesson was
found to teach them; Release A authored six of the first gaps in `SCI-L4-06`, and the
remaining build order is in
[the domain gap backlog](docs/DOMAIN_GAP_BACKLOG.md). The cross-lesson
application is recorded in [the Release A pilot record](docs/RELEASE_A_PILOT.md):
`MATH-L2-02-03` uses a local mastery scale and `SCI-L4-04-03` runs an exit ticket.

```bash
python -m qaz_academy assessments --check
python -m qaz_academy methods --check
python -m qaz_academy domains --check
```

## Tracks

| Track | Levels | What it covers |
|---|---|---|
| **Languages** | L0–L5 | Language arts, spelling and morphology, composition, poetry, drama/media literacy, literature, world languages, linguistics, translation and computational language |
| **Programming** | L0–L5 | Computational thinking, Python, software engineering, C/memory, Linux, Git, concurrency, networks, security, cryptography, reverse engineering, Windows/Android/kernel, architecture, cloud, performance/reliability, embedded/safety-critical systems, algorithms, compilers, distributed systems, AI, forensics and game/simulation systems |
| **Mathematics** | L0–L5 | Place value through algebra, geometry, trigonometry, calculus, linear algebra, probability/statistics, differential equations, discrete proof, numerical optimisation, real/complex analysis, abstract algebra, number theory, topology, mathematical logic, computability and stochastic processes |
| **Science** | L0–L5 | Observation, measurement and reproducibility, physics, chemistry, biology and Earth/space at every level, through quantum mechanics, quantum field theory, the Standard Model, general relativity, condensed matter, quantum technology, astrophysics, multi-messenger astronomy, statistical physics and complexity |

Languages and Programming are deliberately **separate**. The Notion CI-03 pack mixed natural
language learning with language-runtime labels; v5 resolves that ambiguity instead of copying it.
Natural-language lessons use `LANG-*`; programming lessons use `PROG-*`.

## The QAZ standard

The 13-part lesson standard is preserved from the QAZ 3.0 charter:

1. Identity and prerequisite check
2. What the learner will be able to do
3. Why the capability matters
4. How the system works
5. Worked example
6. Terminology and reference sheet
7. Guided laboratory
8. Assignment
9. Acceptance test
10. Troubleshooting
11. Mentor log
12. Bibliography
13. Archive and next dependency

Every lesson in the catalog has a **specification**: focus, task, evidence, duration and
prerequisites. Every lesson also carries a **full pack** with all 13 sections. Thirty-one packs
are hand-authored `write_deep_lessons.py` flagships, six are Release A packs authored
directly, and the rest are generated from the lesson specification, module laboratory,
assessment and source registry, then marked as authored candidates rather than
specialist-reviewed prose. v5.2 adds authored `why`, `example` and terminology fields for
the 45 new lessons so their generated packs are specific rather than generic.

## Mastery, not completion

The catalog uses the Notion/QAZ mastery scale **M0 Exposure → M11 Innovation**. A checked box
is not mastery. A mastery claim needs a product, a verification test and a short defence. See
[`docs/ASSESSMENT_AND_MASTERY.md`](docs/ASSESSMENT_AND_MASTERY.md).

## Language-art policy

The language-art cards are **editable learner blocks**. No image generation is required. The
frame is a blank grid; the learner draws, annotates or replaces it, then saves the card. Bilingual
forms are source-checked candidates, not native-speaker verification. Audio is deliberately out
of scope for v5 and is the last layer to add.

## Mathematics engine

The existing `math_engine/` workbook generator and placement test are not replaced. v5:

- maps all 87 mathematics lessons to at least one placement skill or workbook subject in
  [`math_engine/src/qaz_math_bridge.json`](../math_engine/src/qaz_math_bridge.json);
- adds a comprehensive reference expansion to [`math_engine/src/reference.md`](../math_engine/src/reference.md);
- adds a v3 workbook generator with 33 subjects and 218 templates, covering place value,
  fractions, percentages, algebra, geometry, trigonometry, calculus, integrals, probability,
  statistics, linear algebra, discrete mathematics, number theory, analysis, complex numbers,
  differential equations, numerical methods, optimisation, proof and mathematical logic;
- publishes a machine-readable [`workbook_catalog.json`](../math_engine/src/workbook_catalog.json)
  and two audit harnesses (`audit_v3.js`, `audit_v3_semantics.js`) that regenerate and check
  every template;
- keeps the original generator intact so existing worksheets still run.

## Sources and provenance

The catalog was reconciled against these records, whose locators are preserved in
[`docs/catalog/SOURCES.md`](docs/catalog/SOURCES.md):

- Google Drive `QAZ`, `QAZ Academy`, `03_MATHEMATICS_ENGINE`, `04_LANGUAGES`, `05_PROGRAMMING`
- `QAZ_3.0_MASTER_PLAN.md` and `QAZ_3.0_MASTER_ROADMAP.md`
- Notion `Bishop: Project QAZ`, CI-02 v2.3, the CI-02 v2.4 review and CI-03 v2.4
- the local visual-dictionary pilot and mathematics engine

Drive and Notion are **source records**, not publishing targets. v5 does not overwrite them.
See [`docs/MIGRATION_V5.md`](docs/MIGRATION_V5.md) for the full mapping.

## Repository layout

```text
qaz_academy/
├── data/academy.json          # the catalog (generated, tracked, validated)
├── lessons/                   # 374 full QAZ-standard packs (31 flagships + 6 Release A)
├── docs/                      # charter, assessment, governance, migration, catalog
├── site/index.html            # offline explorer and language-art studio
├── model.py                   # dataclasses and validator
├── catalog.py                 # loader and search
├── retrieval.py               # passage retrieval over lesson bodies, with citations
├── sitegen.py                 # self-contained HTML generator
├── docsgen.py                 # catalog Markdown generator
└── tests/                     # integrity, CLI, site and math-bridge tests
```

## Rebuilding the catalog

The authored content lives in `scripts/`:

```bash
python scripts/write_deep_lessons.py   # regenerate the 31 write_deep_lessons flagships
python scripts/build_qaz_data.py       # generate the remaining packs, academy.json + math bridge
python -m qaz_academy build            # regenerate site and catalog docs
python -m unittest discover -s qaz_academy/tests -t .
```

`data/academy.json` is tracked so the site and tests do not depend on the build scripts at runtime.
The build is deterministic apart from the release date and the generated site timestamp-free output.

## Finding the passage that answers a question

`qaz_academy.model.search` searches lesson *metadata*. `qaz_academy.retrieval` searches the
lesson **bodies**, one H2 section at a time, and returns a citation for every hit:

```bash
python scripts/qaz_retrieval.py "how do I add fractions with different denominators" --top 3
python scripts/qaz_retrieval.py "off by one" --track programming --json
python scripts/qaz_retrieval_eval.py --diagnostics   # measured recall, dev/test split
```

Citations look like `qaz_academy/lessons/mathematics/MATH-L0-04-02.md#L22-L29` and the tests
assert that the cited lines contain exactly the passage returned, so a citation cannot drift
from its text.

Measured on the 30-question gold set (`tests/data/qaz_retrieval_gold.json`): the right lesson
comes first for **88 %** of directly-worded questions and **46 %** of paraphrased ones. That
gap is vocabulary, not ranking — the packs say *regrouping* where a learner says *borrowing*.
No score threshold is used to abstain, because the hit and miss score ranges overlap; that
measurement and the reasoning are in
[`../catalog/BLOB_INDEX_PLAN.md`](../catalog/BLOB_INDEX_PLAN.md), Phase 3.

## Reading this corpus from Vera

The text tree can be ingested into Vera's codex, in its own scope, so a question
can retrieve the charter, a lesson pack or an assessment rule without leaving
the local machine:

```bash
python -m vera_bishop.tools.ingest qaz_academy --scope qaz-academy
```

Measured on this checkout: 397 files, 10,132,172 bytes, 57 parts, 452 records,
0 failures, then 397 files and 57 parts unchanged on a second run. The two
generated files over the 256 KB per-file cap are now read with
`--chunk-over-cap`: `data/academy.json` in 29 parts and `site/index.html` in 28,
with exact character offsets and a parent hash. The default `vera-bishop` scope
cannot see `qaz-academy` records. This is memory, not a persona: QAZ's voice and
permissions live in `split_repos/qaz-persona`; the owner chose tutor plus the
ROE-first lab on 2026-10-27, and that repo now holds P01/P03/P06 plus the P04
scope contract and P02 session core.

## What is not claimed

- No claim of proven learning gains; this is curriculum architecture and authored content.
- No claim that every scientific or mathematical statement is current frontier consensus.
- No native-speaker verification of bilingual forms.
- No audio, no generated images and no external tracking.
- No replacement of the original QAZ Drive or Notion records.

The next real gate is review: subject specialists, learner pilots, runtime execution and rubric
calibration. The catalog is built to make that review possible without rewriting it.
