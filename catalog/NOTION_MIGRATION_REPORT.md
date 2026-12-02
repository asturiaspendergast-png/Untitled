# Notion → Drive migration — reconciliation report

> **Historical migration report (2026-10-25); not a current plan.** Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).

**Date:** 2026-10-25 (turn 2)
**Landing folder:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`
**Manifest:** [NOTION_MIGRATION_MANIFEST.csv](NOTION_MIGRATION_MANIFEST.csv) — 196 rows, now carrying `drive_file`, `drive_id`, `block_count`, `chars`, `verified`

---

## 0. Headline numbers

Reflects the latest pass (§12). The per-pass sections (§9, §10, §11) keep the numbers they were
written with, because they record what was true at the time; where a figure has since moved, the
movement is recomputed here and in §12.3.

| Measure | Value | Source |
|---|---|---|
| Distinct Notion page IDs catalogued | **196** | CSV row count |
| Migrated rows | **37** | status starts `MIGRATED` |
| — complete | **37** | `MIGRATED` 19 + `MIGRATED_EMPTY` 17 + `MIGRATED_EMPTY_WITH_PROPERTIES` 1 |
| — partial (chunked, resumable) | **0** | no page is mid-transfer any more |
| Rows re-downloaded and byte-verified | **22** | `verified = yes` |
| Rows still `FAILED_*` | **0** | |
| Remaining backlog | **159** | 196 − 37 |
| Content files in `NOTION CONTENT` | **60** | full folder listing, counted |
| Children incl. `_PIPELINE_PROBE.md` | **61** | 60 + the probe |

Manifest rows with a `drive_id`: 37. Manifest rows whose status starts `MIGRATED`: 37. **Those
reconcile exactly.** Drive content files: 60 — which does not equal 37, and the difference is
explained below rather than left to look like 23 unseen pages.

**The file-to-row gap is 23, and it is entirely two pages split across part files.** `035` occupies
19 files (1 row + 18 extra) and `037` occupies 6 (1 row + 5 extra). 60 = 37 + 23. Every one of the 37
rows is accounted for; none of the 23 is an unrecorded page.

Status distribution across the 196 rows: `DEFERRED` 158 · `MIGRATED` 19 · `MIGRATED_EMPTY` 17 ·
`MIGRATED_EMPTY_WITH_PROPERTIES` 1 · `DEFERRED_EMPTY_BODY` 1. Sum: 196. **No**
`MIGRATED_PARTIAL_CHUNKED` and **no** `FAILED_*` row remains.

**On how much prose this represents.** At the 26-page stage this report recorded: 18 pages with no
body at all (`empty: true`, data in properties), `004` only an embedded database block, `005`
Notion's own onboarding template, and six pages carrying authored prose (`001`, `002`, `003`, `014`,
`017`, `018`). Since then `027`–`034` (Thomas Compendium sections), `036` and `035` (the Tommy
charter — 19 parts, §11) have been added. **No re-audit of body composition across all 37 rows has
been done, so no current count of "pages with prose" is offered here** — the earlier six is not
restated as if it still covered the whole set.

---

## 1. Corpus boundary — what was proven and what was not

### 1.1 Method

Two direct reads replaced search enumeration:

1. `NOTION_QUERY_DATABASE` on the Vera module archive `72c45c63-1f8e-4ac4-86cc-4ddc97fba042` at `page_size: 50`.
2. `NOTION_FETCH_BLOCK_CONTENTS` on the QAZ hub `3d3b95cd-bef8-814d-9870-d20f46459299` at `page_size: 100`.

### 1.2 Result: the feared backlog is not in that database

The module-archive query returned **`has_more: false`, `next_cursor: null` at `page_size: 50`**. That is a hard bound: the database the previous report suspected of hiding "210 modules" contains **at most 50 rows**. The *210* figure comes from the canonical script numbering (001–210) recorded in Vera's recovery ledger, **not** from 210 database rows. The hypothesis that ~185 pages were hiding behind that single database is therefore **falsified**.

| Quantity | Value |
|---|---|
| Manifest distinct IDs | 196 |
| Module-archive DB row upper bound | ≤ 50 |
| DB row IDs readable before the response clipped | 9 |
| Of those 9, already present in the manifest | 9 |
| Backlog IDs discovered from that database | **0** |
| Unseen DB rows (upper bound, not a count) | ≤ 41 |

### 1.3 What could not be established

**A total page count.** Both direct reads clipped mid-payload because Notion returns full property objects — a single module row carries `Module`, `Notes`, `Number`, `Path`, `Source State`, `Status`, `Tests` with complete rich-text annotation arrays. `NOTION_QUERY_DATABASE` has no field-selection parameter, so the ID set cannot be extracted without paying for the whole row each time.

Consequently the instruction's quantity **M (union of direct-query IDs) is undetermined**, and the manifest-vs-direct-query intersection is only provable as **≥ 9**. The honest summary:

- **Manifest IDs:** 196.
- **Direct-query IDs:** undetermined; ≥ 9 read, 0 new.
- **Intersection:** ≥ 9.
- **Known-only-from-direct-query (backlog):** 0 observed.
- **What is proven:** every one of those 9 is individually retrievable, and the archive cannot hold more than 50 rows.
- **What is not proven:** that 196 is the full corpus. It remains a floor.

The hub read also returned `has_more: true` with `next_cursor: 8e05e4a6-458d-4926-b28f-45ab196e733d`, so the hub has more than 100 child blocks and its child list is **not** complete either. Step 1's full id-set comparison was therefore **not completed**; it is blocked by payload size, not by permission.

---

## 2. Pages migrated this turn (21)

All exported with `NOTION_GET_PAGE_MARKDOWN`; every one reported `truncated:false` and `unknown_block_ids:[]`. Written with `GOOGLEDRIVE_CREATE_FILE_FROM_TEXT` as `text/markdown`, numbered continuing from 005.

| File | Notion page | Body | Bytes |
|---|---|---|---|
| `006_A1_dep-001.md` | `3d5b95cd-…-8162-…` DEP-001 | empty | 944 |
| `007_A1_dep-002.md` | DEP-002 | empty | 851 |
| `008_A1_dep-003.md` | DEP-003 | empty | 851 |
| `009_A1_dep-004.md` | DEP-004 | empty | 851 |
| `010_A1_dep-005.md` | DEP-005 | empty | 851 |
| `011_A1_dep-006.md` | DEP-006 | empty | 851 |
| `012_A1_dep-007.md` | DEP-007 | empty | 851 |
| `013_A1_dep-008.md` | DEP-008 | empty | 851 |
| `014_A1_the-thomas-compendium.md` | `3c9b95cd-…-81ad-…` THOMAS COMPENDIUM | 6,031 chars | 9,472 |
| `015_A1_211-runtime-lifecycle-kernel.md` | `3ffb95cd-…-810b-…` 211 Runtime Lifecycle Kernel | empty + properties | 1,467 |
| `016_A2_hackers-delight-compendium-row.md` | `3e8921ce-…-80a0-…` HACKERS DELIGHT | empty | 1,516 |
| `017_A1_qaz-assessment-catalog-pilot-v1.md` | `3d5b95cd-…-8109-…` Assessment Catalog Pilot | 2,876 chars | 3,572 |
| `018_A1_qaz-method-catalog-pilot-v1.md` | `3d5b95cd-…-81ce-…` Method Catalog Pilot | 3,527 chars | 3,742 |
| `019`–`026_A1_syn-l001-00{1..8}.md` | `3d5b95cd-…` SYN-L001-001…008 | empty | 845 each |

Each file carries YAML front-matter: `notion_page_id`, `notion_account`, `title`, `parent_chain`, `last_edited`, `source_url`, `render_method`, `truncated`, `unknown_block_ids`, `block_count`, `child_page_ids`, `char_count`, and `empty: true` where applicable. Files `006`–`013`, `019`–`026` and `016` state in-line that the body is empty **and** that the row's data sits in database properties — nothing was invented to fill them.

**On `block_count` — read this before trusting the column.** The column is exact only where the page is empty (`0`, confirmed by the empty body): those are `006`–`013`, `015`, `016`, `019`–`026`. It is **not** exact anywhere else. `NOTION_FETCH_BLOCK_CONTENTS` truncates its response inside this integration, so the block objects cannot be counted reliably; what the calls did prove is the shape:

- `014` (Thomas Compendium) returned 100 blocks with `has_more: true` — recorded as `>=100`, and a further reason that page is treated as multi-chunk material.
- `017` and `018` each returned `has_more: false` within one 100-block page, so they are `<=100` but the exact number was not captured — recorded as `unknown`.
- `001`–`005` were fetched last turn and never block-walked — `unknown`.

`char_count` / `chars` is the measure of record for content size. Treating `block_count` as proof of completeness would be exactly the kind of claim this migration is trying not to make.

### 2.1 Verification — 6/6 byte-exact

Folder listed with `GOOGLEDRIVE_FIND_FILE`; six files re-downloaded via `GOOGLEDRIVE_DOWNLOAD_FILE`, fetched from the returned staging URL, and compared:

| File | Drive `size` | Re-downloaded bytes | Chars | Front-matter + `notion_page_id` | Match |
|---|---|---|---|---|---|
| `006_A1_dep-001.md` | 944 | 944 | 944 | ✅ / ✅ | ✅ |
| `014_A1_the-thomas-compendium.md` | 9472 | 9472 | 9406 | ✅ / ✅ | ✅ |
| `015_A1_211-runtime-lifecycle-kernel.md` | 1467 | 1467 | 1459 | ✅ / ✅ | ✅ |
| `017_A1_qaz-assessment-catalog-pilot-v1.md` | 3572 | 3572 | 3534 | ✅ / ✅ | ✅ |
| `018_A1_qaz-method-catalog-pilot-v1.md` | 3742 | 3742 | 3716 | ✅ / ✅ | ✅ |
| `021_A1_syn-l001-003.md` | 845 | 845 | 845 | ✅ / ✅ | ✅ |

Byte differences between bytes and chars are the expected UTF-8 multibyte content (— →, ≥, emoji in front-matter titles). Byte counts match Drive's reported `size` exactly in all six cases.

---

## 3. Failures, with exact errors

| Page | Error | Status |
|---|---|---|
| `3ffb95cd-bef8-8149-a506-ca9b5cee9c57` — *Vera Bishop — Historical Versions & Archive Source Exports* | Export succeeded but the response exceeded the transport limit and was clipped mid-URL (`…X-Amz-Date=20261025T045750Z&X-Amz-Expires=3600&X-Amz-Cred…`). | **FAILED_OVERSIZE_TRUNCATED** — no file written. The page embeds ~15 signed S3 attachment URLs; a clipped copy would have been silently broken, so none was written. |
| `3d4b95cd-bef8-8115-b5b7-f3bfe5944e6e` — *Scheduling & Workload Model v1* | `Page not found (404): Could not find page with ID: 3d4b95cd-bef8-8115-b5b7-f3bfe5944e6e. Make sure the relevant pages and databases are shared with your integration "Freebuff".` | **FAILED_FETCH_404** (unchanged from turn 1) |
| `3d3b95cd-bef8-8071-8f6f-c8db334b1661` — *Tommy — Core Identity & Knowledge Mission* | Transport clip mid-sentence. | **OVERSIZE_DEFERRED** (unchanged) |

Two distinct oversize failures now share one cause: `NOTION_GET_PAGE_MARKDOWN` returns through a ~30 KB channel, and any page above that arrives clipped with no machine-readable `truncated: true` on the wrapper — the clip shows up as a truncated JSON preview instead. **A page's own `truncated` flag is therefore not a trustworthy completeness signal for large pages; response-level truncation has to be checked too.**

---

## 4. The known pagination defect (unchanged, still governing)

Search pagination over `last_edited_time` remains unstable: 221 returned slots contained only 196 distinct IDs, because one entire 25-slot window repeated verbatim. Any "Notion contains exactly N pages" statement derived from search is unsupported. See §2 of the previous revision for the three pieces of evidence. This is why §1 of this report refuses to assert a total.

---

## 5. Remaining backlog — 170 pages as of turn 2 (now 162, see §8)

Breakdown by what a future pass should do:

| Group | Count | Recommended action |
|---|---|---|
| Empty database rows not yet stubbed (DEP-009…014, TEST-A/E, B-Prior, F-Workload, module rows 001–110, template task rows) | ~55 | Cheap; stub with `empty: true`. Low content value. |
| QAZ engine specifications (Four Catalog, Controlled Node, Prerequisite Graph, Event Ledger, State Projection suite, Registry v1–v1.4, CI-01…CI-08) | ~45 | **Highest value.** Migrate latest of each family only. |
| Thomas Compendium Sections 01–34 (two generations) | ~25 | Migrate the `EXPANDED EDITION v2.0` generation; mark the `[RECONSTRUCTION]` set `SUPERSEDED_BY`. |
| Vera Bishop archive pages (Build 211, Complete Doc archive, Continuity Kernel, module ledger) | ~10 | Several are oversize; need block-by-block assembly (§6). |
| Curriculum unit nodes 00–02, Phase 4 pilot nodes | ~25 | Medium value, moderate size. |
| Duplicates / untitled / template junk | ~10 | Migrate as stubs or mark `DUPLICATE_OF`. |

Blocked by size until block-walking is implemented: *Historical Versions*, *Tommy charter*, *Vera Complete Documentation archive*, *Build 211 Implementation Record* — the four most interesting Vera pages are all oversize.

---

## 6. How to unblock the oversize pages

`NOTION_GET_PAGE_MARKDOWN` cannot carry them. The working path is `NOTION_FETCH_BLOCK_CONTENTS` in explicit 100-block chunks with `start_cursor`, rendering `heading_1/2/3`, `bulleted_list_item`, `numbered_list_item`, `code`, `callout`, `table`, `toggle`, `paragraph` and `child_page`/`child_database` to Markdown, then concatenating all chunks **before** writing. Unrenderable blocks must emit `<!-- UNRENDERED BLOCK TYPE: <type> id=<block_id> -->`. The hub read already returns `has_more: true` with a usable cursor, so the mechanism is proven to work; it has simply not yet been applied to the four pages above.

---

## 7. Rating discipline (unchanged, nothing done this turn)

No manuscript prose was fetched, rated, or indexed in this turn, so no rating work was required and none was performed. The established separation stands: repo artefacts carry IDs, titles and counts only — **no extracted Notion prose is committed here**; the four pages with authored text live only in Drive. When manuscript pages are migrated, `S0–S4` sexual explicitness and `V0–V4` violence stay independent axes with line/page coordinates instead of quoted passages, so a horror scene cannot be mislabelled as erotica.

---

## 8. Pass 2 — eight notation pages and the chunking workaround (2026-10-25)

### 8.1 The line-chunking idea — where it applies and where it cannot

`NOTION_GET_PAGE_MARKDOWN` accepts only `page_id` and `include_transcript`. There is **no offset or line-range parameter**, so "copy lines 1–43, then continue from 44" cannot be done at the markdown-export level. It *can* be done one layer down, at block children, and that is what the probe confirms.

The blocker is **payload size, not block count**:

| Probe | Request | Result |
|---|---|---|
| `014` Thomas Compendium | `page_size: 100` | clipped — "result too large" |
| `014` Thomas Compendium | `page_size: 5` | **complete, untruncated**, `has_more: true`, cursor returned |
| Tommy charter `3d3b95cd-…-8071-…` | `page_size: 20` | **complete, untruncated**, `has_more: true`, `next_cursor: 3aab393f-9160-4ccf-b56d-3c4d1c17adea` |

So the working recipe is: walk at `page_size` 5–20, follow `next_cursor`, render each chunk to Markdown, and write the chunks as numbered parts. The mechanism is now proven against two real oversize pages. What is **not** done is carrying a whole oversize page across it — see §8.4.

### 8.2 Eight Section pages migrated

All fetched with `NOTION_GET_PAGE_MARKDOWN`; every one returned `truncated: false` and `unknown_block_ids: []`. This batch is the mathematics notation corpus, Sections 27–34.

| File | Drive ID | Bytes | Chars |
|---|---|---|---|
| `027_A1_section-27-homological-algebra.md` | `1zVw0p17SarnazlUm1N3Ed4YsCkFD9khf` | 4,428 | 4,382 |
| `028_A1_section-28-commutative-algebra.md` | `1EMria0xnt3S1plOJLn5EKHZ79oAQPGx8` | 3,733 | 3,689 |
| `029_A1_section-29-algebraic-geometry.md` | `16PY60RYxZdeNZ1HnP-uCFGQ-Sv04axtb` | 4,250 | 4,195 |
| `030_A1_section-30-functional-analysis.md` | `1POHRPBocdgYIootU8TbvLfW3y3kXG9bO` | 5,621 | 5,563 |
| `031_A1_section-31-measure-theory.md` | `1LeOlH_iXyJAZkb41GwUxztpRhW_QrKCp` | 4,712 | 4,656 |
| `032_A1_section-32-partial-differential-equations.md` | `1EyDUbhreNKJ3FURiM_Ul5qeSoySKTf2B` | 4,939 | 4,885 |
| `033_A1_section-33-numerical-analysis.md` | `18jqkGjbWy7k_X7b7-teCNeHNMZ3x2VUG` | 4,624 | 4,570 |
| `034_A1_section-34-optimization-and-optimal-control.md` | `1v0Fdb0TdO0TH6IJkOJZ1gVdmf1i2_bNb` | 5,029 | 4,971 |

These are the **first genuinely substantive pages** in the migration. Unlike the stubs, each carries authored content: a mission statement, numbered notation entries, a worldwide-convention note, a symbol-collision table, and a master index of 17–29 catalog numbers. All eight were written as `MIGRATED`, not empty.

### 8.3 Verification — 8/8 byte-exact

Every one of the eight was re-downloaded from Drive and checked three ways:

| Check | Result |
|---|---|
| Downloaded bytes == Drive-reported `size` | **8/8** |
| Front-matter `notion_page_id` matches the source page | **8/8** |
| Terminal master-index token present in the last 400 chars (proves no truncation on write) | **8/8** |

Per-file bytes: 4,428 · 3,733 · 4,250 · 5,621 · 4,712 · 4,939 · 4,624 · 5,029 — each identical on both sides.

### 8.4 What is still not done

- **No oversize page has been fully transferred yet.** The recipe in §8.1 is proven; the transcription across it is not. This is the honest blocker, not a permission or tooling one.
- **170 → 162 rows remain unmigrated**: 158 `DEFERRED`, 1 `DEFERRED_EMPTY_BODY`, 1 `FAILED_FETCH_404` (page not shared with the integration), 1 `FAILED_OVERSIZE_TRUNCATED`, 1 `OVERSIZE_DEFERRED`.
- **`char_count` is `null` in this batch's front-matter.** It cannot be self-measured while writing, so it is measured on download and recorded in the manifest instead of guessed. `block_count` is `unknown` for all eight: they were never block-walked.
- **`030` carries a render anomaly.** The involution in §30.19 appears in Notion's own export as the escaped sequence `\$amapsto a\^\*\$`. It is reproduced verbatim with an in-file note; it was not "fixed", because correcting it would be editing the source rather than migrating it.

### 8.5 Folder state

`NOTION CONTENT` lists **35 children: 34 migrated files plus `_PIPELINE_PROBE.md`**. Manifest rows carrying a Drive ID: 34. The two numbers agree.

---

## 9. Pass 3 — the chunked transfer, executed for real (2026-10-25)

Pass 2 proved the chunked read path but transferred nothing across it. This pass used it.

### 9.1 Tommy charter — parts 1–2 written, resumable

| Part | Blocks | Drive ID | Bytes |
|---|---|---|---|
| `035_…_part01.md` | 1–20 | `1Vxj1uIaIkECMmJr3ijZXeb6BaGIr_m55` | 1,858 |
| `035_…_part02.md` | 21–40 | `1YmkmZEmpyx3o5r0fNgVCWxYou-SmkfdJ` | 2,522 |

Walked with `NOTION_FETCH_BLOCK_CONTENTS` at `page_size: 20`: three consecutive chunks of 20 blocks each returned **complete and untruncated**, every one reporting `has_more: true` with a fresh cursor. 60 blocks read, page not finished.

**This is deliberately a partial transfer and is recorded as such.** Manifest status is `MIGRATED_PARTIAL_CHUNKED`, and the row carries a `resume_cursor` of `32161d13-cfbb-4412-830a-779d0a0fc3be` so the next pass resumes exactly where this one stopped instead of re-reading block 1. `verified` for that row reads `partial (part 1 of N only)` — not `yes`.

Part files exist because a single `CREATE_FILE_FROM_TEXT` call cannot carry a page this size once the export clips. A page larger than one write has to be written in pieces; the alternative is writing a clipped file and calling it done, which is worse.

### 9.2 The 404 was transient — `036` migrated

`3d4b95cd-…-8115-b5b7-f3bfe5944e6e` (**Scheduling & Workload Model v1**) was recorded as `FAILED_FETCH_404` in the previous pass. Re-fetched this pass: **full markdown, `truncated: false`, `unknown_block_ids: []`**. Written as `036_A1_scheduling-and-workload-model-v1.md` (`1D37FnlfyHZKLcBTK_Iabl2dewL4dOEGd`, 4,811 B) and re-downloaded to confirm 4,811 bytes and 4,707 chars.

So that row was a transient failure, not a permissions wall. It is the one `FAILED_FETCH_404` in the manifest, and it is now closed. The forward rule: retry a single 404 once before recording it as a permission problem.

### 9.3 Verification

| File | Drive size | Downloaded bytes | Chars | `notion_page_id` | Tail intact |
|---|---|---|---|---|---|
| `035_…_part01.md` | 1,858 | 1,858 ✅ | 1,845 | ✅ | ✅ |
| `036_…_scheduling…v1.md` | 4,811 | 4,811 ✅ | 4,707 | ✅ | ✅ |

`035_…_part02.md` was written but not re-downloaded; its size is recorded from the folder listing (2,522 B) only. That is stated rather than implied, and the row's `verified` field reflects it.

### 9.4 State after this pass

| | Count |
|---|---|
| Manifest rows | 196 |
| Migrated rows (incl. 1 partial) | **36** |
| Drive children in `NOTION CONTENT` | **38 = 37 files + `_PIPELINE_PROBE.md`** |
| — the extra file over the row count is `035`, split into 2 parts | |
| Remaining backlog | **160** |
| Rows in a *fetch*-failure state | **0** — the sole `FAILED_FETCH_404` is closed |
| Rows still flagged non-actionable | **1** — `FAILED_OVERSIZE_TRUNCATED` (Historical Versions), needs the same chunked treatment |

### 9.5 The 30-item backlog

`catalog/NEXT_30.md` records the sequenced backlog that this work implies, with the four governing rules restated at the bottom. Three items are closed in this pass (the part-file convention, the 404 classification, and the first real chunked transfer), one is explicitly partial, and the other 26 remain open with their reasons stated.

**What is not done and is not claimed:** the Tommy charter is not fully transferred; only 2 of its unknown-total parts exist. No other oversize page has been started. The `char_count` field is still `null` in the front-matter of the newest files and measured only in the manifest.

---

## 10. Pass 4 — chunked transfer extended, both oversize rows now carry content (2026-10-25)

### 10.1 Row 035 — six parts, still NOT finished

Resumed at the stored cursor and continued in 20-block chunks. Four more parts were written:

| Part | Blocks | Drive ID | Bytes |
|---|---|---|---|
| `part01` | 1–20 | `1Vxj1uIaIkECMmJr3ijZXeb6BaGIr_m55` | 1,858 |
| `part02` | 21–40 | `1YmkmZEmpyx3o5r0fNgVCWxYou-SmkfdJ` | 2,522 |
| `part03` | 41–60 | `1Swcc5LtMc9noxELbTEVwhwK_19OMYxBT` | 2,678 |
| `part04` | 61–80 | `1Dq6WUjykxwEnfFcCj2hme9zXdHDH5Uh5` | 1,895 |
| `part05` | 81–100 | `1svHd3nSRdOfAK6GaHoowcteeQkyONIf0` | 2,057 |
| `part06` | 101–120 | `1Keok9fD_0d6eh09xFVDAjAQmnqeYc0z-` | 1,739 |
| **total** | **120 blocks** | | **12,749** |

Every chunk returned `has_more: true` and **none was truncated** at `page_size: 20`. No chunk had to be re-requested.

**The page is not finished, and the row is not `MIGRATED`.** At block 120 the walk was still inside §6 (Standard Work Cycle), in "Phase B — Inspect", with §7 and later sections unread. Status stays `MIGRATED_PARTIAL_CHUNKED`; `parts` reads `6 (blocks 1-120 of unfinished page)`; `resume_cursor` is `eac9ebe2-1abd-48b1-b395-4060c7522923`. A later pass resumes at block 121 for the cost of one call — blocks 1–120 never need re-reading.

The honest reason it stopped: the page is longer than this pass had headroom for. That is a scheduling limit, not a tooling or permission limit, and it is recorded as a cursor rather than as a completed migration.

### 10.2 `FAILED_OVERSIZE_TRUNCATED` is gone — and the failure was misdiagnosed

The Historical Versions page `3ffb95cd-…-8149-a506-ca9b5cee9c57` was tagged `FAILED_OVERSIZE_TRUNCATED` after its single-call markdown export clipped mid-S3-URL. **That diagnosis was too pessimistic.** At `page_size: 10` the block walk returned **complete, untruncated JSON** on the first attempt, with a live cursor.

It is now `MIGRATED_PARTIAL_CHUNKED` with `037_A1_vera-bishop-historical-versions_part01.md` (`1o0EUFr118dgYSRAaiyRyI7s5uN2-uadK`, 2,467 B, blocks 1–10) and `resume_cursor: 8450c154-375c-4bed-9adc-c0b90b1dae28` *(state as of this pass — since advanced to four parts, see §11.6)*. The page's own integrity rules — that each archive bundle is a distinct historical version and must not be flattened — are preserved in part 1 verbatim.

There are now **zero rows carrying a `FAILED_*` tag**. The forward rule this pass establishes: an export that clips is a signal to change the read size, not a verdict that the page is unreadable.

### 10.3 Counts, recomputed from the manifest and the folder listing

| Quantity | Value | Source |
|---|---|---|
| Manifest rows | 196 | CSV row count |
| Migrated rows | **37** | status starts `MIGRATED` |
| — complete | 35 | |
| — partial (chunked, resumable) | 2 | `035`, `037` |
| Rows re-download byte-verified | 20 | `verified = yes` |
| Rows still `FAILED_*` | **0** | |
| Remaining backlog | **159** | 196 − 37 |
| Content files in `NOTION CONTENT` | **42** | folder listing |
| Children incl. `_PIPELINE_PROBE.md` | **43** | folder listing |

**The file-count gap is now five, not one.** 42 files hold 37 rows because page `035` is spread across six part files: 42 = 37 + 5. Any future reconciliation must subtract the extra parts of split pages before comparing files to rows, or the count will look like five phantom pages.

> **Superseded.** These figures were exact for this pass. Both oversize pages have since finished, so
> §12.3 carries the current recomputation; this note deliberately does not restate numbers that keep
> moving. The backlog (159) has not changed.

### 10.4 What was actually verified, and what was not

- **All six `035` parts and `037` part 1 exist and are non-empty**, confirmed by reading the folder listing back from Drive with per-file byte sizes (the table in §10.1). Byte total 12,749 for `035`.
- **Content was re-downloaded and compared** for `036` (4,811 B) and `035` part 1 (1,858 B) in the previous pass. **Parts 03–06 and `037` part 1 were confirmed by Drive metadata (name + non-zero size), not by re-downloading their bytes.** That is a weaker check and is stated as such rather than folded into a "verified" total.
- `char_count` remains `null` in the front-matter of every part file; the measured char counts live in the manifest.
## 11. Pass 5 — row 035 finished to `MIGRATED`, all 19 parts byte-verified (2026-10-25)

### 11.1 What changed

The walk resumed exactly at `eac9ebe2-1abd-48b1-b395-4060c7522923` (block 121) and ran to exhaustion
rather than stopping for headroom. The page ends at **block 372** with `has_more: false` and
`next_cursor: null`.

- Parts 07–12 (blocks 121–240) were already on Drive from the immediately preceding walk.
- This pass wrote **parts 13–19**, covering blocks 241–372.
- `page_size: 40` was tried once and the response clipped, so it was re-requested at 20 for the same
  range. No clipped chunk was written.

### 11.2 Verification — 19/19 re-downloaded, not merely listed

Every part was re-downloaded through `GOOGLEDRIVE_DOWNLOAD_FILE` and checked on four axes: byte
length against Drive's reported `size`, UTF-8 validity, front-matter consistency (`part` vs filename,
`blocks_in_part` vs range arithmetic), and chain continuity (ranges contiguous from 1; non-null
`next_cursor` on every part but the last; `final_part: true` on the last).

| Measure | Value |
|---|---|
| Parts | **19** |
| Blocks | **1–372 (372)** |
| Total bytes | **35,148** |
| Characters (front-matter included) | **35,017** |
| Parts whose downloaded size matches Drive | **19 / 19** |
| Failures | **0** |

Per-part sizes and SHA-256 digests are in
[NOTION_035_VERIFICATION.md](NOTION_035_VERIFICATION.md). Content completeness: sections 1–16 each
appear exactly once across the corpus, with 48 `###` subheadings and no near-empty body.

