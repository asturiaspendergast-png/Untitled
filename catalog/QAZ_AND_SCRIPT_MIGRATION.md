# QAZ + script migration ledger

**2026-10-25 · pass 1 of the QAZ rectification, the script-placement pass for both personas, and pass 2 — the duplicate audit closed by per-file hash**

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
| `VBStruct/Shell/GROK log/QAZ_CHARTER_AND_VERA_RECONCILIATION_FINDINGS.md` | `1ODNihN8KIsBX9HAXUlJ3cDOdz49hwOxJ` | 9,739 B |
| same name, second copy | `1QbdeQjWJsn7U-2vXL16rEap4mypQm36p` | 9,674 B — **different size, so not a duplicate** |
| `VBStruct/Shell/StitchReaperOS_dev/03_qaz_archives_current/` | `1O3xGlLbMQVJiJI7XW4_z8OzudSVgb-41` | QAZ Studio Archives UI: `QAZ_Studio_Archives.html` 20,182 · `_copy2.html` 20,186 · `QAZ_STUDIO_ARCHIVES_INTEGRATION.md` 2,061 · `StitchReaperOS_qaz_archives.tsx` 11,389 · `HierarchyApp_qaz.tsx` 7,925 · `qazLore.ts` 2,587 · `palace_with_qaz.ts` 3,713 · `shell_with_qaz_archives.ts` 18,637 · `vfs_with_qaz_archives.ts` 9,741 |
| `00_SOURCE_CHARTER/` + its `duplicates_superseded/` | `1PeGHtxQEUi3mgJzp2bG7smBw_lrCFMP2`, `13zrNCzv1bUUTL_L_cy6VkcULID0Wmz4Q` | the QAZ charter: `.md` 149,598 B, `.pdf` 1,518,101 B, `.zip` 3,689,917 B, and — after this pass — one canonical copy of the `MASTER_PLAN_ROADMAP-QAZ_CHARTER` triad (`md` 113,492 · `pdf` 168,961 · `zip` 256,919), the other copies staying in `duplicates_superseded` |
| `19_LEGACY_AND_ARCHIVE/QUARANTINE/USERS/` | `1QY84gAmshbC8TJSHWcZl8p8FbtR5x82j` | held two `QAZ_CHARTER…-2.pdf` and two `…-1.zip`, all hash-identical to the canonical pair (md5 `27dd8c22…` / `6663b13e…`); moved to `QUARANTINE/duplicates_superseded` this pass |
| `19_LEGACY_AND_ARCHIVE/QAZ folder` | `11_xO6R9G9c_XOfEO6Hgm4dokeVIp7l5t` | retired source-charter folder, **listed empty this pass** |
| `19_LEGACY_AND_ARCHIVE/QAZ` | `1tEeEeyEEquNE1Y1bz8ZMrGf9LU48obiN` | the wrapper this pass emptied and retired |
| `19_LEGACY_AND_ARCHIVE/QAZ Academy ` (trailing space) | `122lV5ICWTErAVxL8ckRgofN48F1RQzKr` | the inner wrapper this pass emptied and retired |

Two duplication claims from the gap register were checked and are now settled: `KAT_ADDENDUM_4_…`
(D6 said two files share the name; only one does — the other is a different document,
`KAT_ADDENDUM_4_DEEPER_VERA_SWEEP.md`), and the charter PDF/ZIP sets, which were hashed this pass
and are byte-identical per format (see §5).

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

## 4. Quarantine — hash proof, not eyeballing

Every group below is settled by content, never by size or name.

* Drive returns an `md5Checksum` **per file**. That is a hash of that file's bytes computed by Drive,
  so every file in every group carries its own recorded hash before anything is downloaded.
* **Every file in every file-level group was then downloaded on its own signed URL and hashed
  locally** — 40 files fetched, 40 digital fingerprints. A signed URL is single-use here: each fetch
  minted a fresh link for one file id, and the local md5 of the received bytes was compared to
  Drive's md5 for that same id. **40/40 matched**, so every sha256 in §5.2 is computed from bytes
  whose identity is confirmed twice, once by Drive and once locally.
* The two KAT addenda (G4) were not fetched: they carry different names, different sizes and
  different Drive md5s, which is already a proof of distinctness, and the pair is not a duplicate
  group at all (§5.6).

