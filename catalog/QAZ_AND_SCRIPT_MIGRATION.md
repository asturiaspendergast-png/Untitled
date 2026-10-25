# QAZ + script migration ledger

**2026-10-25 · pass 1 of the QAZ rectification, and the script-placement pass for both personas**

Companion to [VERA_BISHOP_CONSOLIDATION.md](VERA_BISHOP_CONSOLIDATION.md). Vera's owned material is
that document's subject; this one covers QAZ and the scripts that belong to either.

Rules applied, exactly as set:

1. QAZ may live in any directory **except the Drive root**.
2. Placement is decided from the catalog plus the script's own context — never from its filename.
3. Identical content (hash-proven) goes to quarantine; it is not deleted.
4. Deletion needs a proven successor or proof that nothing references the file.
5. Duplicate folders collapse to one canonical copy only where the duplication is proven.
6. Any script I change is labelled as an updated version; vendored code is untouched.

---

## 1. QAZ inventory — every artifact, by location

No QAZ artifact is at the Drive root. Root holds six entries
(`00_MASTER_CATALOG`, `Base`, `Kat`, `NOTION CONTENT`, `STITCHREAPER OS HIERARCHY`, and the
Tennessee legal Doc); none of them is QAZ.

### 1.1 The canonical home — `StitchReaperguildOS/20_QAZ_ACADEMY` (`1sb-sxxkvBUU0qUIdAdfbOprzNxYKGLLs`)

Now eight children, all direct, nothing nested through a wrapper:

| Entry | ID | What it is |
|---|---|---|
| `01_CURRICULUM` | `1jfeAWDrhUtChrTDMV_VrW8MFM8jWRkWb` | `QAZ_PERSONA_PRODUCT_BOUNDARIES.md` (2,832 B) |
| `02_ASSESSMENTS` | `1eEvlTATGVfZt_uWDT-sHp34j5BfTrf0C` | empty by design |
| `03_MATHEMATICS_ENGINE` | `1tOI1MrQn7yuZ9Hp6cJ5Lr7Dhs0eeoZol` | workbook generator + the 11-byte broken `v2_with_domain_descriptions.html` |
| `04_LANGUAGES` | `1-p-IZojOtZF384-UqGenLCG-IQKDf4w5` | `Languages/` — dictionary pilot v1.7, 9 files |
| `05_PROGRAMMING` | `1M-dqh7Nnljpuu6qGAf-26qa3ZFVeozGM` | `QAZ_3.0_MASTER_PLAN.md` (50,302 B), `QAZ_3.0_MASTER_ROADMAP.md` (5,186 B), `QAZ_course_checkpoint_unit00-05full_06-22outline.html` (113,874 B), `previous_versions/` (5 HTML course snapshots, 11,865–79,222 B) |
| `06_REVIEW_REQUIRED` | `15SaaKU2jdAyLtPp4TKgifzOtiwKKf5Nh` | review queue |
| `QAZ html project (incomplete)` | `1Afmm7Oljn3B4rPPaNwhIjSvfmlYCu4IG` | `QAZ_Academy_Compendium_v0.1.html` (29,756 B), `QAZ_HTML_HANDOVER.md` (3,638 B), `QAZ_Studio_Archives_Master_Hierarchy_v1_Explorer_EXPANDED.html` (44,129 B), `Mathematics/` (`QAZ_Mathematics_Reference.md` ×6, `QAZ_Academy_Math_Placement_and_Workbook.html` 47,173 B) |
| `Reference materials and log records` | `1Fag5YMZk-UEpl8yiNfm1S4XTbVWfyn87` | `REFERENCE_INDEX.md` (3,209 B) |

### 1.2 QAZ material that lives elsewhere, and why

