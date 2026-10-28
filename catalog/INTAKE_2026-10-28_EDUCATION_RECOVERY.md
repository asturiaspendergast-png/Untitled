# Intake — the education corpus, 2026-10-28 (final inventory)

**Question asked:** "Is that it? I thought there was far more educational material
in the Random finds folder — maybe I did not upload all of them."

**Short answer:** it was there and we did not have it. Three passes later the
QAZ education corpus is complete on disk and ingested — every compendium
generation, every verification pack, all 21 domain files, the charter, and the
text of all eight PDFs. What is still out is listed by name in §6, with its
reason; nothing is hidden behind "miscellaneous".

Everything below was measured in this workspace on 2026-10-28.

---

## 1. Folders, enumerated recursively

| Folder | Drive id | Files seen | Taken | State |
|---|---|---:|---:|---|
| `Random find` | `1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` | 61 | 39 | education text complete; art/lore/PDF-v1 excluded (§6) |
| `Random find` (twin) | `1kMqmbqHxvZ22chqyjPjxco5Obnvxs1lY` | 0 | 0 | empty (HTTP 200, no children) |
| `Vera files` | `1shRbmWQeLj_miYTUvBMnKJque-SLUP9z` | ≥100 | 13 | Thomas + QAZ + PDF education subset only |
| `20_QAZ_ACADEMY` | `1sb-sxxkvBUU0qUIdAdfbOprzNxYKGLLs` | 8 children, 58 files | 25 | **domains 21/21**, Units 3/4, reference index |
| ├ `01_CURRICULUM` | `1jfeAWDrhUtChrTDMV_VrW8MFM8jWRkWb` | 26 + 3 subfolders | 3 | `COMPENDIUM.md`, `educational_paragraphs.md`, compendium HTML |
| │ ├ `Units` | `1xBKTBIk57zx454LyLMVNvreP1WLD4wcS` | 4 | 3 | Unit00/01/02 (Unit00 has an 11 KB second copy) |
| │ ├ `domains` | `1H7cNhlzan8Sja57ZusuKJhSrlywj2GPg` | 21 | **21** | every `*_full_depth.md` |
| │ └ `Mathematics` | `1jXh1bxKVb2EuyGGyMLVoFOGszJWYseDX` | 14 | 1 | newest `QAZ_Mathematics_Reference.md` only |
| ├ `02_ASSESSMENTS` | `1eEvlTATGVfZt_uWDT-sHp34j5BfTrf0C` | 0 | 0 | empty |
| ├ `03_MATHEMATICS_ENGINE` | `1tOI1MrQn7yuZ9Hp6cJ5Lr7Dhs0eeoZol` | 2 | 0 | workbook generator + 11-byte stub |
| ├ `04_LANGUAGES` → `Languages` | `1JlxEKGihOBb4c7Gc34JA3Sl8PCzlki4s` | 10 | 0 | English visual-dictionary pilot |
| ├ `05_PROGRAMMING` → `Programming` | `1DcKC9YH-vsf5blev3SqHwsFv2IUtC41v` | 5 + 2 subfolders | 0 | course snapshots + `00_SOURCE_CHARTER` |
| ├ `06_REVIEW_REQUIRED` | `15SaaKU2jdAyLtPp4TKgifzOtiwKKf5Nh` | 0 | 0 | empty |
| └ `Reference materials and log records` | `1Fag5YMZk-UEpl8yiNfm1S4XTbVWfyn87` | 1 | 1 | `REFERENCE_INDEX.md` |
| Phase-4 charter | `1PeGHtxQEUi3mgJzp2bG7smBw_lrCFMP2` | 8 | 0 | superseded by the charter markdown (§6) |
| `03_qaz_archives_current` | `1O3xGlLbMQVJiJI7XW4_z8OzudSVgb-41` | 10 | 1 | integration note taken; 9 app-source files out |
| `QAZ html project (incomplete)` | `1Afmm7Oljn3B4rPPaNwhIjSvfmlYCu4IG` | ≈40 | 4 | `COMPENDIUM.md` ×6, hierarchy docs, math reference |
| `QAZ Academy ` (trailing space) | `122lV5ICWTErAVxL8ckRgofN48F1RQzKr` | 0 | 0 | empty (HTTP 200, no children) |

## 2. Three passes, every file size-checked against Drive