The per-URL rule exists because of the earlier trap: one reused signed URL returned two 2,478-byte
error documents that hashed *differently*. Size alone would have "proved" two files were distinct;
reusing a link would have "proved" two files were identical. Neither happened here: 40 fetches, 40
links, 40 distinct ids.

---

## 5. Duplicate groups — resolved

Verdicts use the owner's rule literally: byte-identical → one canonical kept, surplus into
quarantine; different hashes → all kept as distinct revisions; deletion only with stated
obsolescence proof.

### 5.1 Verdict table

`B` = bytes. Every row is closed: nothing here is "recorded but not collapsed" any more.

| Group | Files | Hash (md5 / sha256) | Verdict | Destination |
|---|---|---|---|---|
| **C1** `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` | 5 · 1,518,101 B each | `27dd8c22…` / `97060e04…` — all 5 | **byte-identical** — 1 canonical kept, 4 surplus quarantined | `QUARANTINE/duplicates_superseded` (`1wBY-ZiBm…`); 2 of the 4 sit in `00_SOURCE_CHARTER/duplicates_superseded` |
| **C2** `…VERA_UPDATE_UPGRADE.zip` | 4 · 3,689,917 B each | `6663b13e…` / `91d59402…` — all 4 | **byte-identical** — 1 canonical kept, 3 surplus quarantined | same two quarantine folders |
| **C3** `…VERA_UPDATE_UPGRADE.md` | 1 · 149,598 B | `9f338d80…` / `6917abe2…` | **single copy** — no group | `00_SOURCE_CHARTER`, unchanged |
| **R1** `MASTER_PLAN_ROADMAP-QAZ_CHARTER.md` | 3 · 113,492 B each | `022ab9bb…` / `93d389a9…` — all 3 | **byte-identical** — 1 promoted to canonical, 2 stay quarantined | `00_SOURCE_CHARTER` canonical; `duplicates_superseded` |
| **R2** `MASTER_PLAN_ROADMAP-QAZ_CHARTER.pdf` | 4 · 168,961 B each | `3da3cdfb…` / `55164081…` — all 4 | **byte-identical** — 1 promoted, 3 stay quarantined | same |
| **R3** `MASTER_PLAN_ROADMAP-QAZ_CHARTER.zip` | 2 · 256,919 B each | `e5054324…` / `07549517…` — both | **byte-identical** — 1 promoted, 1 stays quarantined | same |
| **V1** `personality_v5` / `personality_v5 (1)` | 3 · 26,989 B each | `2ebb7e24…` / `9756dca4…` — all 3 | **byte-identical** — `VBProject` copy canonical, 2 quarantined | `QUARANTINE/duplicates_superseded` |
| **V2** `observation.py` | 2 · 10,887 B each | `548d18a8…` / `62ea45b0…` — both | **byte-identical** — `VBProject` canonical, 1 quarantined | same |
| **V3** `test_observation.py` | 2 · 4,515 B each | `912ac52c…` / `599ba853…` — both | **byte-identical** — `VBProject` canonical, 1 quarantined | same |
| **V4** `brain_v5_integration_example.py` | 2 · 1,807 B each | `4f47eb89…` / `380d6ef2…` — both | **byte-identical** — `VBProject` canonical, 1 quarantined | same |
| **M1** `QAZ_Mathematics_Reference.md` | 6 · 10,532–30,086 B | six distinct md5 **and** sha256 | **distinct revisions — all 6 kept**, history preserved | `QAZ html project (incomplete)/Mathematics`, untouched |
| **G4** `KAT_ADDENDUM_4_*` | 2 · 5,618 B + 5,134 B | `679576de…` vs `b5357600…` | **not a duplicate pair** — two differently named, differently sized documents; D6's "two files share the name" was wrong | `Kat/`, untouched |
| **G5** `QAZ_CHARTER_AND_VERA_RECONCILIATION_FINDINGS.md` | 2 · 9,739 B + 9,674 B | `661992a6…` vs `bd7fabbd…` | **distinct revisions — both kept**, 65 bytes apart in size and different in hash | `VBStruct/Shell/GROK log/`, untouched |
| **T1** `file_learner.py` / `Vera_file_learner.py` | 2 · 3,126 B each | `b961aabe…` / `6431391a…` — both | **byte-identical twins, both kept** — no importer of either name found in the package (§5.4) | `Base/01_core_engine/core`, untouched |
| **T2** `tokenizer.py` / `Vera_tokenizer.py` | 2 · 2,319 B each | `a0ee3c88…` / `84823b2f…` — both | **byte-identical twins, both kept** — each name is imported by a different module in the same package (§5.4) | same, untouched |
| **S1** `VBStruct` environment trees | 2 trees × 6 identical folder names | tree A: 0 files at any level; tree B: 4 files + 5 nested folders at the levels read | **not identical** — `diff` shows no common file path; nothing to collapse | `VBStruct/`, untouched (§5.5) |

