# Next 30 — sequenced backlog

> **Historical Drive/Notion queue — not repo work sequence.** Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).

**Created:** 2026-10-25. **Last audited:** 2026-11-17. **Basis:** `NOTION_MIGRATION_REPORT.md`,
`NOTION_ARCHIVE_INDEX.md`, `drive_organization/REVIEW_QUEUE.md`, and the outstanding work named
in the mission.

Status key: `DONE` verified this repo/pass · `PARTIAL` inventory done but the stated exit test is
not · `OPEN` not started · `BLOCKED` needs a decision or a permission the tools do not have ·
`AWAITING USER DECISION` the owner must choose before work can proceed.

## Awaiting the user (do not resolve unilaterally)

Two items are the owner's call, not the agent's. They are flagged in place below and no work has been
done on either:

- **R/XXX rating aggressiveness** (section E, items 21–25) — how aggressively the screener should flag
  borderline material, and therefore how large the false-flag register will be.
- **The seven Notion onboarding/template pages** (item 13) — whether they count as corpus to migrate,
  or as workspace furniture to exclude explicitly.

Grouped by what unblocks the most downstream work, not by size.

## A. Oversize Notion transfer (the chunked path)

The path is proven **and both known oversize pages are transferred**. `NOTION_GET_PAGE_MARKDOWN` has
no line range, so transfer runs on block children at `page_size` 5–20 with `next_cursor`.

| # | Item | Status |
|---|---|---|
| 1 | Transfer **Tommy — Core Identity & Knowledge Mission** (`3d3b95cd-…-8071-8f6f-c8db334b1661`) chunk by chunk | **DONE** — walked to exhaustion: 19 parts, blocks 1–372, **35,148 B**, `status=MIGRATED`, cursor cleared; all 19 parts re-downloaded and size-matched (report §11) |
| 2 | Transfer **Vera Bishop — Historical Versions & Archive Source** (`3ffb95cd-…-8149-a506-ca9b5cee9c57`) | **DONE** — walked to exhaustion: 6 parts, blocks 1–58, **11,127 B**, `status=MIGRATED`, cursor cleared; all 6 parts re-downloaded and size-matched (report §12) |
| 3 | Transfer **Vera Complete Documentation archive** and **Build 211 Implementation Record** | OPEN |
| 4 | Define the part-file convention `NNN_A1_<slug>_partNN.md` and the `PARTIAL` manifest status with a resumable `next_cursor` column | **DONE** — convention in use; manifest has `parts` + `resume_cursor` columns |

## B. Rows currently in a failed or unresolved state

| # | Item | Status |
|---|---|---|
| 5 | Classify `3d4b95cd-…-8115-b5b7-f3bfe5944e6e` (**Scheduling & Workload Model**) — currently `FAILED_FETCH_404` | **DONE** — the 404 was transient; re-fetched clean and migrated as `036` (4,811 B, verified) |
| 6 | Write `81d921ce-…` (**Vera Bishop**, A2, empty body) as an honest stub | OPEN |
| 7 | Resolve any row sitting in a non-actionable status | **NO `FAILED_*` ROWS REMAIN** — `FAILED_FETCH_404` and `FAILED_OVERSIZE_TRUNCATED` are both closed |

## C. Remaining Notion corpus (159 rows)

> Backlog recomputed from the manifest at the end of the last pass: 196 − 37 migrated = **159**.
> This heading previously said 162; the figure is derived, not remembered.

| # | Item | Status |
|---|---|---|
| 8 | Migrate Thomas Compendium **Sections 01–26** (Sections 27–34 are done) | OPEN |
| 9 | Migrate the **Vera 001–210 module ledger** rows | OPEN |
| 10 | Migrate the **QAZ Specification series** (Master Hierarchy, Architecture, Four Catalog, the twelve `… Specification v1` pages) | OPEN |
| 11 | Migrate the **Vera Master Recovery Ledger v1.1** and the module archive records | OPEN |
| 12 | Migrate the three **curriculum unit nodes** (00–02) | OPEN |
| 13 | Migrate the seven Notion onboarding/template pages, or decide explicitly to exclude them as non-corpus | **AWAITING USER DECISION** — corpus or furniture; untouched |
| 14 | Settle the **corpus boundary**: page the QAZ hub's child blocks to exhaustion and state M, the intersection, and the true backlog | OPEN |

