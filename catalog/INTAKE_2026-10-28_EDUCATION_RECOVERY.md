# Intake — the education corpus we did not have, 2026-10-28

**Question asked:** "Is that it? I thought there was far more educational material
in the Random finds folder — maybe I did not upload all of them."

**Answer: the material was there and we did not have it.** The 2026-10-28 intake
note (`catalog/INTAKE_2026-10-28_RANDOM_FIND.md`) recorded 61 items in the Drive
folder but downloaded **10** of them, and §5 of that note explicitly says the QAZ
compendium family was *"not read in full"*. This note records the recovery: what
Drive holds, what was fetched, what was ingested, what is still out.

Everything below was measured in this workspace on 2026-10-28. Nothing is
asserted from memory.

---

## 1. Drive inventory, as read

* Folder: `Random find`, id `1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` (the second
  `Random find`, `1kMqmbqHxvZ22chqyjPjxco5Obnvxs1lY`, still lists no children —
  it is the trashed twin).
* A second folder, **`Vera files`**, id `1shRbmWQeLj_miYTUvBMnKJque-SLUP9z`,
  holds the Thomas Compendium section files, the cheat-sheet PDFs and
  `QAZ_v2_1_Computing_IT_Curriculum_Build.zip`. It was not in the last intake at
  all.
* Other education folders that exist and were **not** opened this pass:
  `20_QAZ_ACADEMY` (`1sb-sxxkvBUU0qUIdAdfbOprzNxYKGLLs`, contains
  `01_CURRICULUM` and `QAZ html project (incomplete)`), `QAZ Academy `
  (`122lV5ICWTErAVxL8ckRgofN48F1RQzKr`), `03_qaz_archives_current`,
  `Programming education stuff for html project`, `python html education packs`.

### The QAZ education family in `Random find`

| Item | Bytes | Had it? |
|---|---:|---|
| `Project_QAZ_Mathematics_Master_Compendium_All_Files_v1.md` | 249,857 | no |
| `Project_QAZ_Science_Master_Compendium_All_Files_v1.md` | 479,140 | no |
| `…Science…v2.md` | 564,782 | no |
| `…Science…v5.md` (inside the v6 pack) | 1,698,769 | no |
| `…Science…v6.md` | 2,360,288 | no |
| `…Science…v7.md` | 3,274,463 | no |
| `Project_QAZ_Literature_Writing_Master_Compendium_All_Files_v1.md` | 217,153 | no |
| `Project_QAZ_Science_Curriculum_Verification_Pack_v1.zip` | 178,213 | no |
| `…Verification_Pack_v5.zip` | 726,346 | no |
| `…Verification_Pack_v6.zip` | 985,320 | no |
| `Project_QAZ_Science_Architecture_Starter_Pack_v1.zip` | 146,414 | no |
| `Project_QAZ_Literature_Writing_Global_Methodology_Starter_Pack_v1.zip` | 99,976 | no |
| `QAZ_v2_1_Computing_IT_Curriculum_Build.zip` (in `Vera files`) | 1,331,512 | no |
| `StitchReaper_Technical_Education_Manual.docx` | 57,439 | no |
| `Complete_Compendium_All_CheatSheets.pdf` (in `Vera files`) | 165,858 | no |
| `Ultimate_Learning_Compendium*.pdf` ×5 (in `Vera files`) | 112–226 KB each | no |
| `Thomas_Compendium_Section_10/12/15_*.md` (in `Vera files`) | 18–28 KB each | no |
| `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` | 1,518,101 | no |

What the last pass **did** have locally: `Thomas_Compendium_Recovery_Pack.md`,
`MATHEMATICS_KNOWLEDGE_MODULE.md`, the two dialogue-system documents, the RPG
tutor zip (which embeds `Project_QAZ_Mathematics_Master_Compendium…v1.md` in its
`04_SOURCE_ARCHIVE/`), the Codex Mobius 0.3.0 zip, two workbooks, and
`personality_v5.py`.