**Counts for the whole mission.** Quarantined: **9 files** (4 charter, 5 Vera modules) — all nine were
moved in the pass this ledger opened, and this pass proves each one byte-for-byte against its
canonical twin. Promoted out of quarantine back to a canonical folder: **3 files** (the roadmap
triad). Deleted: **0**. Moved by this pass: **0** — the moves were already correct, so this pass
added proof, not motion.

Eighteen duplicate copies now sit in quarantine folders, not nine: the other nine (3 charter + 6
roadmap) were already inside `00_SOURCE_CHARTER/duplicates_superseded` before this mission and were
never moved. So the split is 9 in `QUARANTINE/duplicates_superseded` (4 charter + 5 Vera) and 9 in
`00_SOURCE_CHARTER/duplicates_superseded` (3 charter + 6 roadmap), against 10 canonical files
(6 charter-archive formats + 4 Vera modules). 28 files accounted for, 0 deleted.

### 5.2 Per-file record

`B` = bytes. “verified” means that file's own signed URL was fetched and the local md5 of the
received bytes equalled Drive's md5 for that file id. Every file below except the two KAT addenda
was verified that way.

**Charter archive** — canonical folder `00_SOURCE_CHARTER` (`1PeGHtxQ…`), quarantine
`00_SOURCE_CHARTER/duplicates_superseded` (`13zrNCzv…`), quarantine
`QUARANTINE/duplicates_superseded` (`1wBY-ZiBm…`).

| File | Path · id · B | md5 | sha256 | moved |
|---|---|---|---|---|
| `.pdf` | `00_SOURCE_CHARTER/…UPGRADE.pdf` · `10YmjsSAGEoa-59qjd1KJ2jvQNfBrBdRa` · 1,518,101 | `27dd8c22363f248251b17c30050ca5c5` | `97060e04cad3ba0389bc2b05d64e0494545739bd18d7103f9fada733976c9025` (verified) | no |
| `-1.pdf` | `00_SOURCE_CHARTER/duplicates_superseded/…-1.pdf` · `1-0LHlCF6h0r9UgCbSArilglW3Tb434jv` · 1,518,101 | same | same (verified) | no |
| `-2.pdf` | `00_SOURCE_CHARTER/duplicates_superseded/…-2.pdf` · `1Ft49bD78MkVoqw3jg_6J-mdvsgApBjl7` · 1,518,101 | same | same (verified) | no |
| `-2.pdf` | `QUARANTINE/duplicates_superseded/…-2.pdf` · `1xtyl9OOequmAbav-bt6FTta3AeH3RVGt` · 1,518,101 | same | same (verified) | **→ quarantine** |
| `-2.pdf` | `QUARANTINE/duplicates_superseded/…-2.pdf` · `127pm2F7JEp4FYrgD9TnVbj8oEte8Ofc6` · 1,518,101 | same | same (verified) | **→ quarantine** |
| `.zip` | `00_SOURCE_CHARTER/…UPGRADE.zip` · `1HatghpCBwnXaRZ3YLaCXNYlOFyodSg5C` · 3,689,917 | `6663b13e6687ade6c7398c65ec40f937` | `91d594027967b3d4db6333f26fc57e002be3ac2ddc0fae7af7cd048feba35626` (verified) | no |
| `-1.zip` | `00_SOURCE_CHARTER/duplicates_superseded/…-1.zip` · `1q3zV8pN_5RQwbsz63ZUo7Ikjkfn4lweh` · 3,689,917 | same | same (verified) | no |
| `-1.zip` | `QUARANTINE/duplicates_superseded/…-1.zip` · `1Dr_TLJn1H7Ex-D19-ruXRwBWsb3gq2-q` · 3,689,917 | same | same (verified) | **→ quarantine** |
| `-1.zip` | `QUARANTINE/duplicates_superseded/…-1.zip` · `1Ptl0Chcph0AgpO1K6B9oqlCtlGhkal3X` · 3,689,917 | same | same (verified) | **→ quarantine** |
| `.md` | `00_SOURCE_CHARTER/…UPGRADE.md` · `1k9BCwQSjQmKeCoTF4SDscC-T7OSRoEHU` · 149,598 | `9f338d805850ad1729c1903e8d8d412f` | `6917abe2c7864f7bf97641a677c0e151dba9bdc12b2da3e07d4ec0d980ad909a` (verified) | no |

