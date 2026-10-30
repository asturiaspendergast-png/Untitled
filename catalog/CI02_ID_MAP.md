# The CI-02 → academy id map

**67 rows, authored.** Each of the v2.3 pack's topic records gets a target lesson in
this academy, or an explicit `none`. This is the mapping the question bank was
blocked on: without it, 67 items keyed `CI-02-SC-01-T-01` have nowhere to land in a
catalog keyed `PROG-L1-01-01`.

The file is [`CI02_ID_MAP.csv`](CI02_ID_MAP.csv): `ci02_id, ci02_title,
ci02_subcategory, academy_lesson_id, basis, note`.

| Basis | Rows | Meaning |
|---|---:|---|
| `direct` | **40** | The academy lesson teaches this topic as its subject |
| `related` | **27** | Adjacent teaching; the topic is partly covered or covered under another name |
| `none` | **0** | No topic is left without a lesson; the last eight closed on 2026-10-30 |

All 67 topics map onto **47 of the 101** programming lessons. Fifty-four lessons are
untouched by this pack, and no topic is without a home.

## Why this is authored rather than computed

A similarity pass over titles was run first, and it is in the record as a negative
result: 3 of 67 topics cleared 0.75, and the matches at 0.5–0.74 were frequently
nonsense —

```
Recursion and base cases        -> Exceptions and Causes        (0.67)
Deadlocks                       -> Modules and Imports          (0.43)
Deterministic concurrency tests -> Semantic HTML and CSS        (0.38)
```

twelve topics tied with their own runner-up. Title similarity is not meaning, and a
bank mapped that way would attach error questions to import lessons. Every row here
was decided by reading the topic and the candidate lesson; the `note` column says why.

## What it is not

- **Not an equivalence claim.** `related` means adjacent, not the same thing.
- **Not coverage.** A `direct` row does not say the academy teaches it well, only that
  a lesson exists with that subject.
- **Not a dependency graph.** It attaches items to lessons; it says nothing about order.

## The eight gaps, closed

These were the pack's topics the academy had no lesson for — a curriculum gap list
rather than a mapping failure. All eight were authored on 2026-10-30:

| Topic | Lesson | Note |
|---|---|---|
| Numeric precision | `PROG-L1-01-04` | `qaz_ci02_types_lab` remains the runnable example |
| State machines | `PROG-L2-02-04` | `qaz_ci02_state_lab` remains the runnable example |
| Recursion and base cases | `PROG-L1-02-04` | authored with a call-trace and a no-base-case failure |
| Pure vs impure functions | `PROG-L1-02-05` | the labs' own functions are the example |
| Dependency injection concepts | `PROG-L4-03-04` | authored with a composition root and a stub |
| Test doubles and fixtures | `PROG-L1-04-04` | authored with stub, spy and fixture |
| Fuzzing concepts | `PROG-L4-02-04` | authored with a seeded harness |
| Coverage limitations | `PROG-L4-07-04` | authored with a mutation counterexample |

Four of the eight already had a runnable lab in `qaz_academy/labs/`, so the behaviour
existed and only the lesson was missing. What authoring all eight changed — placements,
counts and the assertions that had pinned 360 — is recorded in
[CI02_GAP_LESSONS.md](CI02_GAP_LESSONS.md).

## What it unblocks, and what it does not

It unblocked the **shape** of the bank lift: `checks` on `Lesson`, populated through
`build_qaz_data.py`, validated in `model.py`, rendered by the site and docs generators.
The lift itself was not taken; the bank is a sidecar and every item is still a draft.

It does not unblock the **content**. Every bank item carries
`status: draft_item_needs_review` in the pack's own data, so importing 67 unreviewed
items as structured fields would make the catalog claim more than the pack does. The
map makes the lift possible; it does not make it reviewed.

## Checking it

```bash
python3 - <<'PY'
import csv, json
rows = list(csv.DictReader(open("catalog/CI02_ID_MAP.csv")))
spec = json.load(open("intake/drive_pull_2026-10-29/QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack/"
                      "QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack/QAZ_CI02_Programming_Lesson_Specifications_v2_3.json"))
print(len(rows), "rows;", len({r["ci02_id"] for r in rows}), "unique ids;",
      "ids match pack:", {r["ci02_id"] for r in rows} == {r["id"] for r in spec["records"]})
PY
```

The same checks run in the commit that added this file: 67 rows, 67 unique ids, ids
equal to the pack's, every non-empty `academy_lesson_id` present in `academy.json`, and
`none` exactly where the lesson id is empty.
