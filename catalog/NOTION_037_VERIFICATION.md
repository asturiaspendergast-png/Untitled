# Row 037 — Historical Versions: chunked transfer and byte verification

**Date:** 2026-10-25 (pass 6)  
**Notion page:** `3ffb95cd-bef8-8149-a506-ca9b5cee9c57` — *Vera Bishop — Historical Versions & Archive Source Exports*  
**Landing folder:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`

This page could not be exported in one call: the response clipped mid-payload inside the signed S3
URLs of its attachment blocks. It was walked instead with `NOTION_FETCH_BLOCK_CONTENTS` at
`page_size: 10`, one numbered part per chunk, carrying `next_cursor` forward.

## Result

- Parts: **6**
- Blocks walked: **1–58 = 58**
- Total bytes: **11,127**
- Total characters: **11,055** (front-matter included)
- Terminal state: `has_more: false`, `next_cursor: null` — the page is exhausted
- Manifest: `status=MIGRATED`, `resume_cursor` cleared

## Attachment convention

Twelve blocks on this page are file attachments whose URLs are signed and expire within the hour.
They are recorded by **filename + block id**, never by pasting the URL: a signature stored at
transfer time is a dead link by the time anyone reads the file, and copying one into a permanent
record would preserve a credential for no benefit. Names, block ids and page order are kept, so
every attachment can still be re-fetched from Notion by id.

Verification asserts this: any occurrence of `X-Amz-Signature` or `prod-files-secure.s3` in any
part fails the run.

## Verification method

Each of the 6 part files was re-downloaded from Drive through `GOOGLEDRIVE_DOWNLOAD_FILE` and then
checked:

1. **Size** — downloaded byte length equals the `size` Drive reports for that file.
2. **Encoding** — content decodes as UTF-8 without error.
3. **Front-matter** — parses; `part` matches the filename number; `blocks_in_part` matches the
   `block_range` arithmetic.
4. **Contiguity** — ranges tile 1→58 with no gap and no duplicate range.
5. **Chain** — every non-final part carries a non-null `next_cursor`; `final_part: true` appears
   only on the last.
6. **URL policy** — no signed S3 URL is stored (above).

The check script is [`artifacts/verify/verify_037.py`](../artifacts/verify/verify_037.py) and the
machine-readable result is [`artifacts/verify/verify_037.json`](../artifacts/verify/verify_037.json).

## Per-part evidence

| Part | Blocks | Bytes | Drive size | Size match | SHA-256 (first 16) |
|---|---|---|---|---|---|
| 01 | 1–10 | 2,467 | 2,467 | yes | `b662d74de01a0b97` |
| 02 | 11–20 | 1,852 | 1,852 | yes | `19c2e41b2ae2fdd4` |
| 03 | 21–30 | 1,795 | 1,795 | yes | `400a2178e4ee8a1f` |
| 04 | 31–40 | 1,638 | 1,638 | yes | `436471d5383dd12f` |
| 05 | 41–50 | 1,666 | 1,666 | yes | `d391c07dc0c54c2f` |
| 06 | 51–58 | 1,709 | 1,709 | yes | `07f00ab54ccd4601` |
| **total** | **1–58** | **11,127** | **11,127** | **6/6** | |

## Content completeness

Collating the parts yields the page's whole structure: archive sections 1–6 (the five-part advanced
work export, the reviewed-script bundle, the reviewed-scripts-to-attention export, the starter
scaffold, Vera Live v4.5/v4.6/v4.7, and the roadmap bundle), section 7 with its export catalog and
six-item verification checklist, the recommended reconciliation sequence, and Archive inventory v2
with its manifest attachment.

## Stopping point and continuation

Parts 1–4 (blocks 1–40) were written in the previous pass and closed at cursor
`8ac64768-b1c4-477b-ae23-61439e6535ea`. This pass resumed exactly there, wrote parts 5–6, and found
the terminal chunk on the first attempt. No chunk was clipped; no range was re-requested.

One transport failure is worth recording: the first verification download timed out inside Python's
`urllib`. Transport was moved to `curl --retry 3 --max-time 90`, all six returned HTTP 200 with the
expected byte counts, and the checks then ran against those bytes. The timeout was a network
artifact, not a content problem — but it is the reason the script has an offline mode.