**Roadmap triad** — canonical folder `00_SOURCE_CHARTER`, quarantine
`00_SOURCE_CHARTER/duplicates_superseded`.

| File | Path · id · B | md5 | sha256 | moved |
|---|---|---|---|---|
| `.md` | `00_SOURCE_CHARTER/MASTER_PLAN_ROADMAP-QAZ_CHARTER.md` · `1xy35vLxSpiXL9UF1OyBQvdMOYWi3GwXk` · 113,492 | `022ab9bb30df1a52f6117ba46a6dda44` | `93d389a94dd96c984a82bf91a2024d157b44275b6a3af16790a39a85a9bed637` (verified) | **→ canonical** |
| `-1.md` | `…/duplicates_superseded/…-1.md` · `1NNPNv1kjMsA9zlbKHcyoEghtnlQhhkkw` · 113,492 | same | same (verified) | no |
| `(1).md` | `…/duplicates_superseded/… (1).md` · `1WIirNst91npmkxNz5UXdxeiUa7gxcVag` · 113,492 | same | same (verified) | no |
| `.pdf` | `00_SOURCE_CHARTER/MASTER_PLAN_ROADMAP-QAZ_CHARTER.pdf` · `10h4qgY4NstHYJPR7p_BjzTeGl8k-0u1f` · 168,961 | `3da3cdfb63d4d998cbbdb2299bf97edf` | `55164081e1603c90051b4f0b7113055a9f5ab494efd97d2231773ae2864a277a` (verified) | **→ canonical** |
| `-1.pdf` | `…/duplicates_superseded/…-1.pdf` · `1Q4Fz7ORWgGW7HImn0Dm3WaYHOwYBsO7t` · 168,961 | same | same (verified) | no |
| `(1).pdf` | `…/duplicates_superseded/… (1).pdf` · `1k-wOlU8pKqMMQ1r7ahnZLaUf1y6RNbSf` · 168,961 | same | same (verified) | no |
| `-2.pdf` | `…/duplicates_superseded/…-2.pdf` · `1qopI1mGFGG5C1PHlNxyJtn2NuBG94n3F` · 168,961 | same | same (verified) | no |
| `.zip` | `00_SOURCE_CHARTER/MASTER_PLAN_ROADMAP-QAZ_CHARTER.zip` · `1y8jNU3oHb-zaFBxdO42rzfduc-kb_e7c` · 256,919 | `e505432485e568997799552edb5f0db7` | `07549517b9c42864bb9d01924e24e8e97ad7f98091abe0850bf232f0225939fb` (verified) | **→ canonical** |
| `-1.zip` | `…/duplicates_superseded/…-1.zip` · `1ixfQVGOnlv4kph0mjWaKKNAg0WvFSWoB` · 256,919 | same | same (verified) | no |

**Vera modules** — canonical `VBProject` (`1PxxvYeb…`); the duplicates were in
`BOOKS_AND_NOVELS/Possible books a thesis materials ` (`1fRa1OeP…`) and are now in
`QUARANTINE/duplicates_superseded`.

