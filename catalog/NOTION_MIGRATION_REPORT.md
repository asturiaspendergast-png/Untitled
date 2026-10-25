# Notion → Drive migration — reconciliation report

**Date:** 2026-10-25 (turn 2)
**Landing folder:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`
**Manifest:** [NOTION_MIGRATION_MANIFEST.csv](NOTION_MIGRATION_MANIFEST.csv) — 196 rows, now carrying `drive_file`, `drive_id`, `block_count`, `chars`, `verified`

---

## 0. Headline numbers

| Measure | This turn | Cumulative |
|---|---|---|
| Distinct Notion page IDs catalogued | 196 (unchanged) | 196 |
| Pages written to Drive | **21** | **26** |
| Drive children in `NOTION CONTENT` | — | **27** = 26 files + `_PIPELINE_PROBE.md` |
| Files re-downloaded and byte-matched | **6** | 11 |
| Pages refused because the export clipped | 1 | 2 |
| Remaining backlog | — | **170** |

Manifest rows with a `drive_id`: 26. Manifest rows whose status starts `MIGRATED`: 26. Drive files excluding the probe: 26. **All four reconcile exactly.**

Status distribution across the 196 rows: `DEFERRED` 166 · `MIGRATED_EMPTY` 17 · `MIGRATED` 8 · `MIGRATED_EMPTY_WITH_PROPERTIES` 1 · `FAILED_FETCH_404` 1 · `FAILED_OVERSIZE_TRUNCATED` 1 · `OVERSIZE_DEFERRED` 1 · `DEFERRED_EMPTY_BODY` 1.

Of the 26 migrated pages, **18 have no body at all** (`empty: true`; their content lives in database properties). Of the remaining 8, one (`004`) is only an embedded database block and one (`005`) is Notion's own onboarding template, not the owner's writing. **Six carry the owner's authored prose: `001`, `002`, `003`, `014`, `017`, `018`.** This is stated up front because "26 files migrated" would otherwise imply far more prose than exists.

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

## 5. Remaining backlog — 170 pages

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
