# Intake — the education corpus, 2026-10-28 (final inventory)

**Question asked:** "Is that it? I thought there was far more educational material
in the Random finds folder — maybe I did not upload all of them."

**Short answer:** it was there and we did not have it; most of it is now on disk,
verified and ingested — **but the local corpus still does not match Drive.**
§4 lists exactly what is still out and why, with no exceptions hidden.

Everything below was measured in this workspace on 2026-10-28. Two passes are
recorded: the first (`abd4850`) recovered the compendium family; this second pass
enumerated every education folder, fetched the remaining text, and proved the
PDFs are readable after all.

---

## 1. Folders, enumerated recursively

| Folder | Drive id | Files seen | Text fetched | State |
|---|---|---:|---:|---|
| `Random find` | `1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` | 61 (2026-10-28 batch) | 39 | education text complete except two PDFs (see §4) |
| `Random find` (twin) | `1kMqmbqHxvZ22chqyjPjxco5Obnvxs1lY` | 0 | 0 | trashed/empty — HTTP 200, no children |
| `Vera files` | `1shRbmWQeLj_miYTUvBMnKJque-SLUP9z` | ≥100 (listing truncated) | 13 | only the Thomas/QAZ/PDF education subset taken |
| `20_QAZ_ACADEMY` | `1sb-sxxkvBUU0qUIdAdfbOprzNxYKGLLs` | 8 subfolders, 58 files | 12 | domains + Units + reference index taken |
| ├ `01_CURRICULUM` | `1jfeAWDrhUtChrTDMV_VrW8MFM8jWRkWb` | 26 top-level + 3 subfolders | 3 | `COMPENDIUM.md`, `educational_paragraphs.md`, compendium HTML |
| │ ├ `Units` | `1xBKTBIk57zx454LyLMVNvreP1WLD4wcS` | 4 | 3 | Unit00/01/02 taken (Unit00 has a second 11 KB copy) |
| │ ├ `domains (full-depth reading material)` | `1H7cNhlzan8Sja57ZusuKJhSrlywj2GPg` | 21 | 8 | 01–07, 09 taken |
| │ └ `Mathematics` | `1jXh1bxKVb2EuyGGyMLVoFOGszJWYseDX` | 14 | 0 | `QAZ_Mathematics_Reference.md` ×6 + workbook generators |
| ├ `02_ASSESSMENTS` | `1eEvlTATGVfZt_uWDT-sHp34j5BfTrf0C` | 0 | 0 | empty |
| ├ `03_MATHEMATICS_ENGINE` | `1tOI1MrQn7yuZ9Hp6cJ5Lr7Dhs0eeoZol` | 2 | 0 | `Mathematics_Workbook_Generator.html`, an 11-byte stub |
| ├ `04_LANGUAGES` → `Languages` | `1JlxEKGihOBb4c7Gc34JA3Sl8PCzlki4s` | 10 | 0 | English visual-dictionary pilot (md/html/json/csv/zip) |
| ├ `05_PROGRAMMING` → `Programming` | `1DcKC9YH-vsf5blev3SqHwsFv2IUtC41v` | 5 + 2 subfolders | 0 | QAZ course phase HTMLs, `00_SOURCE_CHARTER`, `previous_versions` |
| ├ `06_REVIEW_REQUIRED` | `15SaaKU2jdAyLtPp4TKgifzOtiwKKf5Nh` | 0 | 0 | empty |
| └ `Reference materials and log records` | `1Fag5YMZk-UEpl8yiNfm1S4XTbVWfyn87` | 1 | 1 | `REFERENCE_INDEX.md` |
| `Phase 4 charter` (`00_SOURCE_CHARTER` parents) | `1PeGHtxQEUi3mgJzp2bG7smBw_lrCFMP2` | 8 | 0 | md/pdf/zip charter set — md twin of a PDF we have |
| `03_qaz_archives_current` | `1O3xGlLbMQVJiJI7XW4_z8OzudSVgb-41` | 10 | 0 | `.ts/.tsx` app source + 2 HTML + 1 md |
| `QAZ html project (incomplete)` | `1Afmm7Oljn3B4rPPaNwhIjSvfmlYCu4IG` | ≈40 | 3 | `COMPENDIUM.md` ×6, hierarchy docs, `Master_Hierarchy` HTML |
| `QAZ Academy ` (trailing space) | `122lV5ICWTErAVxL8ckRgofN48F1RQzKr` | 0 | 0 | empty — HTTP 200, no children |

