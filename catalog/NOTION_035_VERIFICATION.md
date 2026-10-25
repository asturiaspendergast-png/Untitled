# Row 035 — Tommy charter: chunked transfer and byte verification

**Date:** 2026-10-25 (turn 3)  
**Notion page:** `3d3b95cd-bef8-8071-8f6f-c8db334b1661` — *Tommy — Core Identity & Knowledge Mission*  
**Landing folder:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`

`NOTION_GET_PAGE_MARKDOWN` cannot export this page: the response clips mid-payload. The transfer
therefore walks child blocks with `NOTION_FETCH_BLOCK_CONTENTS` at `page_size: 20`, one numbered
part file per chunk, carrying the `next_cursor` forward.

## Result

- Parts: **19**
- Blocks walked: **1–372 = 372**
- Total bytes: **35,148**
- Total characters: **35,017** (front-matter included)
- Terminal state: `has_more: false`, `next_cursor: null` — the page is exhausted
- Manifest: `status=MIGRATED`, `resume_cursor` cleared

## Verification method

Each of the 19 part files was re-downloaded from Drive through `GOOGLEDRIVE_DOWNLOAD_FILE`,
its bytes read in full, and then checked four ways:

1. **Size** — downloaded byte length equals the `size` Drive reports for the file.
2. **Encoding** — content decodes as UTF-8 without error.
3. **Front-matter** — parses, and `part` matches the filename number while `blocks_in_part`
   matches the `block_range` arithmetic.
4. **Chain continuity** — block ranges are contiguous from 1 with no gap or overlap; every part
   except the last carries a non-null `next_cursor`; the last carries `final_part: true`.

The check script is [`artifacts/verify/verify_035.py`](../artifacts/verify/verify_035.py) and the
machine-readable result is [`artifacts/verify/verify_035.json`](../artifacts/verify/verify_035.json).

## Per-part evidence

| Part | Blocks | Bytes | Drive size | Size match | SHA-256 (first 16) |
|---|---|---|---|---|---|
| 01 | 1–20 | 1,858 | 1,858 | yes | `9bebd5a96debbf4f` |
| 02 | 21–40 | 2,522 | 2,522 | yes | `17e420e0b75d7e54` |
| 03 | 41–60 | 2,678 | 2,678 | yes | `1ce794f709dfa105` |
| 04 | 61–80 | 1,895 | 1,895 | yes | `5123a2131f340ffb` |
| 05 | 81–100 | 2,057 | 2,057 | yes | `c445e9c5df47654c` |
| 06 | 101–120 | 1,739 | 1,739 | yes | `0e210288c81ea62b` |
| 07 | 121–140 | 1,420 | 1,420 | yes | `139529211476b0c5` |
| 08 | 141–160 | 1,590 | 1,590 | yes | `cd7177204c049fe9` |
| 09 | 161–180 | 1,473 | 1,473 | yes | `fe1e38086fcc0b8b` |
| 10 | 181–200 | 1,764 | 1,764 | yes | `a46db5f9e5fe14fa` |
| 11 | 201–220 | 1,580 | 1,580 | yes | `7967e3675cd7e82a` |
| 12 | 221–240 | 1,394 | 1,394 | yes | `9676fc3b44625c8d` |
| 13 | 241–260 | 1,634 | 1,634 | yes | `9351424f3922f3eb` |
| 14 | 261–280 | 1,837 | 1,837 | yes | `86265cea3c2af6f0` |
| 15 | 281–300 | 1,844 | 1,844 | yes | `92447890a0242031` |
| 16 | 301–320 | 1,901 | 1,901 | yes | `273439f04f32c150` |
| 17 | 321–340 | 1,966 | 1,966 | yes | `92863a3182c0a5a5` |
| 18 | 341–360 | 2,067 | 2,067 | yes | `56c2f986f605c70e` |
| 19 | 361–372 | 1,929 | 1,929 | yes | `ae532938b55f3af9` |
| **total** | **1–372** | **35,148** | **35,148** | **19/19** | |

## Content completeness

Collating the 19 parts yields sections 1–16 exactly once each (`## 1. Command Summary` through
`## 16. Standard Mission Prompts`), 48 `###` subheadings, and no part with a near-empty body.

## Corrections to earlier reporting

Two errors in the previous turn's summary are corrected here and in
[NOTION_MIGRATION_REPORT.md](NOTION_MIGRATION_REPORT.md):

- **Part count and byte total.** The prior turn reported six parts / 12,749 bytes for blocks
  1–120. That was accurate *for those parts*, but parts 07–12 (blocks 121–240) were written in
  the same pass and not carried into the summary, so the running totals were stale.
  The finished page is 19 parts / 35,148 bytes / 372 blocks.
- **File-vs-row gap.** The gap was written as five when 035 had six parts. With 19 parts the gap
  attributable to 035 is **18**; across the whole folder it is 21, because `037` now spans four part
  files. See the report's count table for the current figures.

## An error made and corrected within this turn

Blocks 341–360 were fetched but not written before the final chunk (361–372) was written and
named `part18`. That left a twenty-block hole and an off-by-one part number. It was caught by
checking block-range contiguity before declaring the row complete: `part18` was overwritten with
blocks 341–360 via `GOOGLEDRIVE_EDIT_FILE` (same file ID, new content) and the terminal chunk
became `part19`. The verification above is what proves the hole is closed — a gap of even one
block would have failed check 4.

The terminal block of the page is a child page with an empty title
(`3d3b95cd-bef8-80f0-95af-dd3e7343d49d`). Its own content is not part of this page's block walk
and is recorded as such in `part19` rather than silently omitted.

