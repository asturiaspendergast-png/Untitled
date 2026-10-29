# QAZ CI-02 Programming v2.3 — what the lesson pack adds

This is the one member of the six-archive pull that the tree has never seen: the
digest audit found **none of its 33 entries anywhere else in the worktree**. It is
not missing material. It is material the academy chose not to copy.

## What is in it

30 files on disk, 2,253,855 bytes.

| Part | Bytes | Shape |
|---|---:|---|
| `..._Lesson_Specifications_v2_3.json` | 229,360 | 67 records, 25 fields each |
| `..._Explorer_v2_3.html` | 223,859 | offline, searchable |
| `..._Complete_Lesson_Pack_v2_3.md` | 127,163 | the readable pack |
| `..._Practice_Workbook_v2_3.md` | 36,480 | 67 practice tasks |
| `..._Question_Bank_v2_3.json` | 36,322 | 67 records: `lesson_id`, `question`, `answer`, `practice`, `misconception_probe` |
| `..._Instructor_Answer_Guide_v2_3.md` | 24,408 | answers per topic |
| `..._Subcategory_Lesson_Blueprints_v2_3.json` | 20,656 | 9 blueprints |
| `..._Review_Queue_v2_3.csv` | 9,583 | 67 rows |
| `QAZ_CI02_External_Source_Register_v2_3.json` | 4,520 | candidate sources per record |
| `..._Gap_Register_v2_3.md` | 3,417 | 12 open review gates |
| `QAZ_Programming_Unit_to_CI02_Crosswalk_v2_3.csv` | 3,255 | 17 rows, Units 00–16 |
| `labs/` | — | 9 standalone Python labs + `test_ci02_labs.py` |
| `tests/` | — | 20-test structural suite + explorer runtime check |
| `source_materials/` | — | the Units 00–16 source file, and the **v2.2 CI-01 pack** (27 entries, no labs) |

Nine subcategories, 67 candidate topic records. Each record carries a
topic-specific explanation, worked code, expected output, practice task, quick
check with answer, a misconception/boundary probe, learning objectives,
assessment evidence and candidate reference IDs.

## What runs, and what does not verify

| check | result |
|---|---|
| `sha256sum -c SHA256SUMS_QAZ_CI02_v2_3_PACKAGE.txt` | **30 of 30 present files OK**; 3 listed entries cannot be read |
| `QAZ_CI02_v2_3_Test_Results.txt` | 20 tests, all ok — structural only |

The three unreadable lines are not damage in this pack. The manifest expects the
**v2.1 package to sit in `source_materials/`**, and that package shipped as a
sibling archive instead: two of the three (`..._Learning_Node_Specifications_v2_1.json`,
`..._Subcategory_Lesson_Blueprints_v2_1.json`) are inside
`QAZ_v2_1_Computing_IT_Curriculum_Build.zip`, and the third line is that zip itself.
Copying it into `source_materials/` would make the manifest verify end to end; it
has not been copied, because intake is preserved as received.

The pack says plainly what its own tests mean: *"Structural test success does not
prove all statements or demonstrate educational effectiveness."* Its gap register
lists 12 gates still open — claim-level citations, independent review of the C++,
Rust, Java and JavaScript comparisons, concurrency cancellation and shutdown,
retry/timeout idempotency, dependency versions, learner pilot, rubric calibration,
and review of node duplicates in the graph.

## What the academy already says

The academy supersedes this pack by name, in tracked files:

- `qaz_academy/data/academy.json`, programming track `scope_note`: *"This track
  supersedes the candidate CI-02 v2.3 content for new learners while preserving
  v2.3 as a historical release. The unsafe relative-path file example identified
  in the v2.4 review is not reproduced."*
- `qaz_academy/docs/CI02_REMEDIATION.md`: two lessons (`CI-02-SC-06-T-03`,
  `-T-07`) shared a snippet whose file example used an unsafe relative path.
- `qaz_academy/docs/MIGRATION_V5.md`: the Notion CI-02 v2.3 pack is recorded as a
  source — 67 records, 9 labs, review queue.

Scale comparison: v5's programming track is **31 modules, 93 lessons, 95.1 hours**;
CI-02 v2.3 is **9 subcategories, 67 candidates**.

## So what does it add

1. **Nine runnable labs.** The academy has no `labs/` directory at all. Each lab is
   a small standalone Python script — contract decomposition, type parsing, state
   transitions, function design, schema/data validation, defensive parsing, unit
   testing, release-manifest generation, message passing — with a test that checks
   syntax and refuses unsafe paths.
2. **A 67-question bank with answers and misconception probes**, machine-readable.
   v5 carries assessment inside each lesson pack, not as a queryable bank.
3. **A 17-row unit crosswalk** (Units 00–16 → CI-02) with a `strength` and a
   `boundary_note` per row. That is provenance v5 does not carry in this form.
4. **The nested v2.2 CI-01 Foundations pack** — a prior release travelling inside
   this one, 27 entries, no labs.
5. **A worked example of the before-state**: the pack is the artefact the
   remediation document describes, which makes that document checkable.

## Verdict

Preserve as a historical candidate; do not adopt. Nothing here argues against the
existing ruling — 67 candidates is fewer than v5's 93 lessons, the pack's own gap
register lists 12 open gates, and one lesson pair is already known to need
remediation. The salvageable parts are the **labs, the question bank and the
crosswalk**, and each is additive to v5 rather than a replacement for it. Whether
to lift them is a decision, not something this pass does.

No file was moved, adopted or deleted. All 30 files remain in intake under their
archive's relative paths, and this note is the tracked record.

The three salvageable parts are priced in
[CI02_SALVAGE_DECISION.md](CI02_SALVAGE_DECISION.md): the labs and the crosswalk cost
no schema change, the question bank needs a 67-row id mapping the pack does not
supply.