| Pass | Files | Verification | Result |
|---|---:|---|---|
| 1 (`abd4850`) | 15 | sizes exact; MD5 matched all 7 published checksums | 455 → 843 records |
| 2 (`86a6dea`) | 24 | **24/24 byte-exact**, 0 failures | 843 → 883 records |
| 3 (this commit) | 18 | **18/18 byte-exact**, 0 failures | 883 → **901 records** |

Pass-3 files and their verified byte counts:

```
OK   5216 08_Social_Sciences_and_Humanities_full_depth.md
OK   8198 10_Engineering_and_Technology_full_depth.md
OK   3025 11_Arts_and_Creative_Studies_full_depth.md
OK   2387 12_Health_Physical_and_Life_Skills_full_depth.md
OK   2433 13_Civics_Society_and_Global_Studies_full_depth.md
OK   2941 14_Business_Economics_and_Finance_full_depth.md
OK   3492 15_Research_and_Scholarship_full_depth.md
OK   3198 16_Practical_and_Vocational_Education_full_depth.md
OK   3176 17_Interdisciplinary_Studies_full_depth.md
OK   2279 18_University_and_Advanced_Specialization_full_depth.md
OK   3161 19_Assessment_and_Mastery_full_depth.md
OK   3797 20_Educational_Infrastructure_full_depth.md
OK   4196 21_Experimentation_and_Curriculum_Evolution_full_depth.md
OK 149598 QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.md
OK 113492 MASTER_PLAN_ROADMAP-QAZ_CHARTER.md
OK   2331 CLEANUP_LOG_2026-10-01.md
OK  30086 QAZ_Mathematics_Reference.md      (newest of six generations)
OK   2061 QAZ_STUDIO_ARCHIVES_INTEGRATION.md
```

MD5 identity was confirmed against Drive for the pass-1 set
(`f823fd54…`, `b2a161f6…`, `3cd7d700…`, `4ed33381…`, `0c9774b8…`, `2d9aec69…`,
`ac7ad2db…`) and for Thomas Section 15 (`b1465619…`). Drive publishes no MD5 for
Workspace-native Docs, which were therefore not exported.

## 3. PDFs are readable — the earlier claim is withdrawn

`pdftotext` is absent, `pypdf` was not installed, but pip is reachable:

```
$ python -m pip install --target /tmp/pydeps pypdf
pypdf 6.21.3
```

All eight extracted, zero failures:

| PDF | Pages | Chars |
|---|---:|---:|
| `Complete_Compendium_All_CheatSheets.pdf` | 55 | 104,496 |
| `Ultimate_Learning_Compendium.pdf` | 76 | 140,891 |
| `…_EXPANDED_I-V.pdf` | 39 | 65,702 |
| `…_EXPANDED_I-V-1.pdf` | 41 | 68,441 |
| `…_EXPANDED_I-V-2.pdf` | 44 | 74,838 |
| `…_EXPANDED_I-V-3.pdf` | 44 | 74,838 |
| `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` | **905** | 2,147,976 |
| `Vera_Script_Workbook.pdf` | 216 | 94,583 |

Plus the two from pass 1: `Vera_Script_Workbook_REBUILT.pdf` (22 pp / 16,076) and
`Vera_Long_Horizon_Cognitive_Platform_Roadmap_v2.pdf` (23 pp / 45,571). Text is
saved beside each PDF as `.md` and ingested; the PDFs are kept in `intake/`.

## 4. Ingest, final

```
staging: 145 files, 44,049,521 bytes (MD5-deduplicated across all passes)
ingest : discovered 145 · created 18 · unchanged 127 · failed 0
         chunked_files 9 · records 883 → 901
```

Chunked bodies (from earlier passes) remain the compendiums — science v5/v6/v7
at 15/20/28 parts, the 905-page charter text at 18 parts, the Computing/IT node
specifications at 88 parts each.

Retrieval proof, naming the scoped sources:

```
query 'civics society global studies curriculum' -> 3 hits
    file:qaz_education/drive3_domains/13_Civics_Society_and_Global_Studies_full_depth.md
    file:qaz_education/drive2_curriculum/COMPENDIUM.md
    file:qaz_education/Project_QAZ_Science_Master_Compendium_All_Files_v2.md

query 'assessment mastery evidence portfolio' -> 3 hits
    file:qaz_education/StitchReaper_Technical_Education_Manual.md
    file:qaz_education/Project_QAZ_Literature_Writing_Master_Compendium_All_Files_v1.md
    file:qaz_education/Project_QAZ_Literature_Writing_Knowledge_Architecture_v1.md

query 'barebones linux build shell hardening' -> 3 hits
    file:qaz_education/QAZ_Programming_Unit_to_Domain_I_Crosswalk_v2_0.csv
    file:qaz_education/drive2_pdf_text/QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.md#part-0001-of-0018
    file:qaz_education/QAZ_Computing_IT_Domain_I_Deep_Expansion_v2_0.json#part-0020-of-0021
```