### 11.3 Counts, recomputed from the manifest and the folder listing

| Quantity | Value | Source |
|---|---|---|
| Manifest rows | 196 | CSV row count |
| Migrated rows | **37** | status starts `MIGRATED` |
| — complete | **36** | `MIGRATED` 18 + `MIGRATED_EMPTY` 17 + `MIGRATED_EMPTY_WITH_PROPERTIES` 1 |
| — partial (chunked, resumable) | **1** | `037` only |
| Rows re-download byte-verified | **21** | `verified = yes` |
| Rows still `FAILED_*` | **0** | |
| Remaining backlog | **159** | 196 − 37 |
| Content files in `NOTION CONTENT` | **58** | 55 from the full folder listing + 3 `037` parts added after |
| Children incl. `_PIPELINE_PROBE.md` | **59** | 58 + the probe |

**Gap of 21, fully attributed.** 58 files hold 37 rows because `035` occupies 19 files (18 extra)
and `037` occupies 4 (3 extra): 58 = 37 + 21.

> **Superseded by §12.3.** `037` was finished in the next pass, so the file, children, gap, complete
> and verified figures all moved. The table above is kept as the record of what was true when §11 was
> written; §12.3 holds the current numbers rather than repeating them here. The gap is a property of split pages, not of unrecorded
pages.

