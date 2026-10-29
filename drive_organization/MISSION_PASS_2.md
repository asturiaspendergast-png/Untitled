# Pass 2 — scaffolding rectification, dictionary v1.8, math engine v2

**Date:** 2026-10-24
**Scope attempted:** APK projects, terminal project, StitchReaperOS, Vera Bishop, QAZ / QAZ Academy, books and novels, language dictionary packs, mathematics engine.

---

## 1. What the documentation said

Read before acting:

| Document | What it governs |
|---|---|
| `AI_MULTI_DRIVE_MASTER_PLAN_ROADMAP_CHARTER_v2.0.md` | preservation rules, logging, duplicate policy, review queue |
| `MASTER_ROADMAP_AND_INDEX.md` | project inventory and the open structural decisions |
| `KAT_MASTER_HIERARCHY_CATALOG.md` | per-project placement rules, "misplaced items" convention |
| `WORKSPACE_5_FILESYSTEM_ORGANIZATION.md` + scaffold guide | the target tree |
| `MASTER_INDEX.md` | live state of Vera, QAZ, Stitch Shell, Lerk, RicHybrid |
| `QAZ_Mathematics_Reference.md` | the maths bands and the workbook generator's intended coverage |
| dictionary pack `v1.7` md + JSON schema | the dictionary's own evidence and versioning rules |

The charter's constraint that shaped everything: **do not invent** content, evidence or verification. Absent facts are recorded as `UNKNOWN` / `NOT_AUDITED`, not filled in.

## 2. Drive changes

### 2.1 Books and novels — scaffolding built

`BOOK_NOVEL` held three loose markdown files and no structure. Built the charter §8 model:

```
BOOK_NOVEL/
├── 00_INDEX_AND_LOGS/      ← the three existing logs moved here
├── 01_SOURCE_VERSIONS/
├── 02_CHAPTERS/
├── 03_RECONSTRUCTION/
└── 04_REVIEW_REQUIRED/
```

Moved into `00_INDEX_AND_LOGS`: `INDEX_update_2026-10-13_heart_of_Dracula.md`, `Discoveries_Log_continued_2026-10-13.md`, `Discoveries_Log.md`.

### 2.2 QAZ Academy — scaffolding built

`QAZ Academy` held two project folders and three loose files. It now has:

```
QAZ Academy/
├── 01_CURRICULUM/           ← QAZ_PERSONA_PRODUCT_BOUNDARIES.md
├── 02_ASSESSMENTS/
├── 03_MATHEMATICS_ENGINE/   ← workbook generator + the broken v2 file
├── 04_LANGUAGES/            ← the Languages folder, moved in whole
├── 05_PROGRAMMING/          ← the Programming folder, moved in whole
└── 06_REVIEW_REQUIRED/
```

`02_ASSESSMENTS` is intentionally empty: no assessment content exists yet, and inventing a curriculum was out of scope for this pass.

### 2.3 Scaffold gaps filled in the 20-layer hierarchy

| Layer | New folder | For |
|---|---|---|
| `01_ANDROID_HOST` | `apk_projects`, `apk_builds` | the ArcaneWardrobeRPG Android project families and built artifacts |
| `06_STITCH_SHELL` | `terminal_upstream_research` | konsole / terminator source, distinct from the live terminal |
| `09_DEVELOPMENT` | `language_dictionary_packs` | the v1.7 → v1.8 dictionary line |

### 2.4 Files restored from trash

Two files were sitting in the trash and were restored rather than left silently missing:

- `Discoveries_Log.md` (8,208 B) — a book log that belongs in the new index folder.
- `v2_with_domain_descriptions.html` (11 B) — a failed write, kept and flagged as broken rather than silently deleted.

## 3. Language dictionary pack v1.8 — built and validated

**Source:** `english_first_visual_dictionary_offline_pilot_v1_7` (JSON 951 KB, md 71 KB, coverage CSV).
**Output:** `dictionary_pack/v1_8/` in this workspace.

### What was actually wrong in v1.7

`translation_schema` declares 47 fields per translation record. Across all 360 records:

| Missing field | Records affected |
|---|---|
| `unique_language_profiles` | 360 |
| `target_language_profiles` | 360 |
| `remaining_language_profiles` | 360 |
| `coverage_definition` | 360 |
| `alternate_forms` | 307 |
| `evidence_level` | 296 |
| `dictionary_audit_edition` / `_date` | 296 each |
| `dictionary_audit_source` / `_name` / `_form` / `_note` | 267 each |
| `local_audio` | 1 |