## 5. Gates

```
qaz_probe      exit 0   all checks passed          (records readable: 901)
qaz_academy    93 tests OK
mirror_check   exit 0   clean, 194 files identical
```

The runner restarted between the last commit and this one; the `/tmp` corpus
survived with 883 records and `/tmp/pydeps` still held pypdf 6.21.3, so no
re-ingest was needed. That is luck, not a guarantee — see §7.

## 6. What is still out, by name and reason

| Excluded | Count | Why |
|---|---:|---|
| Other five `QAZ_Mathematics_Reference.md` generations + 7 workbook-generator HTMLs | 12 | six generations of one reference; newest (30,086 B) taken as canonical, the rest are history. The canonical-source rule is now stated here, not deferred. |
| English visual-dictionary pilot (`english_first_visual_dictionary_offline_pilot_v1_7.*`) | 10 | a *language-learning* product (4.1 MB HTML, 951 KB JSON), not QAZ curriculum text |
| QAZ course snapshots (`QAZ_course_*` HTML ×5) + `00_SOURCE_CHARTER` (8) + `previous_versions` | 13+ | superseded snapshots; the charter markdown is taken instead |
| `03_qaz_archives_current` app source | 9 | `.ts/.tsx` + HTML explorer UI, not curriculum |
| `Vera files` bulk — scripts, `(2)` twins, `Vera stuff.zip` | ≥87 | personal script archive; the zip alone is 5.2 GB |
| Art plates (`Realm_Character_Art_Book…pdf` 94.9 MB, `Realm_ArtBook_Expanded…zip` 75.6 MB, `Vera_Bishop_Clean_Artbook_Pages.zip`, `StitchReaper_OS_concept_board.png`) | 4 | images, no text; two exceed the 64 MB discovery cap |
| `Succubus heart of dracula remoled.pdf`, `Baron Of Tempest Lore.pdf` | 2 | fiction/lore |
| GUI prototype (`main.py`, `brain.py`, `memory.py`, `personality*.py`, …) | 18 | second architecture, already judged; importing it would fork the agent |
| `Vera_Long_Horizon_Cognitive_Platform_Roadmap.pdf` | 1 | superseded by `_v2`, which is ingested |
| Workspace-native Google Docs (`Master Hierarchy v1`, 36 KB) | 2 | no `md5Checksum`; would need an export step |

No file is marked *failed*: every attempted fetch and extraction succeeded.

## 7. Does the local corpus now match Drive?

**For the QAZ education material: yes.** Every compendium generation, every
verification and starter pack, all 21 domain files, the Computing/IT build, the
charter (markdown and 905-page PDF text), the Thomas sections fetched, the
workbooks and cheat sheets are on disk, size-checked, deduplicated and ingested
into the `qaz-academy` scope (901 records, 145 staging files).

**For Drive as a whole: no.** The exclusions in §6 stand — they are other
products (a language pilot), application source, personal script archives, art,
fiction, and a superseded roadmap. Nothing in that list is QAZ curriculum text
that the syllabus would cite.

Two structural limits remain:

1. The corpus lives in `/tmp/qaz_codex_full`. It survived this restart, but it is
   not durable by design; `qaz_probe` re-ingests `qaz_academy/`, **not** `intake/`.
2. `pypdf` is a task-time tool in `/tmp/pydeps`, not a project dependency — the
   repo's "no new third-party dependencies" rule still holds.

## 8. Reproduce

```bash
python -m pip install --target /tmp/pydeps pypdf          # extraction only

python -m vera_bishop.tools.ingest qaz_academy --home /tmp/qaz_codex_full \
    --scope qaz-academy --chunk-over-cap --max-files 600 --max-total-bytes 20000000
python -m vera_bishop.tools.ingest intake/random_finds_2026-10-28/qaz_education \
    --home /tmp/qaz_codex_full --scope qaz-academy --chunk-over-cap \
    --max-files 400 --max-file-bytes 1000000 --max-total-bytes 90000000

python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full
python -m unittest discover -s qaz_academy/tests -t .
python -m vera_bishop.tools.mirror_check
```

`intake/` is ignored, so a fresh checkout must re-download from Drive first; the
MD5s in §2 are the identity check.