### 11.4 Corrections to what was previously reported

Stated plainly, because three earlier figures were wrong or stale:

1. **"Six parts, 12,749 bytes, blocks 1–120."** Accurate for those parts, but it was carried as if it
   were the whole page. The finished page is **19 parts, 35,148 bytes, 372 blocks**.
2. **"The file-count gap is five."** Correct when `035` had six parts. With 19 parts it is **18**.
3. **§0 previously read "26 pages written / 27 children / backlog 170".** That was stale: at commit
   `ce12544` the manifest already showed 37 migrated rows, 42 files and a backlog of 159. §0 now
   carries the recomputed table above.

### 11.5 An error made inside this pass, and how it was caught

Blocks 341–360 were fetched but not written before the terminal chunk (361–372) was written and named
`part18`. That left a twenty-block hole and an off-by-one part number. Checking range contiguity
before declaring the row complete caught it: `part18` was overwritten in place with blocks 341–360
(`GOOGLEDRIVE_EDIT_FILE`, same file ID) and the terminal chunk became `part19`. The gap would have
failed check 4 of §11.2, which is why that check exists.

### 11.6 Still not done at the end of that pass

- **`037` — Vera Bishop, Historical Versions & Archive Source Exports** was advanced in this pass from
  1 part to **4 parts (blocks 1–40, 7,752 B)** and remains `MIGRATED_PARTIAL_CHUNKED` with
  `resume_cursor: 8ac64768-b1c4-477b-ae23-61439e6535ea`. It reads cleanly at `page_size: 10`; it had
  not yet been walked to the end *(finished in §12 — that cursor was consumed, not abandoned)*. Its attachment blocks carry hourly-expiring signed URLs, recorded
  by filename + block id rather than pasted in (a stored signature would be dead within the hour).
