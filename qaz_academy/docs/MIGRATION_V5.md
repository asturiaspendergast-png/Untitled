# QAZ Academy v5 — Migration and Reconciliation

**Date:** 2026-10-25 · **Scope:** QAZ Academy only · **Sources:** Google Drive, Notion, local `math_engine/` and `dictionary_pack/`

## 1. What existed

| Record | Locator | What it actually contained |
|---|---|---|
| Drive `QAZ` | `1tEeEeyEEquNE1Y1bz8ZMrGf9LU48obiN` | legacy root: `Reference materials and log records`, `QAZ html project (incomplete)`, `QAZ Academy` |
| Drive `QAZ Academy` | `122lV5ICWTErAVxL8ckRgofN48F1RQzKr` | six folders: `01_CURRICULUM`, `02_ASSESSMENTS`, `03_MATHEMATICS_ENGINE`, `04_LANGUAGES`, `05_PROGRAMMING`, `06_REVIEW_REQUIRED` |
| Drive `04_LANGUAGES` | `1-p-IZojOtZF384-UqGenLCG-IQKDf4w5` | English-first visual dictionary pilot v1.7 (markdown, HTML, JSON, CSVs, ZIP) |
| Drive `05_PROGRAMMING` | `1M-dqh7Nnljpuu6qGAf-26qa3ZFVeozGM` | QAZ 3.0 master plan, roadmap, course checkpoint |
| Drive `03_MATHEMATICS_ENGINE` | `1tOI1MrQn7yuZ9Hp6cJ5Lr7Dhs0eeoZol` | workbook generator HTML and a small `v2_with_domain_descriptions.html` |
| Notion `Bishop: Project QAZ` | `3d3b95cd-bef8-814d-9870-d20f46459299` | architecture, 21 domains, M0–M11 mastery, build status |
| Notion CI-02 v2.3 | `3f6b95cd-bef8-814b-9093-cd58f7d1d3f2` | 67 programming lesson records, 9 labs, review queue |
| Notion CI-02 v2.4 review | `3f6b95cd-bef8-8153-b621-f088ed9b7169` | duplicate-code and unsafe-file-example findings |
| Notion CI-03 v2.4 | `3f6b95cd-bef8-81d1-b594-d344dfd13d67` | 72-topic language pack, 9 subcategories, explorer |
| Local `math_engine/` | `math_engine/src/` | placement bands A1–F, 57 skills, workbook generators for 8 subjects |

The Drive `QAZ Academy` subfolders were mostly empty containers; the actual content lived in the
Programming folder, Notion pages and the local repository. That is why v5 does not try to mirror
the old folder tree. It builds one catalog and points back to the records.

## 2. What v5 does with each record

### 2.1 QAZ 3.0 Master Plan

Used as the canonical source for:

- QAZ identity, personality and teaching doctrine;
- the 13-part lesson standard;
- the 26-unit computing map (Units 00–25);
- the science masterplan progressions in mathematics, physics, chemistry, biology and botany;
- the source-evaluation list.

Not copied wholesale. The 26-unit map is retained as the **Computing & IT** spine inside the
Programming track and the cross-track record; the new academy adds the three other tracks rather
than replacing it.

### 2.2 CI-02 Programming v2.3

Preserved as historical candidate content. v5 does **not** copy its 67 records or its worked-code
bodies. The review's findings are treated as constraints:

- 67 records but 35 distinct worked-code bodies → v5 writes topic-specific lessons instead of
  duplicating examples;
- unsafe relative-path `example.txt` write/read/unlink → v5 uses `tempfile.TemporaryDirectory()`
  in every file example and refuses the unsafe pattern in validation;
- Python syntax parsing is not execution → v5 marks examples by declared runtime and requires
  execution in review.

The new programming track has 93 lessons across six levels, not 67 topic records at one level; the
additional modules cover cryptography, reverse engineering, Windows/Android/kernel boundaries,
forensics/detection/response and game/simulation state.

### 2.3 CI-03 Languages v2.4

The CI-03 pack is ambiguous: it discusses natural-language learning concepts (form, syntax,
semantics, pragmatics, acquisition, vocabulary, transfer, interference) but also language-runtime
labels for Python, C, C++, Java, Rust, JavaScript, shells and WebAssembly. v5 resolves this by
splitting:

- `LANG-*` — natural language arts, literature, linguistics, world languages and translation;
- `PROG-*` — programming languages, runtimes and systems.

The 72-topic count is preserved as a starting design constraint, then extended to 84 lessons in
v5.2. No claim is made that the topics are the same 72.

### 2.4 Visual dictionary pilot

Used for the language-art cards and bilingual form candidates. The image blocks are **not**
generated. The v5 studio keeps them as editable learner frames. The dictionary's own status is
preserved: source-checked candidate; native-speaker review pending; audio out of scope.

### 2.5 Mathematics engine

The local engine is retained and upgraded, not forked into a second product:

- placement skills are the source of truth for placement ids;
- the workbook generator keeps its eight original subjects and adds twenty-five more;
- v3 publishes a 33-subject manifest and independent structural/semantic audits;
- `qaz_math_bridge.json` records all 87 lessons, 47 with a placement skill and 87 with a workbook subject.

## 3. What was added

- 4 tracks × 6 levels, 120 modules total (28 Languages, 31 Programming, 29 Mathematics, 32 Science).
- 360 lesson specifications: 84 Languages, 93 Programming, 87 Mathematics, 96 Science.
- 360 full QAZ-standard packs: 31 hand-authored flagship packs and 329 generated from the
  lesson specification, module laboratory and source registry. The 45 v5.2 lessons carry authored
  why/example/terminology fields so their generated packs are specific.
- A validated prerequisite graph with no cycles or dangling ids.
- A self-contained offline explorer with search, progress and 36 editable language-art cards.
- 47 source records and 16 Drive/Notion provenance records.
- A science ladder that reaches quantum field theory, general relativity, condensed matter,
  multi-messenger astrophysics and complexity, not a K–12 survey.
- A math-engine bridge and a v3 workbook generator.
- Tests for structure, CLI, site generation and bridge integrity.

## 4. What was deliberately not done

- **No destructive Drive or Notion migration.** The records are source material. Moving them
  again would repeat the earlier false-success risk.
- **No claim that all knowledge is covered.** The academy covers a broad ladder and names its
  review gates. "All human knowledge" is not a finite, stable or verifiable set.
- **No generated images.** The language-art blocks are editable by design.
- **No audio.** Pronunciation candidates remain text and review status only.
- **No subject-specialist certification.** The catalog is authored, not reviewed.
- **No replacement of the 26-unit computing charter.** It remains the engineering spine; the
  academy adds general education tracks around it.

## 5. Where the old records still win

If a v5 lesson conflicts with a primary source, the primary source wins. If a v5 lesson conflicts
with a recorded QAZ decision in Notion, the decision is reviewed, not silently overwritten. If a
Drive record contains learner data or unpublished source material, it is not copied into GitHub.

## 6. Verification

The v5 release is verified by:

```bash
python3 -m qaz_academy validate
python3 -m unittest discover -s qaz_academy/tests -t .
python3 scripts/audit_qaz.py
```

The tests check the catalog shape, prerequisite graph, level coverage, science strands, language
art, programming example isolation, math bridge targets, docs and site generation. They do not
certify the truth of every lesson; that is the subject-review gate.