| Path | ID | Lineage |
|---|---|---|
| `STITCHREAPER OS HIERARCHY/MASTER_INDEX.md` | `1MV3We6Jnktsf_ah97JgmQF5b6YAyf_1i` | the living index; references QAZ, is not QAZ |
| `Kat/KAT_ADDENDUM_4_QAZ_CURRICULUM_DUPLICATION_AND_MISPLACEMENT.md` | `1Q2MeN1JrRZR-OnwJKX-c-YDBCIZU47Yo` | Kat meta-catalog addendum (5,618 B) |
| `17_DOCUMENTATION/Catalogs and index and md files/KAT_ADDENDUM_2_QAZ_VERA_CHARTER_READ.md` | `1D0PI2V4QAiTcGYRAEhjX6SPKbZOeiZq_` | charter-read record (6,170 B) |
| `NOTION CONTENT/001_A1_bishop-project-qaz.md` | `1LZlJNusHW8fTe6rIE-wD7w1JAZH0s42j` | Notion QAZ hub, lifted to Drive (19,037 B) |
| `NOTION CONTENT/003_A1_qaz-reference-state-projection-implementation-v1.md` | `1n6eFrL_ZjrOv5CiDofAqGXxpusS3y6Uu` | Notion spec page (3,846 B) |
| `NOTION CONTENT/017_A1_qaz-assessment-catalog-pilot-v1.md` | `1jVtnGqJR_cGWN_Z58cqYXz6HtlfloAut` | Notion spec page (3,572 B) |
| `NOTION CONTENT/018_A1_qaz-method-catalog-pilot-v1.md` | `10NMGAJt0CSXUWOPjnugbMlyEPcOk2bjm` | Notion spec page (3,742 B) |
| `VBStruct/Shell/StitchReaperOS_dev/GROK log/QAZ_CHARTER_AND_VERA_RECONCILIATION_FINDINGS.md` | `1ODNihN8KIsBX9HAXUlJ3cDOdz49hwOxJ` | 9,739 B |
| same name, second copy | `1QbdeQjWJsn7U-2vXL16rEap4mypQm36p` | 9,674 B — **different size, so not a duplicate** |
| `VBStruct/Shell/StitchReaperOS_dev/03_qaz_archives_current/` | `1O3xGlLbMQVJiJI7XW4_z8OzudSVgb-41` | QAZ Studio Archives UI: `QAZ_Studio_Archives.html` 20,182 · `_copy2.html` 20,186 · `QAZ_STUDIO_ARCHIVES_INTEGRATION.md` 2,061 · `StitchReaperOS_qaz_archives.tsx` 11,389 · `HierarchyApp_qaz.tsx` 7,925 · `qazLore.ts` 2,587 · `palace_with_qaz.ts` 3,713 · `shell_with_qaz_archives.ts` 18,637 · `vfs_with_qaz_archives.ts` 9,741 |
| `00_SOURCE_CHARTER/` + its `duplicates_superseded/` | `1PeGHtxQEUi3mgJzp2bG7smBw_lrCFMP2`, `13zrNCzv1bUUTL_L_cy6VkcULID0Wmz4Q` | the QAZ charter: `.md` 149,598 B, `.pdf` 1,518,101 B, `.zip` 3,689,917 B, plus the `MASTER_PLAN_ROADMAP-QAZ_CHARTER` set (`md` 113,492 ×3, `pdf` 168,961 ×4, `zip` 256,919 ×2) |
| `USERS/QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE-2.pdf` / `-1.zip` | `1xtyl9OOequmAbav-bt6FTta3AeH3RVGt`, `1Dr_TLJn1H7Ex-D19-ruXRwBWsb3gq2-q` | same sizes as the charter copies — unhashed |
| `19_LEGACY_AND_ARCHIVE/QAZ folder` | `11_xO6R9G9c_XOfEO6Hgm4dokeVIp7l5t` | retired source-charter folder, **listed empty this pass** |
| `19_LEGACY_AND_ARCHIVE/QAZ` | `1tEeEeyEEquNE1Y1bz8ZMrGf9LU48obiN` | the wrapper this pass emptied and retired |
| `19_LEGACY_AND_ARCHIVE/QAZ Academy ` (trailing space) | `122lV5ICWTErAVxL8ckRgofN48F1RQzKr` | the inner wrapper this pass emptied and retired |

Two artifacts whose duplication was claimed elsewhere are **not** confirmed here:
`KAT_ADDENDUM_4_…` (gap register D6 says two files share this name; the live search returns one, so
the second is presumably trashed) and the same-size charter PDF/ZIP sets (never hashed).