- The terminal block of `035` is a **child page with an empty title**
  (`3d3b95cd-bef8-80f0-95af-dd3e7343d49d`). Its content is outside this page's block walk and was not
  followed; `part19` says so in place.

## 12. Pass 6 — row 037 finished to `MIGRATED`, six parts byte-verified (2026-10-25)

### 12.1 What changed

The walk resumed at `8ac64768-b1c4-477b-ae23-61439e6535ea` (block 41) — the exact cursor §11.6 left —
and ran to terminal on the first attempt: **`has_more: false`, `next_cursor: null` at block 58**.

- Parts 1–4 (blocks 1–40) were already on Drive from the previous pass; this pass wrote **parts 5–6**
  (blocks 41–58).
- No chunk clipped. `page_size: 10` was sufficient for the whole page once the signed-URL payload was
  no longer being collected in a single export.
- The manifest cursor was advanced after each chunk, so the transfer stayed resumable throughout.

### 12.2 Verification — 6/6 re-downloaded

| Measure | Value |
|---|---|
| Parts | **6** |
| Blocks | **1–58 (58)** |
| Total bytes | **11,127** |
| Characters (front-matter included) | **11,055** |
| Parts whose downloaded size matches Drive | **6 / 6** |
| Signed S3 URLs stored | **0** |
| Failures | **0** |

