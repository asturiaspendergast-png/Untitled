# QAZ Knowledge Architecture — First Adoption

**Status:** executable projection, authored and unreviewed · **Date:** 2026-12-22
**Command:** `python -m qaz_academy knowledge` · **Code:** [`qaz_academy/knowledge.py`](../knowledge.py)
**Specification:** [`QAZ_KNOWLEDGE_MASTERY_MATRIX.md`](QAZ_KNOWLEDGE_MASTERY_MATRIX.md)

## 1. What changed

The Knowledge and Mastery Matrix was a specification with no executable projection.
`knowledge.py` now builds one from the live catalog without rewriting `domains.json`
or changing any of the 374 lessons, 121 modules or 47 sources.

| Layer | Count | Notes |
|---|---|---|
| Knowledge nodes | 374 | One per lesson; each carries domain, lifecycle state, citation and evidence class |
| Skill nodes | 374 | Task, evidence and M0–M4 mastery targets; targets are not awards |
| Procedures | 121 | One module laboratory per module, status `candidate` |
| Strategies | 0 | No authored strategy nodes; the projection does not invent them |
| Competencies | 12 | XC-01–XC-12: 11 linked to lessons, 1 explicit gap (XC-09) |
| Methods | 8 | Pilot records, each given one Bishop evidence class |
| Assessments | 8 | Pilot designs, not learner results |
| Resources | 47 | Source records with URL, licence note and use |
| Roadmaps | 5 | 26-unit operator overlay plus four track progressions |
| Event history | 0 committed | Append-only learner events live in the learner store, never in Git |
| Typed relationships | 744 | `ENABLES` (374) and hard `PREREQUISITE` edges (370), each with a reason |

## 2. D00–D15 planning view

Each of the 224 live subtopics is assigned to exactly one Matrix domain, so the
counts still add to 224: **121 mapped** (full or partial lesson link) and **103 none**.

The mapping is total. Three cases needed explicit rules:

- `D15-03 Statistics` is assigned to D01 as the Matrix table states, not to D14.
- `D08 Social Sciences & Humanities` is split: Linguistics goes to D08, the social
  sciences to D07 (D06 humanities and D07 social sciences share it in the spec).
- `D13 Civics, Society & Global Studies` sends its first five subtopics to D11 and
  `Global systems` to D13.
- `D18 University & Advanced Specialization` was omitted from the Matrix §10 table.
  It is assigned to D00 in code as a recorded extension, not dropped.

Each Matrix domain carries its own full/partial/none counts and the list of
unmapped subtopic IDs.

## 3. Honest limits

- **Capability ledger:** one C0 record per Matrix domain. C0 means "not evaluated".
  Supported tasks, sources and confidence are empty. No C1–C5 claim is made.
- **Mastery:** targets are declared on skill nodes, but zero learner mastery records
  are committed. A validator pass is not a review.
- **Specialist review:** not performed. No node is labelled reviewed.
- **Legacy pilot nodes:** QAZ-001 to QAZ-019 appear as records. QAZ-001/002/003/005/
  006/008/009/010/011/012/014/016 are named from the archive or pilot records;
  QAZ-004/007/013/015 remain opaque. QAZ-017/018/019 are required pilot IDs with no
  source title, so they stay `unresolved-source-identifier` rather than invented.
- **Strategy catalog:** empty by design.

## 4. Commands

```bash
python -m qaz_academy knowledge --check
python -m qaz_academy knowledge --domains
python -m qaz_academy knowledge --json
```

## 5. Roadmap coverage

This projection covers the executable parts of QA-046, QA-048, QA-049, QA-050,
QA-052, QA-053, QA-054, QA-056 and QA-060. QA-047 (README link), QA-055 (limitation
language enforcement in a runtime refusal test), QA-057 (section-level citations
for a sampled lesson), QA-058 (dated volatile claims), QA-059 (documented
reconciliation), QA-051 (six full versioned pilot node specs) and QA-061 (dated
migration decision) still need work before all of QA-046–QA-061 are complete.
