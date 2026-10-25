# Notion → Drive migration — reconciliation report

**Date:** 2026-10-25
**Landing folder:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`
**Manifest:** [NOTION_MIGRATION_MANIFEST.csv](NOTION_MIGRATION_MANIFEST.csv) — one row per distinct page

---

## 1. The honest headline

**5 pages were migrated and verified. 191 distinct pages were catalogued but not copied.**

This is not the end-to-end migration that was asked for. The blocker is not policy and not permissions — it is throughput. Every Notion record has to pass through this session's working context twice (once on export, once on upload), and the corpus contains pages far larger than a single tool response can carry. A faithful copy of all 191 remaining pages is a multi-session job.

What this pass *did* deliver is the thing that has been missing across previous attempts: a **deduplicated, per-page inventory with stable page IDs**, plus the discovery of *why* previous "read everything" passes kept failing.

---

## 2. Page counts — and why the obvious number is wrong

| Measure | Count |
|---|---|
| Account 1 (`notion_unform-nobody`) — slots returned by paginated search | 211 |
| Account 2 (`notion_mighty-purga`) — slots returned | 10 |
| **Total slots returned** | **221** |
| Duplicate slots (same page ID returned in two windows) | 35 |
| **Distinct page IDs** | **186 + 10 = 196** |
| Migrated and verified | 5 |
| Catalogue-only (deferred) | 191 |

### 2.1 The pagination defect

`NOTION_SEARCH_NOTION_PAGE` was paged with explicit `page_size` + `start_cursor`, and the totals reconcile arithmetically (`25+25+25+25+25+25+10+20+20+11 = 211`, `has_more:false` on the last page). That reconciliation is real, and it is still not a page count, because **the cursor repeats windows**.

Three independent pieces of evidence:

1. **A whole window repeated.** The window opened at cursor `3d4b95cd-bef8-81a4-...` returned 25 slots whose IDs were identical to the window opened at `3d5b95cd-bef8-81eb-...` — all 25, including *Phase 4 Pilot Node — Order of Operations*, *Section 07 — Sets…* and *Module 004*. That is 25 duplicate slots in a row.
2. **A cursor did not resume where it left off.** Re-reading from the very beginning produced a second window ending at `3d4b95cd-bef8-8143-a620-feb74e19e431`, whereas the same logical page in the first pass had ended at `3d4b95cd-bef8-81e6-8537-d68ac275489f`. Different tail, same nominal position.
3. **Tie-heavy sort key.** The sort is `last_edited_time` ascending, and large blocks of pages share byte-identical timestamps (e.g. the seven template task rows all `2026-08-27T22:10:00Z`; many QAZ rows all `2026-09-08T00:00:00Z`). Cursor pagination over a non-unique sort key is not stable, which is exactly the observed behaviour.

**Consequence:** the 196 distinct IDs are a **floor, not a proof of completeness**. Because a window can repeat, a window can also skip. Any statement of the form "Notion contains exactly N pages" derived from this API is unsupported. Previous passes that reported a confident total were most likely reporting a pagination artifact.

The deterministic fix — not attempted here — is to stop enumerating via search: query each database with `NOTION_QUERY_DATABASE` (rows are then returned per database, not via the unstable global cursor) and walk `NOTION_FETCH_BLOCK_CONTENTS` down from each workspace-root page. Databases identified so far, which bound the work:

| Database | Owner | Approx. rows seen |
|---|---|---|
| `3c9b95cd-bef8-809e-9cd8-c2c6bff191ac` | Account 1 to-do template | 7 |
| `72c45c63-1f8e-4ac4-86cc-4ddc97fba042` | Vera module archive (001–210) | 25+ seen, 210 expected |
| `3ba0686f-893a-40d7-b6de-18056571440e` | QAZ learner-state test | 2 |
| `ec16a140-7bf6-4f0e-9945-181b6c0bb0f6` | QAZ typed dependency edges | 14 |
| `8e05e4a6-458d-4926-b28f-45ab196e733d` | QAZ event ledger | 11 |
| `d3220ff8-c9bb-4a59-8fbb-9794f5b4fc08` | Vera long-horizon platform | small |
| `3e8921ce-b069-8080-957b-e979e0073761` | Account 2 to-do template | 6 |
| `3e8921ce-b069-8036-9104-d693bc374c18` | Account 2 book catalog | ≥1 |
| `d3d921ce-b069-82df-b0d8-014512d331ec` | Account 2 people | 1 |
| `d3db95cd-bef8-82df-b0d8-014512d331ec` | Account 1 people | 1 |

`72c45c63-…` matters most: the module archive claims 210 modules but only ~25 were surfaced by search. That single database probably accounts for most of the missing pages, and it is the reason 196 must not be read as the total.

---

## 3. What was migrated

All five were exported with `NOTION_GET_PAGE_MARKDOWN` (one call, `truncated:false`, `unknown_block_ids:[]`) and written with `GOOGLEDRIVE_CREATE_FILE_FROM_TEXT` as native `text/markdown`.

| # | Drive file | Notion page | Bytes |
|---|---|---|---|
| 001 | `001_A1_bishop-project-qaz.md` | `3d3b95cd-bef8-814d-9870-d20f46459299` — Bishop: Project QAZ (the QAZ spine, links ~60 children) | 19,037 |
| 002 | `002_A1_vera-bishop-source-recovery-roadmap-ledger.md` | `3cab95cd-bef8-81fe-b51f-cf0abf73af6b` — Vera source recovery ledger | 11,591 |
| 003 | `003_A1_qaz-reference-state-projection-implementation-v1.md` | `3d5b95cd-bef8-813d-9a75-ea02587ef037` — QAZ reference state projection impl | 3,846 |
| 004 | `004_A2_to-do-list.md` | `3e8921ce-b069-809f-a18a-c40a31a6308f` — Account 2 To Do List | 889 |
| 005 | `005_A2_welcome-to-notion.md` | `3e8921ce-b069-80e4-8113-f66a154f7a7e` — Account 2 Welcome (Notion template) | 1,448 |

Each file carries YAML front-matter with `notion_page_id`, account, workspace, title, parent chain, created/last-edited, source URL, render method, `truncated`, `unknown_block_ids`, and the migration date.

### 3.1 Verification — 5/5, by re-download

The folder was listed (`GOOGLEDRIVE_FIND_FILE`, scoped to the folder) and every file was downloaded again via `GOOGLEDRIVE_DOWNLOAD_FILE`, fetched from the returned staging URL, and compared byte-for-byte against what was uploaded:

| File | Drive `size` | Re-downloaded bytes | Front-matter `notion_page_id` present | Match |
|---|---|---|---|---|
| 001 | 19037 | 19037 | ✅ `3d3b95cd-bef8-814d-…` | ✅ |
| 002 | 11591 | 11591 | ✅ `3cab95cd-bef8-81fe-…` | ✅ |
| 003 | 3846 | 3846 | ✅ `3d5b95cd-bef8-813d-…` | ✅ |
| 004 | 889 | 889 | ✅ `3e8921ce-b069-809f-…` | ✅ |
| 005 | 1448 | 1448 | ✅ `3e8921ce-b069-80e4-…` | ✅ |

Folder child count = **6** (5 migrated files + the pre-existing `_PIPELINE_PROBE.md` from the prior pass) = manifest rows marked `MIGRATED` (5) + 1 probe. The probe is deliberately left in place and is not a Notion page.

---

## 4. Failures, with exact errors

| Page | Error | Status |
|---|---|---|
| `3d4b95cd-bef8-8115-b5b7-f3bfe5944e6e` — *Scheduling & Workload Model v1* | `Page not found (404): Could not find page with ID: 3d4b95cd-bef8-8115-b5b7-f3bfe5944e6e. Make sure the relevant pages and databases are shared with your integration "Freebuff".` | **FAILED** — appears in search results, cannot be fetched. Not marked migrated. |
| `3d3b95cd-bef8-8071-8f6f-c8db334b1661` — *Tommy — Core Identity & Knowledge Mission* | Export succeeded but the response exceeded the transport limit and was clipped mid-sentence (`…when Vera explicitly communicates a durable prefere`). | **NOT MIGRATED** — a clipped copy would be a silently corrupt file, so none was written. |
| `3e8921ce-b069-80a0-91c9-f2785c3900ad` — *HACKERS DELIGHT…* (A2) | Row body is empty; the content lives in database properties, which were not expanded for this row. | **DEFERRED_PROPERTIES_ONLY** |
| `81d921ce-b069-83ce-9f6e-013bc646f095` — *Vera Bishop* (A2 row) | `markdown: ""`, `truncated:false` — genuinely empty body. | **DEFERRED_EMPTY_BODY** |

The 404 is worth flagging on its own: a page that search lists but the integration cannot open is invisible to any export pass that trusts search results. It is the second known instance of search and retrieval disagreeing (the first being the duplicate/skipped windows in §2.1).

---

## 5. What the corpus actually contains

All ten Account 2 pages are Notion's own onboarding template — six placeholder task rows, a blank *Vera Bishop* row, a *To Do List* whose body is only an embedded database block, *Welcome to Notion!*, and one book-catalog row whose body is empty. **Account 2 holds no authored content.** Migrating it fully is cheap and largely pointless; its only real artifact is the *HACKERS DELIGHT* row's properties.

Account 1 (`notion_unform-nobody`, "Vera Bishop's Space") is the real corpus, and it is dominated by three families:

1. **The QAZ engine** — hub `Bishop: Project QAZ`, then a version chain from *Master Hierarchy v1* → *Master Architecture v2* → *Reference & Provenance v1.2* → *Master Hierarchy Reconstruction v1.9* → *CI-01…CI-08* lesson packs → *Domain I* branch status v2.6.0/v2.7.0/v2.7.2/v2.8.0/v2.9.0. Most of these are **iterative regenerations of the same documents**; copying all of them would archive nine drafts of one page. This is the same duplication pattern already found in the Drive HTML corpus.
2. **The Thomas Compendium** — hub `THE THOMAS COMPENDIUM` plus Sections 01–16, 25–34, in two generations (`[RECONSTRUCTION]` on workspace root, `[RECONSTRUCTION / EXPANDED EDITION v2.0]` under the Compendium). Two live copies of the same section set with different parents.
3. **The Vera Bishop source archive** — a 001–210 module ledger, the recovery ledger, Build 211, and the archive/historical-version pages.

Genuine duplicate titles seen (all preserved as separate pages, none merged):

- *QAZ Reference State Projection Implementation v1* — `3d5b95cd-…-813d-…` and `3d5b95cd-…-819e-…`
- *QAZ Integration Contract & Schema Validation v1* — `3d5b95cd-…-8153-…` and `3dcb95cd-…-81fe-…`
- *QAZ Roadmap → Method → Assessment Integration v1* — `3d5b95cd-…-81f7-…` and `3d5b95cd-…-81af-…`
- *Section 06 — Variables…* — `3c9b95cd-…-81a7-…` and `3f7b95cd-…-8179-…`
- *Vera Bishop*, *To Do List*, *Welcome to Notion!* — one page per account, two accounts

---

## 6. How to resume

Deterministic order, cheapest first. Nothing here needs credentials beyond the connected integration.

1. **Fix the enumeration first.** `NOTION_QUERY_DATABASE` on `72c45c63-1f8e-4ac4-86cc-4ddc97fba042` (Vera module archive, 210 modules expected, ~25 seen). Until that database is enumerated, no page total is knowable.
2. **Deduplicate before copying.** For each version family above, migrate the highest version only and record the others as `SUPERSEDED_BY <id>` — copying v2.6.0, v2.7.0, v2.7.2, v2.8.0 and v2.9.0 preserves nothing and buries the live document.
3. **Page large exports.** For pages that exceed one response, walk `NOTION_FETCH_BLOCK_CONTENTS` (100 blocks/page) and assemble the file block-by-block instead of trusting one export. `Tommy — Core Identity…` is the first one that needs this.
4. **Retry the 404 with `NOTION_RETRIEVE_PAGE`** to distinguish "not shared" from "deleted".
5. Migrate one page per call pair, in batches of five, and re-verify by re-download as in §3.1. Do not batch more than five exports between writes — the responses are large and a mid-batch clip silently corrupts the file.

### On the R/XXX content question

Nothing in this pass touched manuscript prose, so no rating work was needed here and none was done. The discipline already established stands and was followed: repo files carry IDs, titles and counts only — **no extracted page text is committed to this repo**. The five full texts live only in Drive. When manuscript pages are migrated, the same split applies: `S0–S4` sexual-explicitness and `V0–V4` violence as two independent axes, with line/page coordinates rather than quoted lines, so a horror scene cannot be filed as erotica. No false flags were asserted or resolved in this turn.
