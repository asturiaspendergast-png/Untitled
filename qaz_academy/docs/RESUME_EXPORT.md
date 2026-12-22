# QAZ Learning Resume Export

**Status:** executable projection of recorded learner evidence · **Date:** 2026-12-22
**Code:** [`qaz_academy/resume.py`](../resume.py) · **Data input:** learner state JSON

## 1. Purpose

The academy separates activity, evidence, verification, defence and mastery. The
resume export turns recorded learner state into a portable document without
flattening those distinctions.

It accepts a learner state JSON object:

```json
{
  "learner_name": "Example Learner",
  "completed": ["PROG-L1-02-01", "QAZ-U00"],
  "mastery": [
    {
      "lesson": "PROG-L1-02-01",
      "level": "M4",
      "capability": "Application",
      "scope": "lesson:PROG-L1-02-01",
      "task": "Write and test a small function.",
      "product": "functions.py with three tested functions",
      "verification_test": "pytest: 5 passed",
      "verification_passed": true,
      "failure_path": "Empty input raises a clear error",
      "defence": "Three to six sentences explaining why it works and where it fails.",
      "limitation": "Does not cover closures.",
      "archive": "archive/programming/PROG-L1-02-01/",
      "mentor": "Mentor name",
      "mentor_decision": "advance",
      "mentor_reason": "Evidence verified and defence answered.",
      "rubric": {"correctness": 3, "reasoning": 3, "evidence": 3, "transfer": 2},
      "assessed_on": "2026-12-22"
    }
  ]
}
```

## 2. Rules enforced in code

- Every completed identifier must resolve to an academy lesson or an operator unit.
- A mastery record is refused unless it carries an academy lesson ID, an M0–M11
  level, a task, product, verification test, passing verification status, failure
  path, three-to-six-sentence defence, limitation, archive path, mentor, `advance`
  decision, mentor reason and an ISO assessment date.
- Completion is reported as activity only. It never becomes a mastery claim.
- The export is deterministic: the same state produces identical JSON and Markdown.
- Learner data is not committed. The repository stores the exporter and tests only.

This schema matches the append-only records written by `QazMasteryStore` in
`stitchreaperos/session/qaz_learner.py`; a caller may read those ledgers and
combine them into the input object.

## 3. Output

JSON (`--format json`) includes summary counts, per-track completion, mastery
evidence records, completed operator units and explicit limitations. Markdown
(`--format markdown`, the default) is a document suitable for a learner's own
archive.

The document states clearly that it is not a degree, licence, certification or
guarantee of employment, and that completion hours are not a capability claim.

## 4. Commands

```bash
python -m qaz_academy resume state.json
python -m qaz_academy resume state.json --format json --output resume.json
python -m qaz_academy resume state.json --format markdown --output resume.md
```

## 5. Limits

- No official transcript, accreditation, identity verification or credential
  signature is implemented.
- No specialist review or employer validation is implied.
- Capability evidence for the QAZ system is separate and lives in the C0–C5
  ledger (`python -m qaz_academy knowledge --json`).
