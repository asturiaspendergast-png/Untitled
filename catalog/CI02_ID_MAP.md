# The CI-02 → academy id map

**67 rows, authored.** Each of the v2.3 pack's topic records gets a target lesson in
this academy, or an explicit `none`. This is the mapping the question bank was
blocked on: without it, 67 items keyed `CI-02-SC-01-T-01` have nowhere to land in a
catalog keyed `PROG-L1-01-01`.

The file is [`CI02_ID_MAP.csv`](CI02_ID_MAP.csv): `ci02_id, ci02_title,
ci02_subcategory, academy_lesson_id, basis, note`.

| Basis | Rows | Meaning |
|---|---:|---|
| `direct` | **32** | The academy lesson teaches this topic as its subject |
| `related` | **27** | Adjacent teaching; the topic is partly covered or covered under another name |
| `none` | **8** | No academy lesson covers it; `academy_lesson_id` is empty |

59 of 67 topics map onto **39 of the 93** programming lessons. Thirty-four lessons are
untouched by this pack, and eight topics have no home at all.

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

## The eight gaps

These are the pack's topics the academy has no lesson for — the useful output of the
exercise, because they are a curriculum gap list rather than a mapping failure:

| Topic | Note |
|---|---|
| Numeric precision | float/decimal is not taught; `qaz_ci02_types_lab` demonstrates it |
| State machines | no finite-state lesson; `qaz_ci02_state_lab` is the runnable example |
| Recursion and base cases | traversal uses recursion, base cases are never taught |
| Pure vs impure functions | the labs use pure functions without naming the property |
| Dependency injection concepts | absent |
| Test doubles and fixtures | absent |
| Fuzzing concepts | absent |
| Coverage limitations | coverage itself is not taught |

Four of the eight already have a runnable lab in `qaz_academy/labs/`, which is a smaller
gap than it looks: the behaviour exists, the lesson does not. What authoring them
would cost — placements, ids, and the eleven test assertions that pin 360 — is priced
in [CI02_GAP_LESSONS.md](CI02_GAP_LESSONS.md).

## What it unblocks, and what it does not

It unblocks the **shape** of the bank lift: `checks` on `Lesson`, populated through
`build_qaz_data.py`, validated in `model.py`, rendered by the site and docs generators.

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