So: **the single largest body of written curriculum in the folder — the science
compendium across five generations, plus the verification packs that map its
outcomes to concepts — was never on disk here.**

---

## 2. What was fetched, and how it was verified

Fifteen files were downloaded through the Drive integration's own download action
and written with `curl` to `intake/random_finds_2026-10-28/missing/` (ignored by
Git, like the rest of `intake/`).

Every local byte count matches the Drive `size` exactly. MD5 matches the Drive
`md5Checksum` for every file where the listing carried one:

```
f823fd54bb134b29d866efaae34b9292  Project_QAZ_Literature_Writing_Master_Compendium_All_Files_v1.md
b2a161f6401cee56131e5121e3ddf3e9  Project_QAZ_Mathematics_Master_Compendium_All_Files_v1.md
3cd7d7005089af7b4ed7d5b12864431b  Project_QAZ_Science_Master_Compendium_All_Files_v1.md
4ed333816c9d3df4ef2b7c5123f77732  Project_QAZ_Science_Master_Compendium_All_Files_v2.md
0c9774b87a6c345ebb6718d027c26f04  Project_QAZ_Science_Master_Compendium_All_Files_v6.md
2d9aec69b6d9933ed99492c1d6194bd1  Project_QAZ_Science_Master_Compendium_All_Files_v7.md
ac7ad2db934446300bdd546641a0fc6b  Project_QAZ_Science_Curriculum_Verification_Pack_v6.zip
```

`StitchReaper_Technical_Education_Manual.docx` has no extractor here, so it was
converted with the standard library only (`zipfile` → `word/document.xml` → tags
stripped): **54,301 bytes, 969 lines**, titled *"THE SOFTWARE ENGINEERING, GAME
DEVELOPMENT, IT, CYBERSECURITY, AND AI ROADMAP"*. That is the only conversion;
the PDFs were **not** parsed.

Shape of what arrived (headings / lines):

```
 256 headings   9682 lines  Science compendium v7
 229 headings   7936 lines  Science compendium v6
 150 headings   3692 lines  Science compendium v2
 170 headings   2850 lines  Mathematics compendium v1
  45 headings    998 lines  Literature & Writing compendium v1
```

---

## 3. What was ingested

A curated, de-duplicated staging folder
`intake/random_finds_2026-10-28/qaz_education/` was built: the ten recovered
documents plus every `.md/.txt/.json/.csv` inside the four extracted packs, with
identical bodies collapsed by MD5.

```
staged 104 new files, 0 already present, 40 duplicate(s) skipped
total bytes: 40,656,485

$ python -m vera_bishop.tools.ingest intake/random_finds_2026-10-28/qaz_education \
    --home /tmp/qaz_codex_full --scope qaz-academy --chunk-over-cap \
    --max-files 300 --max-file-bytes 1000000 --max-total-bytes 60000000
files_discovered 104 · created 104 · unchanged 0 · failed 0
chunked_files 8 · chunks_created 292
bytes_accepted 40,656,485 · bytes_stored 40,656,485
records_before 455 · records_after 843
```

The eight chunked files are the ones that matter for teaching:

```
Science compendium v5   1,698,769 B → 15 parts
Science compendium v6   2,360,288 B → 20 parts
Science compendium v7   3,274,463 B → 28 parts
Computing/IT Domain I     384,933 B (md) + 2,425,983 B (json) → 21 parts
Computing/IT node specs  10,472,039 B → 88 parts
Computing/IT topics      10,459,205 B → 88 parts
Topic candidates v2.0     2,152,786 B → 18 parts
Lesson blueprints         1,567,297 B → 14 parts
```

### Proof that a compendium is now citable, not merely downloaded