So four declared fields were absent from **every** record, and 296 records carried no audit marker at all — meaning "never audited" and "field not applicable" were indistinguishable.

### What v1.8 does

- Every record now carries all 47 declared fields: **0 schema violations** (verified programmatically).
- Missing evidence is written explicitly as `UNKNOWN` / `NOT_AUDITED`, never omitted.
- All coverage counters recomputed from the records and cross-checked against the stored values.
- A validation report and a rebuilt coverage CSV ship with the pack.

### What v1.8 does not do

No translation, dictionary source, acoustic check, native-speaker review or publication review was added or invented. Coverage is unchanged at **289 of 500 profiles (57.8%)**; native-speaker and publication verification remain **0 / 0**. The one genuine internal conflict — `apple` claims 102/100 coverage yet still asks for 14 more candidates — is reported, not silently rewritten.

## 4. Mathematics workbook generator v2 — audited, fixed, extended

**Source:** the largest `Mathematics_Workbook_Generator.html` (40,659 B, 65 templates across 8 subjects).
**Output:** `math_engine/Mathematics_Workbook_Generator_v2.html` in this workspace.

### Audit result on v1

Exercised every template 400 times each — **26,000 generated questions**, including 2,800 prompts whose arithmetic could be evaluated independently.

- **Arithmetic errors: none.** All 2,800 numeric prompts matched their stated answers.
- **Template errors: 4.** Four trigonometry templates stated the quantity they then asked for ("the shorter leg is 7 ... find k", answer 7). All four rewritten to ask for a computed result instead.
- **Coverage gaps: 15 of 23 subjects had `templates: null`** — Calculus, Linear algebra, Discrete mathematics, Probability, Statistics, Number theory, Abstract algebra, Real analysis, Complex analysis, Differential equations, Numerical mathematics, Mathematical logic, Optimization, Applied mathematics, Mathematical research. The subject appeared in the UI with guide text but generated no problems.

### What v2 does

- Fixes all four self-answering trigonometry templates.
- Adds **90 new templates** across the 15 empty subjects (6 per subject, two per difficulty tier).
- Verified: **23/23 subjects have generators, 155 templates, 62,000 generated questions, zero audited defects.**

Spot-checked by hand after the build: `8x²` derivative at x=1 → 16; `[[6,0],[0,2]]·(1,1)` sum → 8; 2⁴ → 16; median of 5,11,7 → 7; divisors of 8 → 4; `(1+3i)(1−3i)` → 10; min of `2x²+8` → 8; 654 at 8% for 2 years → 104.64. All correct.

## 5. Blocked, not done

### 5.1 New files cannot be uploaded to Drive

The connected Drive tools can create folders, move, copy, rename and trash — but there is **no content-upload path**. `CREATE_FILE` only accepts a file already staged by a prior download. So the v1.8 dictionary pack and the v2 generator exist in this workspace and cannot be placed into `04_LANGUAGES` / `03_MATHEMATICS_ENGINE` by me. They need to be uploaded manually, or the integration needs a write/upload scope.

### 5.2 Project content not migrated

- `Art and apk` holds the ArcaneWardrobeRPG Android/Godot material: ~7 project zips (up to 82 MB), a Godot project, dozens of `.glb` hair/body meshes, and 5 `MainActivity.kt` variants. Filing that correctly requires identifying which zip is the current build — not attempted, and not guessed at.
- The terminal research zips (konsole 5.1 MB, terminator 1.3 MB) still live in `VBProject`, `02_shell_terminal`, and `Base` in multiple copies.
- Deep trees (`VBProject` 00–19, `VBStruct`, `QAZ/Programming`, `QUARANTINE`) remain unenumerated.
- QAZ Academy curriculum content — 21 domains / 224 subtopics — was **not** generated. Writing curriculum is content authoring, not organising, and fabricating it would violate the charter.
- "Programming languages in the works": the `Programming` folder is now filed, but no course content was produced.

## 6. Files produced in this workspace

```
dictionary_pack/
  build_v1_8.py
  v1_8/english_first_visual_dictionary_offline_pilot_v1_8.json   (1.16 MB)
  v1_8/english_first_visual_dictionary_offline_pilot_v1_8_translation_coverage.csv
  v1_8/v1_8_validation_report.md
math_engine/
  audit.js, audit_v2.js, build_v2.js, generators_v2.js
  Mathematics_Workbook_Generator_v2.html
  src/generator_v1.html, generator_v2.js, placement.html, reference.md
```
