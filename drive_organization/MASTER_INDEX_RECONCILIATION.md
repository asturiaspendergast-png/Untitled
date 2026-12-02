# Two files called `MASTER_INDEX.md` — what each one is, and which wins

> **Historical reconciliation (2026-10-29).** Current status: [documentation/01_PROJECT_REGISTER.md](../documentation/01_PROJECT_REGISTER.md).


**Read:** 2026-10-29, both downloaded from Drive and hashed locally. Nothing was
written to Drive.

| | A — hierarchy copy | B — catalog copy |
|---|---|---|
| Path | `STITCHREAPER OS HIERARCHY/MASTER_INDEX.md` | `00_MASTER_CATALOG/00_MASTER_INDEX.md` |
| ID | `1MV3We6Jnktsf_ah97JgmQF5b6YAyf_1i` | `1jlqqB_Wc-trBpZKYueMNYFlFRy2e6PaB` |
| Size | 10,792 B | 10,556 B |
| SHA-256 | `f37842f27c41…542073c` | `db34b9efebc9…34d6c6cbd` |
| Modified | 2026-10-06 02:34 | 2026-10-25 04:42 |
| Title | `MASTER INDEX — Kat (root)` | `MASTER INDEX CATALOG — Drive + Notion` |
| Shape | project map + session log, no IDs | record inventory, status vocabulary, IDs |

## They are not two versions of one document

Their section lists do not overlap at all, which is the proof:

**A holds** §0 scaffold, §1 Vera Bishop, §2 QAZ, §3 StitchReaperOS / Stitch Shell,
§4 NetHeartz and other creative writing, §5 Mitosis Amusamentum, §6 Lerk,
§7 RicHybrid, §8 RPG engine, the `GROK_log` convention, and a dated **session log**
(2026-09-26 → 2026-10-04).

**B holds** §0 a status vocabulary (`ENUMERATED` / `MAPPED` / `NOT_ENUMERATED` /
`UNRESOLVED`), §1 the Drive root, §2 `BOOK_NOVEL`, §3 the 25-title novel
collection, §4 origin layers, §5 ChatGPT exports, §6 QAZ Academy, §7 the scaffold,
§8 legacy and archive, §9 the duplicate registry, §10 the Notion gap, §11 what the
pass changed, §12 what was and was not enumerated.

A answers *why does this project exist and what did a session change*. B answers
*where exactly does this record live and how confident is the row*. Neither
contains the other's content, so **neither supersedes the other** and merging them
into one file would produce a document that is two documents.

What they genuinely share is one filename — and that is the defect worth fixing.

## Where they contradict each other, and the tree

| Claim | Held by | 2026-10-29 reading |
|---|---|---|
| "a full 20-layer folder hierarchy … `00_CONTROL` through `19_LEGACY_AND_ARCHIVE`" | A §0, B §1 | **21 layers**, `00`–`20_QAZ_ACADEMY` |
| root holds 6 entries | B §1 (repo copy) | **10** |
| root holds 7 entries incl. `BOOK_NOVEL` | B §1 (Drive copy) | 10, and `BOOK_NOVEL` is not one of them |
| `BOOK_NOVEL` at Drive root | B §1 (Drive copy only) | lives under `01_ANDROID_HOST/storage/BOOKS_AND_NOVELS/` |
| "All currently empty except `08_VERA_BISHOP`" | A §0 | `08_VERA_BISHOP` is five buckets, `20_QAZ_ACADEMY` has 8 children, `10_LIVING_TREE` sits inside `02_LIVING_TREE` |
| QAZ "lives in QAZ folders" (zips) | A §2 | also `20_QAZ_ACADEMY` in the scaffold, created 2026-10-24 |
| "one **living** map … extend this file" | A purpose line | last written 2026-10-06; session log ends 2026-10-04 |
| 25 novel titles | A/B | unchanged, not re-verified this pass |

B also exists twice: the Drive copy is an **earlier state of the repo file**
`catalog/00_MASTER_INDEX.md` (314 lines), which has since gained §9b, the
`08_VERA_BISHOP` consolidation notes and the QAZ migration table. The Drive copy
still lists `BOOK_NOVEL` at root, so it predates the move it describes elsewhere.

## The authority split, stated once

| Question | Authority |
|---|---|
| Where does a record live — ID, parent, size | `drive_organization/DRIVE_INVENTORY.md` (admin layer, 2026-10-29); `catalog/00_MASTER_INDEX.md` (deep trees) |
| Why does a project exist, what did a session change | A — the hierarchy document |
| Is the code built, at what version | [documentation/01_PROJECT_REGISTER.md](../documentation/01_PROJECT_REGISTER.md); per-package `VERSION` files (historical: `catalog/RATIFICATION_2026-10-25.md`) |
| Is two files the same file | `catalog/00_MASTER_INDEX.md` §9 + `QAZ_AND_SCRIPT_MIGRATION.md` §5.2 |

## What would fix it — owner actions, none performed

1. **Rename A** to something that says what it is, e.g.
   `PROJECT_MAP_AND_SESSION_LOG.md`. It is a project map with a session log, not an
   index of records; the name collision is the entire problem. Reversible by
   renaming back.
2. **Replace B** with the current `catalog/00_MASTER_INDEX.md`. The Drive copy is
   already behind its own canonical copy. Drive keeps prior versions.
3. **Extend A's session log** with 2026-10-24, 10-25 and 10-29. The document
   instructs "extend this file; don't replace it", and has not been extended since
   2026-10-04 — three reorganisations, a root change and this reconciliation are
   missing from the one place that records what a session did.

## What was applied on 2026-10-29, and what was refused

| Action | State | Evidence |
|---|---|---|
| 1. Rename A | **done** | `GET_FILE_METADATA` on `1MV3We6J…` returns `PROJECT_MAP_AND_SESSION_LOG.md`; bytes unchanged |
| 2. Replace B | **refused** | `EDIT_FILE` returned HTTP 403; `00_MASTER_CATALOG/00_MASTER_INDEX.md` is still 10,556 B and still lists `BOOK_NOVEL` at root |
| 3. Extend the session log | **done, as a continuation file** | `SESSION_LOG_2026-10-24_TO_2026-10-29.md` created in the hierarchy folder |

Why 3 is a new file rather than an append: the content tool replaces a file's whole
body. Appending four entries to a 10,792 B document therefore means retyping the
document, and a retyped document is one that quietly loses a paragraph. A
continuation file cannot corrupt what it continues, and it names the file it
continues in its first line.

What 2 needs: this connection can rename (metadata writes succeed) but content
replacement is refused. Either re-authorise with file-content write, or upload
`catalog/00_MASTER_INDEX.md` from the repo in the Drive UI. Until one of those
happens the Drive copy stays stale — and its own header already says the canonical
copy lives in the repo, so the damage is a reader's confusion, not a lost record.