`md5Checksum` was requested for every fetched file where Drive publishes one;
§2 lists the ones checked. Drive does not publish an MD5 for Workspace-native
Docs (`Master Hierarchy v1`, 36 KB) — those were **not** exported.

## 2. What was fetched, and how it was verified

### Pass 1 (`abd4850`)

15 files. Byte counts matched Drive's `size` exactly; MD5 matched Drive's
`md5Checksum` for all seven where one was published:

```
f823fd54bb134b29d866efaae34b9292  Literature_Writing_Master_Compendium_v1.md
b2a161f6401cee56131e5121e3ddf3e9  Mathematics_Master_Compendium_v1.md
3cd7d7005089af7b4ed7d5b12864431b  Science_Master_Compendium_v1.md
4ed333816c9d3df4ef2b7c5123f77732  Science_Master_Compendium_v2.md
0c9774b87a6c345ebb6718d027c26f04  Science_Master_Compendium_v6.md
2d9aec69b6d9933ed99492c1d6194bd1  Science_Master_Compendium_v7.md
ac7ad2db934446300bdd546641a0fc6b  Science_Curriculum_Verification_Pack_v6.zip
```

### Pass 2 (this turn)

24 files, **24/24 byte-exact**, zero fetch failures:

```
OK     165858  Complete_Compendium_All_CheatSheets.pdf
OK     225885  Ultimate_Learning_Compendium.pdf
OK     112224  Ultimate_Learning_Compendium_EXPANDED_I-V.pdf
OK     117658  …_EXPANDED_I-V-1.pdf      OK 128754 …_I-V-2.pdf      OK 128754 …_I-V-3.pdf
OK    1518101  QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf
OK     213161  Vera_Script_Workbook.pdf
OK 4722/7237/3946/5746/5416/13279/5315/10843   01…07,09_*_full_depth.md
OK      28219  Thomas_Compendium_Section_15_Probability_Statistics_Stochastic_Notation_v2.md
OK 54470/49712/53327  Unit00/01/02 html
OK      57001  COMPENDIUM.md      OK 9289 educational_paragraphs.md
OK      29756  QAZ_Academy_Compendium_v0.1.html     OK 3209 REFERENCE_INDEX.md
```

`Thomas_Compendium_Section_15…` MD5 was confirmed against Drive's own
`md5Checksum` (`b14656193f0cb997292298a36cd68867`, 28,219 B).

## 3. PDFs: the earlier "no extractor" claim was wrong

`pdftotext` is absent and `pypdf` was not installed, but pip is reachable:

```
$ python -m pip install --target /tmp/pydeps pypdf
pypdf 6.21.3
```

All eight PDFs extracted, none failed:

| PDF | Pages | Extracted chars |
|---|---:|---:|
| `Complete_Compendium_All_CheatSheets.pdf` | 55 | 104,496 |
| `Ultimate_Learning_Compendium.pdf` | 76 | 140,891 |
| `…_EXPANDED_I-V.pdf` | 39 | 65,702 |
| `…_EXPANDED_I-V-1.pdf` | 41 | 68,441 |
| `…_EXPANDED_I-V-2.pdf` | 44 | 74,838 |
| `…_EXPANDED_I-V-3.pdf` | 44 | 74,838 |
| `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` | **905** | 2,147,976 |
| `Vera_Script_Workbook.pdf` | 216 | 94,583 |

The earlier pass's two PDFs were re-extracted the same way
(`Vera_Script_Workbook_REBUILT.pdf` 22 pp / 16,076 chars;
`Vera_Long_Horizon_Cognitive_Platform_Roadmap_v2.pdf` 23 pp / 45,571 chars).
Text is saved beside each PDF as `.md`, so it can be ingested.

## 4. Unified inventory — every education file, and its state

Legend: **ingested** = stored in the `qaz-academy` scope · **fetched** = on disk,
not yet stored · **duplicate** = identical MD5 to an ingested copy · **art-only** =
images with no text · **deferred** = deliberately not fetched this pass ·
**failed** = attempted and refused by tooling.