| File | Path · id · B | md5 | sha256 | moved |
|---|---|---|---|---|
| `personality_v5 (1).py` | `VBProject/personality_v5 (1).py` · `19qCACCwIbQmBe5K6ZtZd_iqvlkj5uwIj` · 26,989 | `2ebb7e24a8c4f61381f077f858ef16e4` | `9756dca489b91687b15237a58dd3f8d1082a6bf3f2939c698655c936e737b552` (verified) | canonical |
| `personality_v5.py` | `QUARANTINE/duplicates_superseded/personality_v5.py` · `1-MHOfi-h70SdA9PVLf02Wcaifp0PV8xi` · 26,989 | same | same (verified) | **→ quarantine** |
| `personality_v5 (1).py` | `QUARANTINE/duplicates_superseded/personality_v5 (1).py` · `1KyX0n3MLOBOvLdJyq376lqjNsbvRETtm` · 26,989 | same | same (verified) | **→ quarantine** |
| `observation.py` | `VBProject/observation.py` · `11qlwK1PiXmkzg9mA9rV-5iFUFb0mcHqs` · 10,887 | `548d18a86f4f223c1ff6c00db26a6bf6` | `62ea45b0fcb08c1b7767bd466d2cdd49f71aa4fd198b39cfde3af7716b2b47eb` (verified) | canonical |
| `observation.py` | `QUARANTINE/duplicates_superseded/observation.py` · `13LLO-PseDsA97Q8tTcE7lFPd5wrnoq5t` · 10,887 | same | same (verified) | **→ quarantine** |
| `test_observation.py` | `VBProject/test_observation.py` · `1RkiUTlTUKcCXx5Ut3McfgQPt0oBqovQU` · 4,515 | `912ac52ca3e6383cc8d62fc3e39395c6` | `599ba85359908e69a8249eeb6391767d4feaff960c05d8a3ee63625586667d80` (verified) | canonical |
| `test_observation.py` | `QUARANTINE/duplicates_superseded/test_observation.py` · `1wjv8h0MVRskpfDPu9whEMPSWckPfOxGG` · 4,515 | same | same (verified) | **→ quarantine** |
| `brain_v5_integration_example.py` | `VBProject/brain_v5_integration_example.py` · `1zmdwlc7nTYC8EuPjcocmXNkoTFn-RDNK` · 1,807 | `4f47eb89696aff7cc78627cb809ccee9` | `380d6ef23260cf5bf6ff6987d564836637c9b8389c3ab81e4366da4108ca2ad1` (verified) | canonical |
| `brain_v5_integration_example.py` | `QUARANTINE/duplicates_superseded/brain_v5_integration_example.py` · `1oFR_3L3uN765vbaRbr0fSDNFtffh1QMg` · 1,807 | same | same (verified) | **→ quarantine** |

**Mathematics reference** — six files, one folder:
`20_QAZ_ACADEMY/QAZ html project (incomplete)/Mathematics` (`1jXh1bxKVb2EuyGGyMLVoFOGszJWYseDX`),
six different hashes. This is a revision ladder, not a duplicate set; collapsing it would delete five
drafts of the same document. All six fetched and verified.

| B | md5 | sha256 | id |
|---|---|---|---|
| 30,086 | `12a587abbd4caf07334cfe4975200da2` | `2891dd9218accdbeaae8dc1d5b4f9f94d23240b97efd42dc204e5148fceb2e61` | `1KQucBCLzMXoBDbOh_PK5aY887qxRzAQt` |
| 24,545 | `215f947dc1577acad1630453f5dcd4ee` | `98854c693f550c33b9db4b1bdb9bd20b0fc6879d91fd5469a74d117eac78ad70` | `1qS3mSsMSfb3rhgWqaLIkNHw8HjJXF5EF` |
| 21,094 | `0cdaf0e16635dd3c80d4353fe9ee6223` | `dbe1f96ac2d19f32f376cd2ed4a5b89ef2e9750dd0ff9d829366e0e43c8192e5` | `1vcU3PmxNrqpd9nlAwwoEII3YBKwux6Mi` |
| 17,920 | `7f36ec7d3b2625f898bedbbaa1aaeb25` | `52c4c0f9b5e09c2bb713a351e525db88369502193f8223bfa2ce6234bb89b5b1` | `1CtHWdtBgl9g4Y3X9A-I2Hs942eB3UB1R` |
| 14,251 | `2380bd7ebacfa28630fdd586c0cedad8` | `d72f1f8ca372d29508e93bae4c7abb4fcd1c935d4ddaff79744b9ab2cb222660` | `1sRmwZmJlzdKAWUT6oZ9gdDrszqxMX2de` |
| 10,532 | `6331eeb7db81dcc96c0e70dbeff2245f` | `1e1e2c22d87e66ad61f76f90fba052d362f65e8d6099578969a71bfca4ba4d82` | `1Ay-9TLcsZnKeJOZe-ZNU42prfceAPmCB` |

