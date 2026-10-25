# QAZ Academy v5.1 — Release Notes (historical)

> **Current release:** v5.2.0 — see [`RELEASE_NOTES_V5_2.md`](RELEASE_NOTES_V5_2.md). This file is
> kept as the v5.1 record; its counts are historical and must not be read as current totals.

**Released:** 2026-10-25 · **Status:** authored · **Previous release:** v5.0.0 (same date, preserved below)

## 1. Headline

QAZ Academy is now one validated catalog with four tracks, six levels, a prerequisite graph and a
complete 13-section pack for every lesson:

```text
4 tracks · 105 modules · 315 lessons · 302.3 learner hours
315 full QAZ-standard lesson packs (31 hand-authored, 284 generated from specifications)
47 source records · 16 Drive/Notion provenance records
24 editable language-art cards
0 external web dependencies in the explorer
```

The catalog remains **authored**, not subject-specialist **reviewed**. Generated packs are
explicitly authored candidates: they are grounded in each lesson's task, evidence, module
laboratory and sources, but they are not pretending to be specialist-certified chapters.

## 2. What changed in v5.1

### 2.1 Every lesson now has a complete pack

v5.0 shipped specifications for 288 lessons but only 31 full packs. v5.1 keeps the 31 hand-authored
flagship packs and generates the other 284. Each generated pack has all 13 QAZ sections:
identity/prerequisite check, what, why, how, worked example, terminology, guided laboratory,
assignment, acceptance test, troubleshooting, mentor log, bibliography and archive.

The generator is deterministic and grounded in the module laboratory, the lesson's task and
evidence requirement, the module assessment and the source registry. It is
[`scripts/qaz_packgen.py`](../../scripts/qaz_packgen.py). Rebuilding the catalog rewrites generated
packs; hand-authored packs are never overwritten.

### 2.2 Languages

- 72 lessons, 24 modules, all six levels, **all 72 full packs**.
- 24 editable language-art cards, up from 12. The new cards cover morphemes, syntax trees,
  speech acts, implicature, discourse, citation, literary lenses, prosody, corpora, annotation,
  language families and endangerment.
- No generated images and no audio. The frames remain editable learner blocks.
- World-language labs remain strategy-based with Spanish as the default example, not a claim of
  native-speaker verification.

### 2.3 Programming

- 87 lessons, 29 modules, **all 87 full packs**.
- New modules: Cryptography and Trust; Reverse Engineering and Binary Analysis; Windows, Android
  and Kernel Foundations; Forensics, Detection and Incident Response; Game Engines, Simulation
  and RPG Systems.
- New safe hash/HMAC example uses no file writes and no production key.
- The CI-02 unsafe relative-path example remains excluded; the validator and tests still enforce
  temporary-workspace isolation.

### 2.4 Mathematics

- 78 lessons, 26 modules, **all 78 full packs**.
- New modules: Real Analysis, Algebra and Number Theory; Complex Analysis and Mathematical
  Modelling.
- The bridge now covers **all 78 lessons**: 31 have a verified placement skill, 78 have at least
  one workbook subject.
- Workbook v3 now has **33 subjects and 218 templates**, adding place value, integrals, number
  theory, abstract algebra, real analysis, complex analysis, mathematical logic, optimization,
  applied mathematics and proof.
- Two audit harnesses: 65,400 structural/numeric template runs and 15,750 independent
  prompt-to-answer semantic checks.

### 2.5 Science

- 78 lessons, 26 modules, **all 78 full packs**.
- New modules: Particle Physics, Condensed Matter and General Relativity; Synthetic Biology,
  Earth Systems and Science Communication.
- The L5 ladder now goes beyond the first quantum/relativity survey into the Standard Model,
  emergent phases, relativistic tests, construct design, detection vs attribution and
  reproducibility.
- Every level still includes inquiry, physics, chemistry, biology and Earth/space.

### 2.6 Documentation and verification

- README, migration record, bridge document and all four ladder documents updated.
- Generated catalog docs now report 105 modules, 315 lessons, 315 packs, 47 sources and 24 cards.
- Tests updated for the new totals and for every-lesson workbook coverage.

## 3. Verification record

```bash
python3 -m qaz_academy validate
python3 -m unittest discover -s qaz_academy/tests -t .
node math_engine/audit_v2.js
node math_engine/audit_v3.js
node math_engine/audit_v3_semantics.js
python3 scripts/build_qaz_data.py
python3 -m qaz_academy build
```

The final run recorded 0 validation errors, 0 warnings, and 53 academy tests passing. The v3
structural audit ran 65,400 template instances with no structural defects; the semantic audit
checked 15,750 independently recomputed answers.

## 4. Known gaps

- Subject-specialist review is not complete; generated packs and frontier claims need reviewers.
- Native-speaker review and audio remain out of scope.
- C, Rust, Java and shell examples are not executed by a polyglot CI yet.
- The 26-unit QAZ computing charter is mapped and extended, not rewritten in full.
- Drive and Notion are source records; v5.1 does not modify them.
- "All human knowledge" is not a finite, stable or verifiable set. The academy is a broad,
  auditable ladder with named review gates, not a claim of completeness.

## 5. Compatibility

- Python 3.10+ for the academy package (tested on 3.12).
- Node 18+ for the math-engine build and audits (tested on 24).
- No third-party Python dependencies.
- No external web requests from the explorer.

## 6. Next gate

Review, not another volume expansion. The highest-value next work is:

1. have a subject specialist review one hand-authored module and one generated module per track;
2. run every Python example in CI and add a polyglot runner for the declared runtimes;
3. pilot one assessment per level and calibrate the rubrics;
4. add native-speaker review for the 24 language-art cards;
5. decide whether botany becomes a dedicated L4–L5 science strand.

---

## Archive: v5.0.0 release record

v5.0.0 (2026-10-25) established the catalog architecture: 4 tracks, 96 modules, 288 lesson
specifications, 31 hand-authored full packs, 40 source records, 12 language-art cards, the
prerequisite graph, the offline explorer and the first math-engine bridge. It is preserved here
as the baseline that v5.1 extended. The v5.0 count of 41 bridged mathematics lessons is superseded
by the 78-lesson bridge; the v5.0 statements about 31 packs and 12 cards are historical, not
current.