---

## 2. The collapse: three nested names became one

Before this pass the canonical home held a single child, `QAZ`, which held `QAZ Academy `, which
held the six layers. Reading `20_QAZ_ACADEMY` told you nothing; you had to descend three levels to
find the academy.

```
before                                    after
20_QAZ_ACADEMY/                           20_QAZ_ACADEMY/
└── QAZ/                                  ├── 01_CURRICULUM/
    ├── QAZ Academy /                     ├── 02_ASSESSMENTS/
    │   ├── 01_CURRICULUM/                ├── 03_MATHEMATICS_ENGINE/
    │   ├── 02_ASSESSMENTS/               ├── 04_LANGUAGES/
    │   ├── 03_MATHEMATICS_ENGINE/        ├── 05_PROGRAMMING/
    │   ├── 04_LANGUAGES/                 ├── 06_REVIEW_REQUIRED/
    │   ├── 05_PROGRAMMING/               ├── QAZ html project (incomplete)/
    │   └── 06_REVIEW_REQUIRED/           └── Reference materials and log records/
    ├── QAZ html project (incomplete)/
    └── Reference materials and log records/
```

Ten parent-changes, each confirmed by its response: eight lifted into `20_QAZ_ACADEMY`, then the two
now-empty wrappers moved to `19_LEGACY_AND_ARCHIVE` (`1uAJlM4HYKaCx1tX21zLQA4lSKxfdGz8t`) beside the
already-retired empty `QAZ folder`. Emptiness was checked before the second move (`QAZ` listed no
children), and `20_QAZ_ACADEMY` re-listed afterwards with exactly eight children.

This is a rename of nothing and a deletion of nothing: the wrappers still exist, empty, in the legacy
layer, and the six layers are the same objects at the same IDs.

---

## 3. Script migration — repository side

The repo's live paths were **empty shells**: `qaz_academy/` and `vera_bishop/` contained no files at
all, and `scripts/` held only the two catalog tools. Every QAZ and Vera source file existed only
inside the `v5.2.0/` release directory. That is the misplacement, and it is why the scripts could not
run: `scripts/build_qaz_data.py` resolves `ROOT = parents[1]` and writes to `ROOT/qaz_academy/data`,
a directory that did not exist at the root.

Migrated, byte-for-byte, into the live tree:

| Source (release) | Destination (working) | Files |
|---|---|---|
| `v5.2.0/qaz_academy/` | `qaz_academy/` | 395 |
| `v5.2.0/vera_bishop/` | `vera_bishop/` | 81 |
| `v5.2.0/scripts/qaz_{common,languages,mathematics,programming,science,packgen}.py` | `scripts/` | 6 |
| `v5.2.0/scripts/build_qaz_data.py`, `write_deep_lessons.py` | `scripts/` | 2 |

`diff -rq` against the release is empty for both packages, so nothing was edited in transit and no
"updated version" label is owed. The rule this establishes, and which supersedes the phrasing in the
Vera document: **the root is the working copy; `v5.2.0/` is the frozen release it was cut from;
`v0.4.0/` is the older release.** Snapshots are never edited.

### Proof it runs

```
$ python3 -m qaz_academy stats
QAZ Academy 5.2.0  (2026-10-25)
4 tracks · 120 modules · 360 lessons · 357.8 learner hours
360 full QAZ-standard lesson packs · 47 sources · 36 language-art cards

$ python3 -m qaz_academy validate
0 error(s), 0 warning(s)
```

Vera, from the same root: `test_laws`, `test_mobius`, `test_senses`, `test_avatar`,
`test_godot_scene`, `test_godot_bridge` — **6/6 pass**. `test_loop` is unchanged and still cannot
finish inside the command budget; that is the SQLite commit cost measured in the Vera ledger, not a
regression from this move.

---

## 4. Quarantine — with hash proof

Three copies of `Vera_Forge_0.3_Additional_Upgrade_Recommendations.md` sat in
`19_LEGACY_AND_ARCHIVE/QUARANTINE`, all reported at 17,202 B. Downloaded and hashed:

```
e42ee8b68dd99a7445bd1efc5936b0105c4e1cfc1afe690b0662c5e7d439145c  (3 of 3 files)
```

Identical, not merely the same size. Action: the base-name copy stays where it was, and the two
suffixed copies moved to `QUARANTINE/duplicates_superseded` (`1wBY-ZiBm_BTxngZjfKhmDtW1eafN-phi`),
a folder created for exactly this purpose. Nothing deleted; the proof is the hash, recorded here.

**A trap worth recording.** The first attempt re-used one signed URL for all three files and got two
2,478-byte error documents that hashed differently. Size alone would have "proved" they were
different files. Each download needs its own signature; that is why the hash came from a second,
per-URL fetch.

---

## 5. Deletions

**None.** No file in this pass met the deletion bar. To delete, a file needs either an identified
successor or proof that nothing references it; marking something "legacy" is neither. The 2023
scaffold, the older core engine and the duplicated charters all remain, where they were, renamed
nothing.

---

## 6. Duplicates recorded but not collapsed

| Group | Evidence | Why no action |
|---|---|---|
| `QAZ_Mathematics_Reference.md` ×6 | 30,086 / 24,545 / 21,094 / 17,920 / 14,251 / 10,532 B | **six different sizes — six revisions, not duplicates.** Collapsing them would destroy history |
| `QAZ_CHARTER_MASTER_ARCHIVE_*` PDF/ZIP | PDF 1,518,101 B in ≥4 places; ZIP 3,689,917 B in ≥3 | size-equal, **not hashed**; a hash pass is owed before any collapse |
| `MASTER_PLAN_ROADMAP-QAZ_CHARTER` set | md 113,492 ×3, pdf 168,961 ×4, zip 256,919 ×2 | same: size-equal, unhashed |
| `KAT_ADDENDUM_4_…` | register D6 claims two; search returns one live | cannot compare a file I cannot see |
| `VBStruct` environment sets | two parallel `Developer/Python/Shell/Sandbox` sets | contents unopened; R-01 decision is the owner's |
| `BOOKS_AND_NOVELS` internals | `Discoveries_Log.md` ×5, `01_Titles/` ×2, `N_QUARANTINE/` ×2 | books are out of scope by instruction |

---

## 7. Open placement questions

1. **`.qaz_import/`** holds `QAZ_3.0_MASTER_PLAN.md` and `QAZ_3.0_MASTER_ROADMAP.md` as import
   staging. No catalog rule says where they belong after import; left in place.
2. **`vera_src/advanced/`** holds two unmerged prototypes (`VBstarter/vera_future_skeleton`,
   `VP mass/vera`). They are neither the canonical tree nor Drive material; left in place.
3. **The four loose VP scripts in `VBProject` root** (`personality_v5 (1).py`, `observation.py`,
   `test_observation.py`, `brain_v5_integration_example.py`) are already represented in the Drive
   build per `Vera_README.md`, but their originals were never hashed against it. Quarantine is owed
   after a hash pass, not before.
4. **`03_LEGACY_UNVERIFIED`** — 33 folders still awaiting folder-by-folder classification (D5).
5. **`VBStruct/Shell/StitchReaperOS_dev/`** holds QAZ Studio Archives UI *and* the Grok log. It is
   the only QAZ code outside `20_QAZ_ACADEMY`; whether it should stay in the VBStruct shell is the
   owner's call, not a placement I can justify from the catalog.

---

## 8. Records updated

- `00_MASTER_INDEX.md` §6 and §7 — QAZ's real shape (eight direct children), the restored working
  copy, the script home.
- `areas.json` — `05_qaz_academy` child list, status and next action.
- `catalog/metadata/05_qaz_academy/metadata.md` — the same, plus the removed "nothing was moved" line.
- `VERA_BISHOP_CONSOLIDATION.md` §2 — canonical now means the root working copy.

Verified at the end of the pass: `20_QAZ_ACADEMY` = 8 children; `QAZ` and `QAZ Academy ` = 0 children
and present in `19_LEGACY_AND_ARCHIVE`; Drive root = 6 entries, none QAZ; `qaz_academy validate`
0 errors; Vera 6/6 quick modules; Git tree clean after commit.