**The two distinct-revision pairs** — both fetched, both kept.

| File | Path · id · B | md5 | sha256 | verdict |
|---|---|---|---|---|
| `QAZ_CHARTER_AND_VERA_RECONCILIATION_FINDINGS.md` | `VBStruct/Shell/GROK log/` · `1ODNihN8KIsBX9HAXUlJ3cDOdz49hwOxJ` · 9,739 | `661992a66a137c689db3298fc34beccf` | `cce3598757d40bdc10f35eed99f8df830e5f43c41d66b6a6b5bd59f4236a5ee1` (verified) | distinct revision, kept |
| same name | `VBStruct/Shell/GROK log/` · `1QbdeQjWJsn7U-2vXL16rEap4mypQm36p` · 9,674 | `bd7fabbd5b59b1fc17e92ff7985d811b` | `22c69a24eae4bac871fe6540658c8ec4ac25a9c21391b8aa26167f3c8c76cd26` (verified) | distinct revision, kept |
| `KAT_ADDENDUM_4_QAZ_CURRICULUM_DUPLICATION_AND_MISPLACEMENT.md` | `Kat/` · `1Q2MeN1JrRZR-OnwJKX-c-YDBCIZU47Yo` · 5,618 | `679576deb2b2f69c711aee54937d6004` | not fetched | different document from the next row |
| `KAT_ADDENDUM_4_DEEPER_VERA_SWEEP.md` | `Kat/` · `11zDWq7smfVH-wZm8n2H0I3ZJ-DspQ2rW` · 5,134 | `b5357600cfc2c55ad9f469409dbfd090` | not fetched | different document from the previous row |

### 5.3 Why the roadmap trio moved *out* of quarantine

All three `MASTER_PLAN_ROADMAP-QAZ_CHARTER` formats existed **only** inside
`00_SOURCE_CHARTER/duplicates_superseded`. A quarantine folder holding every copy of a document is
not a quarantine, it is a hiding place — the charter folder had the archive triad and no roadmap.
Since the three formats are hash-identical to the copies left behind, one of each was promoted to
`00_SOURCE_CHARTER` and the rest stayed put. Nothing was deleted and nothing was renamed.

### 5.4 The identical twins under two module names — resolved by importer evidence

`Base/01_core_engine/core` (`1iUysR8CvW3qMXoVeWxGQ8srKA30Np5cT`) holds two byte-identical twin
pairs: `file_learner.py` = `Vera_file_learner.py` (`b961aabe…`, `6431391a…`) and `tokenizer.py` =
`Vera_tokenizer.py` (`a0ee3c88…`, `84823b2f…`). All four were fetched and hashed; the bytes are the
same, so the question was not identity but *which name is live*. That is answerable from the package
itself:

* `brain.py` line 41 — `from core import tokenizer`, used at lines 96, 97, 107, 171, 189.
* `Vera_brain.py` line 25 — `from core import Vera_tokenizer as tokenizer`, used at lines 75, 76, 86, 134.

**Each name has its own importer in the same package.** Quarantining either `tokenizer.py` or
`Vera_tokenizer.py` would break the brain module that imports it by name, so the surplus cannot be
moved without breaking a file we can read. Both stay, with the importers named above — this is a
verdict, not a deferral.

For the `file_learner` pair the evidence points the other way: no module read (`__init__.py`,
`brain.py`, `Vera_brain.py`, `subconscious_loop.py`, `personality.py`, `memory.py`) imports either
name. That is *not* proof that nothing imports them — the folder holds eighteen more modules and
callers outside it are not enumerable — so per the rule, absent that proof they are kept and this
paragraph is the record. Nothing was moved on a guess.

The same `file_learner.py` / `tokenizer.py` bytes also recur across seven other archived snapshot
trees (`core` folders under `Base/…`, `01_Vera_Bishop_Core_Engine`, `06_conversational_engine`,
`12_LIVE_MERGED_…`, and the `learning/` variant). Those are version snapshots of the same source,
each carrying its own copy; they are not loose duplicates, and deleting one file out of a snapshot
would corrupt the snapshot's record. Left intact.

### 5.5 The folder-level group — `VBStruct`'s two environment trees