Checks: downloaded byte length vs Drive's reported `size`; UTF-8 validity; front-matter consistency
(`part` vs filename, `blocks_in_part` vs range); **contiguity** — ranges tile 1→58 with no gap and no
duplicate range; **chain** — non-null `next_cursor` on every part but the last, `final_part: true` on
the last; and a URL-policy assertion that fails the run if any `X-Amz-Signature` or
`prod-files-secure.s3` string appears. Per-part sizes and SHA-256s are in
[NOTION_037_VERIFICATION.md](NOTION_037_VERIFICATION.md).

**Attachment policy, restated because it is a permanence decision:** the page's twelve attachment
blocks carry signed URLs that expire hourly. They are recorded as **filename + block id**, never as a
pasted URL. A stored signature is a dead link within the hour and a credential in the record for no
benefit; a block id still lets anyone re-fetch the attachment from Notion.

### 12.3 Counts, recomputed from the manifest and the folder listing

| Quantity | Value | Source |
|---|---|---|
| Manifest rows | 196 | CSV row count |
| Migrated rows | **37** | status starts `MIGRATED` |
| — complete | **37** | `MIGRATED` 19 + `MIGRATED_EMPTY` 17 + `MIGRATED_EMPTY_WITH_PROPERTIES` 1 |
| — partial (chunked, resumable) | **0** | none remain |
| Rows re-download byte-verified | **22** | `verified = yes` |
| Rows still `FAILED_*` | **0** | |
| Remaining backlog | **159** | 196 − 37 |
| Content files in `NOTION CONTENT` | **60** | full folder listing |
| Children incl. `_PIPELINE_PROBE.md` | **61** | 60 + probe |

**Gap of 23, fully attributed.** 60 files hold 37 rows because `035` occupies 19 files (18 extra) and
`037` occupies 6 (5 extra): 60 = 37 + 23. No row is missing a file and no file is an unrecorded page.

**Two counts moved in this pass and only two:** `verified` 21 → **22** (037's `verified` column flipped
from `no (partial page)` to `yes`) and the file/children/gap trio 58/59/21 → **60/61/23**. The
migrated total (37), backlog (159) and `FAILED_*` (0) are unchanged, because 037 was already counted
as migrated while partial.

### 12.4 Scope not delivered, deliberately

- **`035`'s terminal child page** (empty title, `3d3b95cd-bef8-80f0-95af-dd3e7343d49d`) was not
  followed. It sits outside that page's block walk and was explicitly out of scope for this pass.
- **No new backlog rows** were started; §C of `NEXT_30.md` is untouched apart from status.
- **Verification scope, stated plainly:** the checks prove transport integrity, structural continuity
  and the URL policy. They do not prove letter-for-letter equivalence to an independent re-render of
  the Notion JSON.