## D. Drive organisation and the master index

| # | Item | Status |
|---|---|---|
| 15 | Inventory `BOOK_NOVEL` and its four subfolders; record what is actually there | **DONE** — five layers and the Discoveries Log recorded in [`DRIVE_INVENTORY.md`](../drive_organization/DRIVE_INVENTORY.md) §4.1 and `areas.json` area `01_book_novel` |
| 16 | Build the **master index `catalog.md`** covering every top-level Drive file and folder with IDs | **DONE** — [`00_MASTER_INDEX.md`](00_MASTER_INDEX.md) lists the live root and per-area IDs; root rechecked 2026-11-17 |
| 17 | Establish the **`metadata.md`-beside-each-folder** convention and generate v1 | **DONE** — ten [`metadata.md`](metadata/) files generated from `areas.json`; the generator's `--check` mode covers drift |
| 18 | Build a **duplicate registry** for Drive (name + size + parent) covering the known repeated trees | **DONE** — registry in [`00_MASTER_INDEX.md`](00_MASTER_INDEX.md) §9 and `DRIVE_INVENTORY` §6; most groups remain size-confirmed rather than hash-verified |
| 19 | Inventory **shared-with-me** content separately from owned content | **DONE (folder level)** — six top-level folders from six external owner accounts recorded in `DRIVE_INVENTORY` §7; the large `Afile` and `Tfile` trees are not recursively enumerated |
| 20 | Update `drive_organization/DRIVE_INVENTORY.md` to include `NOTION CONTENT` and the new catalog files | **DONE** — `DRIVE_INVENTORY` records `NOTION CONTENT` in §4.3 and the catalog artifacts in §8 |

## E. Original books and novels — logging and rating

The disclaimer matters: some originals are R to XXX. The goal is a *citation index*, not a
rewrite and not removal.

| # | Item | Status |
|---|---|---|
| 21 | Locate and list every original manuscript file by title with its Drive ID and size | OPEN |
| 22 | Record per-work status honestly: complete / partial / fragment / reconstruction | OPEN |
| 23 | Define the rating index record: `work → page → line range → rating → reason`, so edits can be made by citation without the text leaving Drive | OPEN |
| 24 | Run the coordinate screener over candidate manuscripts and record hits **as coordinates only** — no manuscript prose in the repo | **AWAITING USER DECISION** — depends on the rating-aggressiveness choice; untouched |
| 25 | Build the **false-flag register**: entries the screener marked that are not actually sexual or explicit, with the reason for the override | OPEN |

## F. The rest of the material

| # | Item | Status |
|---|---|---|
| 26 | Enumerate the **ChatGPT HTML exports** and classify by context (which project, which purpose) | **DONE** — [`CHATGPT_HTML_CLASSIFICATION.md`](CHATGPT_HTML_CLASSIFICATION.md) separates conversations, tutorials, front-ends and product artifacts |
| 27 | Inventory the **Grok workspaces** and identify which are program-shaped versus prose-shaped | **PARTIAL** — folder enumerated 2026-11-17: 16 ZIPs + 1 Python script, 1,463,715,824 bytes; archive contents remain unopened, so the program/prose classification is still not made |
| 28 | Convert one **Grok workspace → Python** as a pilot, with tests, before converting in bulk | OPEN |
| 29 | Convert one **Grok workspace → C++** as a pilot, same discipline | OPEN |
| 30 | Publish a single **status surface**: migrated count, verified count, backlog count, open decisions — regenerated from the manifest rather than hand-written | **DONE** — [`STATUS.md`](STATUS.md) is generated by [`scripts/catalog_status.py`](../scripts/catalog_status.py): 196 rows, 37 migrated, 22 byte-verified, 159 backlog, 2 owner decisions |

## Rules that govern every item above

- Nothing is described as migrated unless a Drive file ID exists and its bytes were compared.
- `char_count` is measured, never estimated. `block_count` is `unknown` unless block-walked.
- No manuscript prose goes into this repository. Coordinates, IDs and ratings only.
- A page whose export clips is not written as if complete.
- Uncertainty is recorded, not resolved by guessing.