`VBStruct` (`1yPbJDAPvSyucGli8PGMlx-qlaLy_XKwX`) holds two parallel sets of six identically named
folders. Compared as path manifests — the same walk `diff -rq` performs — before any claim was made:

```
tree A (1PEOh66 archives        tree B (1LiFw63 archives
        1enPJZ3 _INBOX_UNSORTED         1xZi_1J _INBOX_UNSORTED
        105N_K096 Sandbox               1tMC3oFg Sandbox
        1tdCX-Rv Shell                  1TabGUJ  Shell
        1-C3uZ1  Python                 1s8YcjN  Python
        1u5RyJF  Developer)             1JGJv11  Developer)

$ diff tree_a.paths tree_b.paths        # exit 1
< _INBOX_UNSORTED/
> _INBOX_UNSORTED/stitchreaperos-boot-concepts.html
< Shell/  Python/  Developer/
> Shell/StitchReaperOS_dev/   Shell/GROK log/
> Python/vera_core_README.md  Python/VERA_CORE_MIGRATION_SESSION.md
> Python/VBtree_MANIFEST_2026-09-18.md  Python/vera_core/
> Developer/tools/  Developer/quarantine/
```

Tree A is **empty at every level** — all six folders hold nothing. Tree B carries the live content:
one HTML in `_INBOX_UNSORTED`, `Shell/StitchReaperOS_dev` and `Shell/GROK log` (the 19-entry log,
which is where the QAZ charter reconciliation pair lives), three Python files plus `vera_core/`, and
`Developer/tools` + `Developer/quarantine`. The trees share six folder *names* and no files, so this
is a populated tree beside an empty scaffold — not a duplicate. No collapse, nothing quarantined;
the empty six are left where they are rather than retired, because emptying a tree is a structural
decision the owner has not made.

### 5.6 Groups that were checked and are not duplicates

* **G4 KAT addenda.** Gap register D6 claimed two files named
  `KAT_ADDENDUM_4_QAZ_CURRICULUM_DUPLICATION_AND_MISPLACEMENT.md`. Only one file carries that name;
  the second is `KAT_ADDENDUM_4_DEEPER_VERA_SWEEP.md`, a different document with a different size
  and hash. The group dissolves — there was never a copy.
* **Books and novels internals** — out of scope by instruction. The only items taken from that
  folder are the five code files V1–V4, whose twins are hash-proven above; every manuscript,
  artbook and export stays untouched. The quarantine tree — the folder named `USERS`
  (`1QY84gAmshbC8TJSHWcZl8p8FbtR5x82j`) in `QUARANTINE` — already holds the book-side duplicates at
  their own recorded hashes (`VERA_BISHOP_2_5D_CHARACTER_ARTBOOK` ×6 at `0ef8b8f6…`, the two
  `Vera_Bishop_Master_Roadmap.md` copies at `3168c325…`, the `junipers_breeze` novel pair at
  `673409c2…`, the Mitosis artbook pairs at `86e5fd2c…` and `6d380c62…`). They are already in the
  quarantine folder, which is where the rule wants them, so nothing was moved.

---

## 6. Deletions

**Zero — and zero is the correct number here.** The bar is an identified successor, or proof that
nothing references the file. Every duplicate in the table is byte-identical to a kept original,
which makes it redundant, not obsolete; the owner's rule is quarantine for that case, and all nine
went there intact. The one pair that looked unreferenced (§5.4, the `file_learner` twins) fails the
bar on the other side: six of the folder's modules were read and none imports either name, but the
folder holds eighteen more modules and its callers are not enumerable, so "nothing references it"
is *not* proven and nothing was moved. The 2023 scaffold, the older core engine and the duplicated
charters all remain, renamed nothing.

Totals for the duplicate half of the mission: **16 groups — 15 file-level and one folder-level;
42 files examined; 40 fetched on their own signed URL and hashed locally; 9 quarantined; 3 promoted
back to a canonical folder; 0 deleted.**

---

## 7. Open placement questions

These still need the owner; none was resolved by guessing.

1. **`.qaz_import/`** holds `QAZ_3.0_MASTER_PLAN.md` and `QAZ_3.0_MASTER_ROADMAP.md` as import
   staging. No catalog rule says where they belong after import; left in place.
