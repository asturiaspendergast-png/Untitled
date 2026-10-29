# CI-02 salvage: three artefacts, three prices

**Status:** two of three lifted — the labs in `4dd3b65` (`qaz_academy/labs/`), the
crosswalk in [CI02_UNIT_CROSSWALK.md](CI02_UNIT_CROSSWALK.md). The question bank is
still held. The prices below are what those decisions were made against. Context:
[INTAKE_2026-10-29_CI02_TRIAGE.md](INTAKE_2026-10-29_CI02_TRIAGE.md).

The pack is superseded by name and should stay historical. But three of its parts
are additive rather than replacement, and they cost very different amounts.

| Artefact | What it is | Would live in | Schema change | Files touched | Verdict |
|---|---|---|---|---|---|
| 9 labs + lab test | standalone Python scripts with assertions | `qaz_academy/labs/` | **none** | ~11 | **lifted** — commit `4dd3b65` |
| 17-row crosswalk | Units 00–16 → CI-02, with strength and boundary note | `catalog/` | **none** | 2 | **lifted** — [CI02_UNIT_CROSSWALK.md](CI02_UNIT_CROSSWALK.md) |
| 67-item question bank | question, answer, practice, misconception probe | `academy.json` per lesson | **yes** | 8–10 | **hold** — map now exists ([CI02_ID_MAP.md](CI02_ID_MAP.md)); items are still unreviewed |

## The constraint that decides most of it

`academy.json` is **generated**, by `scripts/build_qaz_data.py:126`, with lesson
bodies written by `scripts/write_deep_lessons.py`. Hand-editing it is not a path:
the next build overwrites the change. Anything that reaches the catalog goes
through the generator and its data source, which is why "schema change" is the
expensive column.

The counts are also pinned by tests: `stats["lessons"] == 360` and
`== 360` deep packs (`test_syllabus.py:36`, `test_model.py:30-31,122`,
`test_retrieval.py:51`, `test_lesson_resources.py:46`), and `120 units / 360 lessons`
appears in CLI output assertions. Anything that adds a *lesson* breaks five test
files; anything that adds a *sidecar* breaks none.

## 1. The nine labs — lift, no schema change

Each lab is a small module of pure functions with a docstring naming the skill —
contract decomposition, type parsing, state transitions, function design,
schema/data validation, defensive parsing, unit testing, release-manifest
generation, message passing. `labs/test_ci02_labs.py` loads each by path and
asserts behaviour, including that unsafe paths are refused.

`Module.lab` already exists (`model.py:142`) and is **a prompt string**, not a
script reference: *"Write a ten-step routine for a daily task, then swap two steps
and document the failure."* `model.py:434` requires it non-empty. So the labs do not
need that field — they are learner-run scripts beside the curriculum, not the
module's lab brief.

Concretely:

- `qaz_academy/labs/` with the nine scripts, renamed to the academy's style, or kept
  as `ci02_*` with a README that says where they came from
- `qaz_academy/tests/test_labs.py` — the pack's own assertions, restated in this
  suite so `make test-qaz` covers them
- one `CHANGELOG.md` line, one `README.md` pointer
- zero change to `academy.json`, zero change to counts, zero new dependency:
  `queue`, `threading`, `json` are stdlib

Risk: low. The labs are standalone; the only real decision is naming and whether
they carry the `ci02` provenance prefix. My recommendation is that they do.

## 2. The crosswalk — lift as provenance, not curriculum

17 rows, columns `unit, source_title, candidate_CI02_mapping, category, strength,
boundary_note`, covering Units 00–16. This is a record of where each CI-02 candidate
came from. It is not learner content and does not belong in `academy.json`.

`qaz_academy/data/lesson_resources.json` is the wrong home too: its loader refuses a
map that does not describe the syllabus *exactly* — every lesson once, no strangers
(`lesson_resources.py` docstring). A 17-row unit crosswalk would fail that contract
on the first load.

The cheap, honest home is `catalog/`: copy the CSV beside the record and render the
table in markdown. Two files, no code, no tests. It makes the crosswalk citable from
the triage note and keeps it next to the other intake evidence.

## 3. The question bank — hold, and say why

67 records with `lesson_id`, `question`, `answer`, `practice`,
`misconception_probe`, and `status: draft_item_needs_review`.

Two blockers, both real:

1. **Namespace.** The bank's ids are `CI-02-SC-01-T-01`; the academy's are
   `PROG-L1-01-01`. The pack supplies no map, so one was authored:
   [CI02_ID_MAP.md](CI02_ID_MAP.md) — 32 direct, 27 related, 8 with no counterpart.
   That removes the first blocker but not the second.
2. **Status.** Every item says `draft_item_needs_review` in its own data. The v5
   lessons carry assessment in prose (`task`, `evidence`) that has been through the
   curriculum validator; importing unreviewed items as structured fields would make
   the catalog claim more than the pack does.

If it is lifted later, the shape is: a `checks` field on `Lesson`, populated by
`build_qaz_data.py`, validated in `model.py`, rendered by `sitegen.py`/`docsgen.py`,
with the five count-pinning tests checked for surprise. That is 8–10 files and a
validator rule, which is why it is not in this pass.

## What is not on the table

- **The 67 candidate records** — fewer than v5's 93 lessons and less reviewed; the
  triage already declines them.
- **The explorer HTML** (223 KB) — v5 generates its own site from the catalog; a
  second generator would be a second truth.
- **The nested v2.2 CI-01 Foundations pack** (27 entries) — a prior release travelling
  inside this one, preserved in intake, nothing to lift.

## The decision, stated plainly

Lift the nine labs and the crosswalk; hold the question bank until the id mapping
and the review status are answered. Nothing here changes the ruling that v5
supersedes CI-02 v2.3 — these are additions beside the curriculum, not replacements
inside it.

Each lift is a separate small commit, because each one moves the file census and
therefore the generated volumes.