```
records in scope: 843
  Project_QAZ_Science_Master_Compendium_All_Files_v7.md: 28 record(s)
     source file:qaz_education/Project_QAZ_Science_Master_Compendium_All_Files_v7.md#part-0001-of-0028
     chars 0..120000  kind source
  Project_QAZ_Mathematics_Master_Compendium_All_Files_v1.md: 1 record(s)
  QAZ_Computing_IT_Curriculum_Build_v2_1.md: 1 record(s)
  StitchReaper_Technical_Education_Manual.md: 1 record(s)

search "photosynthesis curriculum" -> 3 hit(s)
    file:qaz_education/Project_QAZ_Science_Master_Compendium_All_Files_v6.md#part-0009-of-0020
    file:qaz_education/Project_QAZ_Science_Master_Compendium_All_Files_v5.md#part-0009-of-0015
    file:qaz_education/Project_QAZ_Science_Master_Compendium_All_Files_v7.md#part-0009-of-0028
```

---

## 4. What is still **not** in the repo or the corpus

| Item | Why |
|---|---|
| `Realm_Character_Art_Book_25pct_Upscaled.pdf` (94.9 MB), `Realm_ArtBook_Expanded_25pct_Masters.zip` (75.6 MB), `Vera_Bishop_Clean_Artbook_Pages.zip` (3.4 MB) | art plates; no text to ingest, and the two large ones exceed the discovery cap |
| `Complete_Compendium_All_CheatSheets.pdf`, `Ultimate_Learning_Compendium*.pdf` ×5, `QAZ_CHARTER…pdf`, `Vera_Script_Workbook.pdf` | PDFs — **no PDF extractor in this environment**; downloading them would store bytes nobody can read yet |
| `Thomas_Compendium_Section_15_*.md`, `Section_10`, `Section_12` | sections 10 and 12 were fetched; 15 was not (same folder, one more download) |
| GUI prototype (`main.py`, `brain.py`, `memory.py`, `personality.py`, …) | deliberately not imported — it is a second architecture, already judged in the previous intake |
| `Succubus heart of dracula remoled.pdf`, `Baron Of Tempest Lore.pdf` | fiction/lore, not curriculum |
| `20_QAZ_ACADEMY/01_CURRICULUM`, `QAZ Academy `, `QAZ html project (incomplete)` | folders identified, **not yet opened**; the last one holds `COMPENDIUM.md` ×6 and `QAZ_Academy_Compendium_v0.1.html` |

Two limits worth stating plainly:

1. The corpus lives in `/tmp/qaz_codex_full`. It is **not durable**; a runner
   restart loses it and the sources must be re-ingested from `intake/`, which is
   itself Git-ignored. `qaz_probe` re-ingests `qaz_academy/` automatically, but it
   does not re-ingest `qaz_education/`.
2. The syllabus (`qaz_academy/data/syllabus.json`) still cites only
   `file:qaz_academy/lessons/…`. Mapping 360 lessons onto compendium sections is a
   real design step — the verification packs contain the outcome→concept
   crosswalks that would justify it — and was **not** invented here.

---

## 5. Reproduce

```bash
# what Drive holds (integration)
#   GOOGLEDRIVE_FIND_FILE folder_id=1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF
#   GOOGLEDRIVE_FIND_FILE folder_id=1shRbmWQeLj_miYTUvBMnKJque-SLUP9z

# rebuild the corpus from the repo + the recovered intake
python -m vera_bishop.tools.ingest qaz_academy --home /tmp/qaz_codex_full \
    --scope qaz-academy --chunk-over-cap --max-files 600 --max-total-bytes 20000000
python -m vera_bishop.tools.ingest intake/random_finds_2026-10-28/qaz_education \
    --home /tmp/qaz_codex_full --scope qaz-academy --chunk-over-cap \
    --max-files 300 --max-file-bytes 1000000 --max-total-bytes 60000000
python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full
```

`intake/` is ignored, so a fresh checkout must re-download from Drive first. The
MD5s in §2 are the identity check.