2. **`vera_src/advanced/`** holds two unmerged prototypes (`VBstarter/vera_future_skeleton`,
   `VP mass/vera`). Neither the canonical tree nor Drive material; left in place.
3. **`03_LEGACY_UNVERIFIED`** — 33 folders still awaiting folder-by-folder classification (D5 in the
   Vera gap register).
4. **`VBStruct/Shell/StitchReaperOS_dev/`** holds the QAZ Studio Archives UI (`03_qaz_archives_current`),
   and `VBStruct/Shell/GROK log/` sits beside it, directly under `Shell`. That is the only QAZ code
   outside `20_QAZ_ACADEMY`; whether it stays in the VBStruct shell is the owner's call.
5. **Books folder code** — `vppbasic.py`, `virtual_world_builder.py`,
   `Vera Bishops program code AI by thomas gilbert II.py` and `module_manager.py` still sit in
   `BOOKS_AND_NOVELS/Possible books a thesis materials `. They are code, not novels, but none has a
   hash-proven twin, so they were left alone: relocating them is a placement decision, not a
   duplicate removal.

`VBStruct`'s two parallel environment trees were the sixth entry here. They are no longer an open
question: §5.5 settles them by comparison — one tree is empty, the other is populated, they share no
file, so there is nothing to collapse.

---

## 8. Records updated

- `00_MASTER_INDEX.md` §6 and §9 — QAZ's real shape (eight direct children), the restored working
  copy, and the duplicate registry promoted from size-evidence to hash proof where this mission
  covered it.
- `areas.json` — `05_qaz_academy` and `06_stitchreaper_os` notes and next actions.
- `catalog/metadata/05_qaz_academy/metadata.md`, `catalog/metadata/06_stitchreaper_os/metadata.md` —
  regenerated from `areas.json`.
- `VERA_BISHOP_CONSOLIDATION.md` §2 — canonical now means the root working copy.

### 8.1 Re-verified against the live tree after the moves

| Parent | Children now | Check |
|---|---|---|
| `00_SOURCE_CHARTER` (`1PeGHtxQ…`) | **8** | `CLEANUP_LOG_2026-10-01.md`, `duplicates_superseded`, the roadmap triad, the charter page/zip/md — one canonical of each format; every entry `trashed: false` |
| `00_SOURCE_CHARTER/duplicates_superseded` (`13zrNCzv…`) | **9** | 3 charter copies + 6 roadmap copies; all `trashed: false` |
| `QUARANTINE/duplicates_superseded` (`1wBY-ZiBm…`) | **11** | 4 charter copies + 5 Vera modules + the 2 `Vera_Forge_0.3` copies from the previous pass; all `trashed: false` |
| `QUARANTINE/USERS` (`1QY84gAm…`) | 70 entries, **0** named `QAZ_CHARTER…` | the four charter files that sat here are gone, and nothing else left with them |
| `VBProject` (`1PxxvYeb…`) | unchanged | still holds all four canonical Vera modules |
| `BOOKS_AND_NOVELS/Possible books a thesis materials ` (`1fRa1OeP…`) | unchanged | holds none of the five Vera modules |
| `VBStruct` (`1yPbJDAP…`) | 17 children | two six-folder trees, one empty — §5.5 |

### 8.2 Checks

```
$ python3 -m qaz_academy validate
0 error(s), 0 warning(s)

$ python3 -m qaz_academy stats
QAZ Academy 5.2.0  (2026-10-25)
4 tracks · 120 modules · 360 lessons · 357.8 learner hours

$ python3 -m unittest vera_bishop.tests.test_laws …test_godot_bridge
Ran 55 tests in 1.990s
OK
```

One red light, and it is not from this mission: `python3 -m unittest discover -s qaz_academy/tests`
runs 42 tests with **1 error** — `test_math_bridge` opens `math_engine/src/qaz_math_bridge.json`
relative to the repo root, and the repo root has no `math_engine/` at all (the engine lives only in
`v5.2.0/math_engine` and `v0.4.0/math_engine`). No Drive move can touch a repo path, and `git
ls-files` shows `math_engine/` was never tracked at the root, so this predates the pass. It is a
missing working-copy directory, not a regression, and it is left for the owner rather than restored
by guesswork about which snapshot to promote.

Git tree clean after the commit; the Drive-side listing above and this repository are now in
agreement, including the four hashes that the earlier pass had left uncited.