| Item (family) | Drive | State | Reason / note |
|---|---|---|---|
| Science compendium v1, v2, v6, v7 | Random find | **ingested** | v5/v6/v7 as `#part-…` chunks (15/20/28 parts) |
| Science compendium v5 | inside v6 pack | **ingested** | duplicate body, distinct generation |
| Mathematics compendium v1 | Random find | **ingested** | 1 record, 249,857 B |
| Literature & Writing compendium v1 | Random find | **ingested** | 1 record, 217,153 B |
| Science verification packs v1, v5, v6 | Random find | **ingested** | 292 chunks total across packs |
| Science Architecture Starter Pack v1 | Random find | **ingested** | |
| Literature Global Methodology Starter Pack v1 | Random find | **ingested** | |
| `QAZ_v2_1_Computing_IT_Curriculum_Build.zip` (30 files) | Vera files | **ingested** | node specs 10.4 MB → 88 parts |
| `StitchReaper_Technical_Education_Manual.docx` | Random find | **ingested** | converted with stdlib `zipfile` + tag strip → 54,301 B / 969 lines |
| Thomas Section 10, 12, 15 + recovery pack + manifest | Vera files / Random find | **ingested** | Section 15 fetched + MD5-checked this pass |
| `Complete_Compendium_All_CheatSheets.pdf` (55 pp) | Vera files | **ingested** (text) | PDF kept; text = 104,496 chars |
| `Ultimate_Learning_Compendium*.pdf` ×5 (244 pp) | Vera files | **ingested** (text) | 425,110 chars combined |
| `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` (905 pp) | Random find / charter | **ingested** (text) | 2,147,976 chars → 18 parts |
| `Vera_Script_Workbook.pdf` (216 pp) + `_REBUILT.pdf` | Random find | **ingested** (text) | 94,583 + 16,076 chars |
| `Vera_Long_Horizon_Cognitive_Platform_Roadmap_v2.pdf` | Random find | **ingested** (text) | 45,571 chars |
| `01–07, 09 *_full_depth.md` (8 of 21) | 20_QAZ_ACADEMY/domains | **ingested** | 55,998 B combined |
| `Unit00 / 01 / 02` HTML | 20_QAZ_ACADEMY/Units | **ingested** | 157,509 B; Unit00 has an 11,436 B second copy |
| `01_CURRICULUM/COMPENDIUM.md`, `educational_paragraphs.md`, `QAZ_Academy_Compendium_v0.1.html` | QAZ html project | **ingested** | 95,046 B |
| `REFERENCE_INDEX.md` | 20_QAZ_ACADEMY/reference | **ingested** | |
| `08, 10–21 *_full_depth.md` (13 files) | 20_QAZ_ACADEMY/domains | **deferred** | same shape as the 8 taken; one more fetch batch |
| `Mathematics/QAZ_Mathematics_Reference.md` ×6, workbook generators ×7 | QAZ html project | **deferred** | six generations of one reference; canonical-source rule needed first |
| `Languages/english_first_visual_dictionary_*` (10) | 04_LANGUAGES | **deferred** | 4.1 MB HTML + 951 KB JSON pilot; a *language* curriculum, not QAZ's |
| `Programming/QAZ_course_*.html` (5) + `00_SOURCE_CHARTER` (8) + `previous_versions` | 05_PROGRAMMING | **deferred** | superseded course snapshots; the charter md is already in `catalog/` |
| `QAZ_3.0_MASTER_PLAN.md`, `MASTER_PLAN_ROADMAP-QAZ_CHARTER.md` (113 KB) | QAZ html project / charter | **deferred** | already present at `.qaz_import/` and `catalog/` |
| `03_qaz_archives_current` (10: `.ts/.tsx`, 2 HTML, 1 md) | 03_qaz_archives_current | **deferred** | application source, not curriculum text |
| `Vera files` bulk (≥87 remaining) | Vera files | **deferred** | scripts (`offline_ai_sandbox*.py`, `godel*.py`, memory modules), duplicate `(2)` twins, and `Vera stuff.zip` at **5.2 GB** |
| `Realm_Character_Art_Book_25pct_Upscaled.pdf` (94.9 MB), `Realm_ArtBook_Expanded_25pct_Masters.zip` (75.6 MB), `Vera_Bishop_Clean_Artbook_Pages.zip` (3.4 MB), `StitchReaper_OS_concept_board.png` | Random find | **art-only** | no text; the two large ones also exceed the 64 MB discovery cap |
| `Succubus heart of dracula remoled.pdf`, `Baron Of Tempest Lore.pdf` | Random find | **art-only** | fiction/lore, no curriculum |
| GUI prototype (`main.py`, `brain.py`, `memory.py`, `personality*.py`, …) | Random find | **deferred** | second architecture, already judged; importing it would fork the agent |
| `Vera_Long_Horizon_Cognitive_Platform_Roadmap.pdf` (116 KB) | Random find | **deferred** | superseded by `_v2` which is ingested |
| Workspace-native `Master Hierarchy v1` Docs | QAZ html project | **deferred** | `md5Checksum` is null for Google Docs; would need export |

