# PASS LEDGER AND COVERAGE

**Pass:** 3 (catalog + Notion preservation)
**Date:** 2026-10-25
**Predecessors:** pass 1 (administrative layer, 2026-10-24 AM) · pass 2 (scaffolding + dictionary + maths engine, 2026-10-24 PM)

---

## 1. Why this file exists

The most expensive failure in a project this size is not missing a file. It is **believing the index is complete when it isn't**, then making a decision that assumed it was.

So this ledger separates three things that are easy to blur: what was read, what was listed, and what is merely known to exist. Only the first two earn a row in the master index.

---

## 2. Coverage by area

| Area | Listed | Read | Claim |
|---|---|---|---|
| Drive root | ✅ 6 of 6 | ✅ | complete |
| `BOOK_NOVEL` + 5 layers | ✅ | ✅ structure | complete |
| 25-title novel collection | ✅ | ❌ prose | folders only |
| Book logs (3) + NSFW catalog + Discoveries Log | ✅ | ✅ full | complete |
| QAZ Academy scaffold | ✅ | ✅ structure | complete |
| `10_LIVING_TREE` | ✅ | ❌ | folders only |
| `Art and apk`, `rectified arcane rpg` | ✅ | ❌ | folders only |
| `Base` (38 entries) | ✅ | partial (13 Docs read in pass 1) | partial |
| All `.md` files | ⚠️ first 100 alphabetical | 5 read in full | **partial** |
| All `.html` files | ⚠️ first 100 alphabetical | 0 read in full | **partial** |
| All folders | ⚠️ first 50 | — | **partial** |
| `VBProject` 00–19 | ❌ | ❌ | not started |
| `VBStruct`, `scaffolding VB` | ❌ | ❌ | not started |
| `QUARANTINE` bodies | ❌ | ❌ | not started |
| `large_dumps` | ❌ | ❌ | not started |
| `duplicates_superseded` | ❌ | ❌ | not started |
| `alchamystic@gmail.com` corpus | ❌ | ❌ | not started |
| ~200 creative-writing Google Docs | ❌ | ❌ | not started |
| Notion primary workspace | ⚠️ ~60 pages indexed, 2 read | 2 read | **partial** |
| Notion Sections 01–26 | ⚠️ 7 titled, 0 read | 0 | **partial** |
| Notion second workspace | ✅ 9 of 9 | 1 read | complete |
| Grok workspaces | ❌ | ❌ | not started |
| Four multi-GB archives | ❌ | ❌ | not started |

Legend: ✅ done · ⚠️ partial · ❌ not started.

---

## 3. The hard limit, stated plainly

Every Drive and Notion record must pass through the session's working context, and both APIs truncate a single response somewhere above ~90 records. A folder-by-folder walk of ~1,500–3,000 objects is therefore a multi-pass job **by construction** — not a matter of trying harder.

Estimating the remainder honestly:

| Work | Calls (approx) | Passes |
|---|---|---|
| Folders, pages 2–N (50/page) | 4–8 | 1 |
| Files, non-folder, all pages | 20–40 | 2–3 |
| `VBProject` 00–19 deep walk | 15–25 | 1–2 |
| Notion specification layer (21 pages) | 21 | 1 |
| Notion state layer (11 pages) | 11 | 1 |
| Notion databases → CSV (6) | 6 | 1 |
| Notion Sections 01–26 | 26 | 1 |

Roughly **6–9 further passes**, or one long session per area. That is the real shape of the job.

---

## 4. How to resume — exact procedure

**Files, part 2 onward:**

```
q       = "mimeType = 'text/markdown' and trashed = false"
fields  = "nextPageToken,files(id,name,size,parents)"
pageSize= 50
orderBy = "name"
```

Page 1 was consumed this pass (alphabetical, cut mid `02_Chapter…`). Re-issue without `pageToken`, then follow `nextPageToken`; do **not** try to store the token across sessions — re-derive it, it is cheaper than debugging a stale one.

**Folders, part 2 onward:** same pattern with
`q = "mimeType = 'application/vnd.google-apps.folder' and trashed = false"`.

**Writing results back:** `GOOGLEDRIVE_CREATE_FILE_FROM_TEXT` (≤10 MB, text only). Verified working this pass. Binary files cannot use it — `UPLOAD_FILE` still requires a pre-staged object and is not a viable path for locally produced files.

**Reading a file's body without burning context:** `GOOGLEDRIVE_DOWNLOAD_FILE` returns a signed URL; `curl` it in the terminal and process with a script. This is how the three book logs were read this pass and it is the only scalable read path.

---

## 5. Corrections to earlier passes

| Earlier claim | Correction |
|---|---|
| *"New files cannot be uploaded to Drive — there is no content-upload path"* (pass 2, §5.1) | Wrong as of now. `CREATE_FILE_FROM_TEXT` writes text files directly. `UPLOAD_FILE` still fails for local files. |
| *"Drive root holds 5 entries"* (pass 1) | 6 as of this pass — `NOTION CONTENT` added. |
| *"deep trees remain unenumerated"* (pass 1) | Still true for `VBProject`/`VBStruct`/`QUARANTINE`, but the novel collection, book logs, QAZ Academy and the HTML corpus are now enumerated. |

---

## 6. Open decisions inherited — none resolved here

These are the owner's calls and were deliberately not pre-empted:

| ID | Decision | Why it blocks |
|---|---|---|
| R-01 | `VBStruct` vs `scaffolding VB` | building on the wrong Vera base duplicates months of work |
| R-02 | what `Base` becomes | personal/legal material must not land in a project tree |
| R-03 | QAZ nested vs promoted | two different QAZ scopes keep getting conflated |
| R-05 | README family (7 copies) | may discard a distinct document |
| R-07 | novel consolidation | merging buckets can separate a manuscript from its versions |
| R-08 | empty folders | low risk, still the owner's call |

New this pass:

| ID | Decision |
|---|---|
| R-10 | Does Notion remain the authoring surface, with Drive as archive? Without an answer, copying creates a second source of truth. |
| R-11 | Which of each duplicated Notion pair is canonical (Reference State Projection Implementation; Integration Contract)? |
| R-12 | Are Notion Sections 01–26 a mirror of `math_engine/`, a superset, or an independent attempt? |

---

## 7. Invariants held by this pass

1. **Nothing deleted.** Zero items trashed.
2. **Nothing moved or renamed.** The only structural change is one new folder.
3. **Nothing overwritten.** All new files are new.
4. **No content invented.** Unverified rows say `UNSCREENED` / `NOT_ENUMERATED` / `UNKNOWN`.
5. **No mature text reproduced.** The rating index and screener carry coordinates only — verified with a canary string that does not appear in any output.
6. **Every claim traceable** to a Drive ID, a file size, or a governing document named inline.

---

## 8. Definition of done for the whole catalog

The index is complete when, for every object in both accounts:

- it has a row with a stable ID and a parent;
- its status is `ENUMERATED`, not `MAPPED`;
- any duplicate is hash-verified, not size-assumed;
- any mature rating has a chapter and a line range;
- and the count in the ledger matches the count the API returns.

Until then, this file is the honest measure of the gap — not the master index's row count.