No file in this table is marked `failed`: every attempted fetch and every
attempted extraction succeeded.

## 5. Ingest numbers

```
pass 1 : 104 staged, 40 duplicates skipped, 40,656,485 B
         455 → 843 records, 8 chunked files → 292 chunks
pass 2 : 23 newly staged (1 duplicate), 127 files / 43,704,454 B in staging
         discovered 127 · created 23 · unchanged 104 · failed 0
         chunked_files 9 · chunks_created 18
         records 843 → 883
```

Retrieval proof, naming the scoped sources:

```
query 'entropy and the second law of thermodynamics' -> 3 hits
    file:qaz_academy/docs/catalog/SCIENCE.md
    file:qaz_academy/lessons/science/SCI-L5-11-01.md
    file:qaz_academy/data/academy.json#part-0029-of-0029

query 'barebones linux build shell hardening' -> 3 hits
    file:qaz_education/QAZ_Programming_Unit_to_Domain_I_Crosswalk_v2_0.csv
    file:qaz_education/drive2_pdf_text/QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.md#part-0001-of-0018
    file:qaz_education/QAZ_Computing_IT_Domain_I_Deep_Expansion_v2_0.json#part-0020-of-0021
```

The second query's top non-duplicate hit is a **909-page PDF's extracted text**,
chunked into 18 parts and resolvable — the thing the last pass said was
impossible.

## 6. Does the local corpus now match Drive?

**No.** It matches Drive for the QAZ science, mathematics, literature and
Computing/IT curriculum, the verification packs, the Thomas Compendium sections
fetched so far, and the eight PDFs listed in §3. It does **not** match Drive for:

1. 13 of the 21 `*_full_depth.md` domain files (08, 10–21).
2. Six generations of `QAZ_Mathematics_Reference.md` and seven workbook
   generators — needs a canonical-source decision, the same one flagged on
   2026-10-28 for the two math corpora.
3. The English visual-dictionary pilot (10 files, 4.1 MB HTML).
4. Five QAZ course snapshot HTMLs, `00_SOURCE_CHARTER`, `previous_versions`.
5. The ten `03_qaz_archives_current` application files.
6. `Vera files` bulk — ≥87 scripts, duplicate twins, and a 5.2 GB zip.
7. Art plates, two lore PDFs, and the GUI prototype (deliberate).
8. Workspace-native Google Docs, which have no MD5 and were not exported.

Two structural limits remain, unchanged:

* The corpus lives in `/tmp/qaz_codex_full` and dies with the runner; `qaz_probe`
  re-ingests `qaz_academy/` but **not** `intake/`.
* `pypdf` lives in `/tmp/pydeps`; it is a task-time tool, not a project
  dependency, and the repo's "no new third-party dependencies" rule still holds.

## 7. Reproduce

```bash
python -m pip install --target /tmp/pydeps pypdf          # extraction only

python -m vera_bishop.tools.ingest qaz_academy --home /tmp/qaz_codex_full \
    --scope qaz-academy --chunk-over-cap --max-files 600 --max-total-bytes 20000000
python -m vera_bishop.tools.ingest intake/random_finds_2026-10-28/qaz_education \
    --home /tmp/qaz_codex_full --scope qaz-academy --chunk-over-cap \
    --max-files 400 --max-file-bytes 1000000 --max-total-bytes 90000000

PYTHONPATH=/tmp/pydeps python - <<'PY'
from pathlib import Path
from pypdf import PdfReader
for p in sorted(Path('intake/random_finds_2026-10-28/drive2/pdfs').iterdir()):
    r = PdfReader(str(p)); t = "\n".join((x.extract_text() or "") for x in r.pages)
    print(p.name, len(r.pages), len(t))
PY

python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full
```

`intake/` is ignored, so a fresh checkout must re-download from Drive first; the
MD5s above are the identity check.
