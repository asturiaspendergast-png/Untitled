# NOTION ARCHIVE INDEX

**Workspaces:** `notion_unform-nobody` (primary corpus, 186 distinct pages seen) · `notion_mighty-purga` (10 pages, template-only — no authored content)
**Landing folder in Drive:** `NOTION CONTENT` — `1Cqh0vZ08osrgXiof8DSP7h1l0sLZGRtt`
**Write path:** verified. `GOOGLEDRIVE_CREATE_FILE_FROM_TEXT` produced `_PIPELINE_PROBE.md` (`1DEKVkagLxcIZ3FBe5M9Y9NfnOMAkRnBV`) inside that folder.

---

## 0. Migration status — 2026-10-25

Per-page inventory: **[NOTION_MIGRATION_MANIFEST.csv](NOTION_MIGRATION_MANIFEST.csv)** (196 distinct page IDs, one row each).
Reconciliation and failure log: **[NOTION_MIGRATION_REPORT.md](NOTION_MIGRATION_REPORT.md)**.

| | Count |
|---|---|
| Distinct pages catalogued | 196 (186 A1 + 10 A2) |
| Migrated to `NOTION CONTENT` | **37** (37 complete, none partial) |
| — of those, re-download byte-verified | 22 |
| — of those, carrying authored prose (rest are empty-bodied DB rows) | not re-audited this pass — see report §0 |
| Remaining backlog | **159** |
| Rows in a failed state | **0** |

Turn 3 (2026-10-25) added eight **substantive** pages — Sections 27–34 of the mathematics notation corpus, `027`–`034`. They are the first migrated pages that are real content rather than stubs: each has a mission statement, numbered notation entries, a symbol-collision table and a 17–29 entry master index. All eight re-downloaded byte-exact (see report §8.3).

Drive child count is **61 = 60 files + `_PIPELINE_PROBE.md`**. Manifest rows with a `drive_id`: **37**. They differ by **23** because `035` (the Tommy charter) is split across **19** part files (1 row + 18 extra) and `037` (Historical Versions) across **6** (1 row + 5 extra): 60 = 37 + 23. Subtract the extra parts of split pages before comparing files to rows, or the count will read as 23 phantom pages. Re-derive both numbers after any transfer; do not carry them forward by hand.

**Pass 3 (2026-10-25):** the chunked transfer ran for real. Tommy charter parts 1–2 (`035`, blocks 1–40 of an unfinished page) are written with a stored `resume_cursor`; `036` Scheduling & Workload Model was recovered from a transient 404 and verified. **Pass 4:** `035` extended to six parts covering blocks 1–120. Historical Versions was reclassified out of `FAILED_OVERSIZE_TRUNCATED` — the page walks fine at `page_size: 10` — and now has part 1 written. **Pass 5:** `035` walked to exhaustion and **finished** — 19 parts, blocks 1–372, 35,148 bytes, `status=MIGRATED`, `resume_cursor` cleared; all 19 parts re-downloaded and size-matched (report §11, [NOTION_035_VERIFICATION.md](NOTION_035_VERIFICATION.md)). **Pass 6:** `037` Historical Versions walked to exhaustion and **finished** — 6 parts, blocks 1–58, 11,127 bytes, `MIGRATED`, cursor cleared, all six parts re-downloaded and size-matched; its twelve attachment URLs are stored as filename + block id, never as expiring signatures (report §12, [NOTION_037_VERIFICATION.md](NOTION_037_VERIFICATION.md)). **No page is mid-transfer. Zero rows carry a `FAILED_*` tag.** Report §0 and §12 carry the current counts.

**The 196 is a floor, not a total.** Paginated search returned 221 slots containing only 196 distinct IDs: one entire 25-slot window repeated verbatim, and a cursor did not resume where the previous pass ended. The sort key (`last_edited_time`) has large blocks of byte-identical timestamps, so cursor pagination is unstable and may skip as well as repeat. Do not quote a Notion page total until the databases are enumerated directly.

**The "210 modules" suspicion is falsified.** `NOTION_QUERY_DATABASE` on `72c45c63-1f8e-4ac4-86cc-4ddc97fba042` returned `has_more: false` at `page_size: 50`, so that database holds **at most 50 rows**, not 210. The 210 is the canonical script numbering in Vera's recovery ledger, not a row count. No large hidden backlog sits behind it.

A total page count still cannot be proven: query payloads clip on full property objects (no field selection is available), so the direct-query ID set could not be fully read. 196 remains a floor.

## 0.1 Pages migrated 2026-10-25 (turn 2)

IDs, titles and counts only — full text lives in Drive. `body` shows whether the Notion page actually had content.

| File | Page ID | Title | Body | Bytes | Re-verified |
|---|---|---|---|---|---|
| 006 | `3d5b95cd-…-8162-9869-fcac26137e28` | DEP-001 | empty (DB row) | 944 | yes |
| 007 | `3d5b95cd-…-813a-a993-f8497039880f` | DEP-002 | empty (DB row) | 851 | — |
| 008 | `3d5b95cd-…-8188-8b53-c7faca3a126a` | DEP-003 | empty (DB row) | 851 | — |
| 009 | `3d5b95cd-…-81a3-862c-e20d9f38a67f` | DEP-004 | empty (DB row) | 851 | — |
| 010 | `3d5b95cd-…-814c-9fc7-d857b06ea298` | DEP-005 | empty (DB row) | 851 | — |
| 011 | `3d5b95cd-…-8162-a1e9-d4d8cc7fa361` | DEP-006 | empty (DB row) | 851 | — |
| 012 | `3d5b95cd-…-81f8-978c-e7280ce52347` | DEP-007 | empty (DB row) | 851 | — |
| 013 | `3d5b95cd-…-81fd-906d-ec589bb27c68` | DEP-008 | empty (DB row) | 851 | — |
| 014 | `3c9b95cd-…-81ad-80da-e774cdf3a094` | THE THOMAS COMPENDIUM | 6,031 chars | 9,472 | yes |
| 015 | `3ffb95cd-…-810b-bf29-fd5d71319a1e` | 211 — Runtime Lifecycle Kernel | empty + 7 properties captured | 1,467 | yes |
| 016 | `3e8921ce-…-80a0-91c9-f2785c3900ad` | HACKERS DELIGHT compendium row (A2) | empty (properties not expanded) | 1,516 | — |
| 017 | `3d5b95cd-…-8109-9169-c24102fbc3ce` | QAZ Assessment Catalog Pilot v1 | 2,876 chars | 3,572 | yes |
| 018 | `3d5b95cd-…-81ce-b1d1-d807153a034a` | QAZ Method Catalog Pilot v1 | 3,527 chars | 3,742 | yes |
| 019 | `3d5b95cd-…-816d-b466-f0953f4cf967` | SYN-L001-001 | empty (DB row) | 845 | — |
| 020 | `3d5b95cd-…-814d-a659-df5016fe20e8` | SYN-L001-002 | empty (DB row) | 845 | — |
| 021 | `3d5b95cd-…-812b-a251-f9eefcc7ff1a` | SYN-L001-003 | empty (DB row) | 845 | yes |
| 022 | `3d5b95cd-…-81bd-82aa-d908f183f8cc` | SYN-L001-004 | empty (DB row) | 845 | — |
| 023 | `3d5b95cd-…-8116-b1e4-f06356cb0197` | SYN-L001-005 | empty (DB row) | 845 | — |
| 024 | `3d5b95cd-…-814d-8f20-f74e8c78506c` | SYN-L001-006 | empty (DB row) | 845 | — |
| 025 | `3d5b95cd-…-818b-a552-d4cd838d1b49` | SYN-L001-007 | empty (DB row) | 845 | — |
| 026 | `3d5b95cd-…-81a8-954d-da1d51d6e676` | SYN-L001-008 | empty (DB row) | 845 | — |

**Read this table before trusting the count.** 18 of the migrated rows have no body at all. Of the rest, `004` is only an embedded database block and `005` is Notion's own onboarding template. **This table covers the first 26 pages only**; the six pages it identifies as carrying authored prose are `001`, `002`, `003`, `014`, `017`, `018`. Later passes added `027`–`034`, `036` and `035` (19 parts), so the six is a historical figure for this table's scope, not a current total. Stub files are honest stubs (`empty: true` in front-matter), not real content.

### Turn 3 — Sections 27–34, `027`–`034`

| # | Notion page | Title | Body | Chars | Verified |
|---|---|---|---|---|---|
| 027 | `3c9b95cd-…-81c0-…` | Section 27 — Homological Algebra, Derived Categories & Spectral Machinery | full | 4,382 | yes |
| 028 | `3c9b95cd-…-8133-…` | Section 28 — Commutative Algebra, Rings, Ideals & Schemes | full | 3,689 | yes |
| 029 | `3c9b95cd-…-81a4-…` | Section 29 — Algebraic Geometry, Varieties & Sheaf Theory | full | 4,195 | yes |
| 030 | `3c9b95cd-…-811f-…` | Section 30 — Functional Analysis, Operator Algebras & ∞-dim Spaces | full (1 render anomaly) | 5,563 | yes |
| 031 | `3c9b95cd-…-8125-…` | Section 31 — Measure Theory & Lebesgue Integration | full | 4,656 | yes |
| 032 | `3c9b95cd-…-815a-…` | Section 32 — PDEs, Distribution Theory & Green Functions | full | 4,885 | yes |
| 033 | `3c9b95cd-…-8138-…` | Section 33 — Numerical Analysis & Scientific Computing | full | 4,570 | yes |
| 034 | `3c9b95cd-…-8190-…` | Section 34 — Optimization, Variational Calculus & Optimal Control | full | 4,971 | yes |

**Still uncopied but high value:** the QAZ engine specs (`Master Hierarchy`, `Four Catalog Architecture`, the Specification series), the Thomas Compendium sections 01–26, the Vera 001–210 module ledger, and the three built curriculum unit nodes (00–02).

**Oversize transfer is now executed, not just specified.** `NOTION_GET_PAGE_MARKDOWN` has no line-range parameter, so the chunked approach runs on block children at `page_size` 5–20 with `next_cursor`. It was proven against `014` (100 blocks clipped, 5 did not) and then actually carried out on the Tommy charter: **19 parts, 372 blocks, 35,148 bytes, finished and byte-verified** (report §11). `037` Historical Versions was then advanced from 1 part to 4 (blocks 1–40) and reads cleanly at `page_size: 10`; it stands at cursor `8ac64768-b1c4-477b-ae23-61439e6535ea`.

> **Correction to the prior pass.** `drive_organization/MISSION_PASS_2.md` §5.1 concluded that new files cannot be uploaded to Drive and that only a pre-staged download could be written. That is no longer true and was probably never fully true: `CREATE_FILE_FROM_TEXT` writes up to 10 MB of text directly into a named folder. The `UPLOAD_FILE` path genuinely still fails for local files (tested — "file does not exist in storage"), but text creation works. The consequence is that Markdown, CSV and JSON can be migrated into Drive directly; binaries cannot.

---

## 1. Why Notion matters more than its size suggests

Notion is not a duplicate of Drive. It is the **only** place the QAZ learning engine exists as a data model:

| Capability | In Notion | In Drive | In GitHub |
|---|---|---|---|
| Four-catalog architecture (Knowledge / Skill / Method / Roadmap) | ✅ established | ❌ | ❌ |
| Controlled Node Specification v1 | ✅ | ❌ | ❌ |
| Prerequisite & dependency graph + typed edge catalog | ✅ 14 pilot edges | ❌ | ❌ |
| Assessment & Mastery Specification v1 | ✅ | ❌ | ❌ |
| Roadmap Generation Engine v1 | ✅ structural | ❌ | ❌ |
| Learner State Schema v1 | ✅ | ❌ | ❌ |
| Event History & Learning Evidence Ledger v1 | ✅ | ❌ | ❌ |
| Event-sourced state projection engine | ✅ reference impl, **14 tests pass** | ❌ | ❌ |
| Eligibility rule matrix | ✅ 12 cases PASS | ❌ | ❌ |
| 26 curriculum unit nodes (00–25) | ✅ 3 built | partial (charter text) | ❌ |
| Curriculum content — 4 tracks / 120 modules / 360 lessons | ❌ | ❌ | ✅ |

Read the two halves together: **Drive and GitHub hold the curriculum; Notion holds the engine that would sequence it.** Neither is useful alone, and nothing in Notion has been copied to Drive.

---

## 2. The QAZ hub — `Bishop: Project QAZ`

`3d3b95cd-bef8-814d-9870-d20f46459299` · exported to `NOTION CONTENT` (see §5)

This single page is a full index of the QAZ architecture. It links **~60 child pages by UUID**, which makes it the cheapest possible navigation aid: everything below is addressable from it.

### 2.1 Architecture specifications (page)

| Document | Page ID |
|---|---|
| Master Hierarchy v1 | `3d3b95cd-bef8-8148-bcc1-c6a03ae05e7e` |
| Master Hierarchy v1.1 — Expanded Framework | `3d4b95cd-bef8-812d-a0fd-eff153ee7293` |
| Master Architecture v2 — Multi-Dimensional QAZ | `3d4b95cd-bef8-8199-b7b4-cc62efed3eec` |
| Four Catalog Architecture — QAZ Data Model | `3d4b95cd-bef8-81a3-94e5-fc10578d23b2` |
| Prerequisite & Dependency Graph Specification v1 | `3d4b95cd-bef8-81f8-b680-cf3f35e701f0` |
| Assessment & Mastery Specification v1 | `3d4b95cd-bef8-813c-a218-d932dbdf8b3d` |
| Roadmap Generation Specification v1 | `3d4b95cd-bef8-81af-b786-f7405659b35b` |
| Controlled Node Specification v1 — QAZ Learning Unit | `3d4b95cd-bef8-8118-a13a-e8d49f4b2e8e` |
| AI Collaboration & Review Protocol v1 | `3d4b95cd-bef8-8185-a37c-f803e6c264fa` |
| Learner State Schema v1 | `3d4b95cd-bef8-814d-b279-e225f0401f2d` |
| Scheduling & Workload Model v1 | `3d4b95cd-bef8-8115-b5b7-f3bfe5944e6e` |
| Pilot Curriculum Graph v1 | `3d4b95cd-bef8-81d9-be23-fa1a1af86fcf` |
| Data & Analytics Model v1 | `3d4b95cd-bef8-81c0-bac8-f6acde03af29` |
| Governance & Curriculum Evolution Specification v1 | `3d4b95cd-bef8-8131-ac23-c3e9e7b3cc43` |
| QAZ Implementation Roadmap v1 | `3d4b95cd-bef8-815f-9ccf-cf1bfeb713fc` |
| QAZ Prototype Logic v1 — Decision Engine | `3d4b95cd-bef8-8143-a620-feb74e19e431` |
| QAZ Data Model v1 — Core Objects & Relationships | `3d4b95cd-bef8-8107-a803-c1ff90d84301` |
| Roadmap Generation Engine v1 | `3d4b95cd-bef8-81af-b9fb-d34dbd87fa68` |
| Method & Evidence Record Specification v1 | `3d4b95cd-bef8-8131-b026-c8daa07682d1` |
| Method Record Data Model v1 | `3d5b95cd-bef8-81ce-b1d1-d807153a034a` |
| Assessment Record Data Model v1 | `3d5b95cd-bef8-8109-9169-c24102fbc3ce` |

### 2.2 Event / state layer

| Document | Page ID |
|---|---|
| Event History & Learning Evidence Ledger v1 — Specification | `3d5b95cd-bef8-814a-b147-d6db5b9a5859` |
| Event-Sourced Learner State Engine v1 — Specification | `3d5b95cd-bef8-81df-b8e9-eed7e859b6d0` |
| State Projection Test Suite v1 | `3d5b95cd-bef8-8166-b4e0-f91d365759e1` |
| Reference State Projection Implementation v1 | `3d5b95cd-bef8-813d-9a75-ea02587ef037` |
| Reference State Projection Implementation v1 (dup id) | `3d5b95cd-bef8-819e-ad2b-c8b7426ce909` |
| Cross-Database Linkage & Telemetry Specification v1 | `3d5b95cd-bef8-8170-b31b-d1dee6793ad9` |
| End-to-End Synthetic Learner Journey & Integration Test v1 | `3d5b95cd-bef8-81d3-96af-ee71187f44c4` |
| Negative-Path Integration Suite v1 | `3d5b95cd-bef8-8197-aca1-f95943dcad32` |
| Integration Contract & Schema Validation v1 | `3d5b95cd-bef8-8153-b664-c22ea59a0e27` |
| Integration Contract & Schema Validation v1 (later dup) | `3dcb95cd-bef8-81fe-9e2f-e9bc26dcfad8` |
| Canonical Schema Registry & Version Compatibility Matrix v1 | `3e5b95cd-bef8-812a-8b4e-d616016fcfc2` |

### 2.3 Graph traversal / eligibility

| Document | Page ID |
|---|---|
| Graph Traversal Test v1 | `3d5b95cd-bef8-8193-a4bf-de1170f9adf5` |
| Graph Traversal & Eligibility Specification v1 | `3d5b95cd-bef8-8113-bba6-f28e0e3e2db2` |
| Eligibility Rule Test Suite v1 | `3d5b95cd-bef8-8113-8d1b-ff0c55629a91` |

### 2.4 Databases (not pages — require `QUERY_DATABASE`, not `GET_PAGE_MARKDOWN`)

| Database | ID | Role |
|---|---|---|
| QAZ Pilot Node Catalog v1 | `09b9f644-496d-48e7-a4cd-05954c94835b` | 16-node cross-domain dataset |
| QAZ Learner State & Decision Test v1 | `3ba0686f-893a-40d7-b6de-18056571440e` | 8 prototype decision cases |
| QAZ Typed Dependency Edge Catalog v1 | `ec16a140-7bf6-4f0e-9945-181b6c0bb0f6` | 14 relational edges |
| QAZ Event History & Learning Evidence Ledger v1 | `8e05e4a6-458d-4926-b28f-45ab196e733d` | append-only event table |
| Vera Bishop — Project Control | `d3220ff8-c9bb-4a59-8fbb-9794f5b4fc08` | master project DB |
| People | `d3db95cd-bef8-82df-b0d8-014512d331ec` | workspace template |

### 2.5 Curriculum unit nodes (Charter 00–25)

| Unit | Page ID | Status |
|---|---|---|
| Unit 00 — Barebones Linux Build and Terminal Literacy | `3f6b95cd-bef8-8152-8896-e09d32f013f5` | built |
| Unit 01 — Shell Foundations and System Hardening | `3f6b95cd-bef8-81bb-bbba-e30c489f8c76` | built |
| Unit 02 — Reconnaissance, Scanning and Enumeration | `401b95cd-bef8-8111-8244-c234592f3784` | built |
| Units 03–25 | — | **not built** |

The hub records the course-correction that matters: **Mathematics is Unit 23**, not the start. The canonical start is Unit 00. Any roadmap that begins with maths contradicts the charter.

### 2.6 Phase 4 mathematics pilot nodes (13)

`3ebb95cd…d281` PEMDAS · `3ebb95cd…259b` Linear Equations · `3ecb95cd…4cb2` Pythagorean Theorem · `3ecb95cd…db9b` Square Roots · `3edb95cd…c781` Functions · `3edb95cd…e4a4` Rectangles · `3edb95cd…9fa5` Angle Relationships · `3edb95cd…32ac` Circles · `3edb95cd…7ca5` Polygon Interior Angles · `3edb95cd…dcb5` Cylinder Volume · `3f1b95cd…eea3` Pure Quadratics · `3f2b95cd…8fac` Prime Factorization

Each corresponds to a live subject in `math_engine/` — the pilot nodes and the workbook generators are two views of the same 13 topics, and nobody has joined them up.

---

## 3. Mathematics section corpus — Sections 01–26

A separate 26-page series on the Notion workspace root, each titled `Section NN — <topic>`. Several carry a `[RECONSTRUCTION]` suffix, meaning the page is itself a rebuild of lost source.

Confirmed from search results: `Section 02 Numbers`, `03 Operations & Arithmetic`, `04 Relations, Equality & Inequality`, `05 Structural Notation`, `06 Variables & Mathematical Alphabets`, `25 Algebraic Topology & Homotopy Theory`, `26 Category Theory & Functorial Mathematics`.

**None of Sections 01–26 has been exported.** They are a candidate mirror of `math_engine/` but the mapping has not been verified, so no claim is made that they are duplicates.

Also on the workspace root: `THE THOMAS COMPENDIUM — Global Bibliography & Field Manual of Mathematics & Scientific Notation` (`3c9b95cd-bef8-81ad-80da-e774cdf3a094`), `Tommy — Core Identity & Knowledge Mission` (`3d3b95cd…8071` and a `(1)` copy), and `HACKERS DELIGHT …` (in the second workspace).

---

## 4. What is in Drive already, and what is not

| Notion artefact | Drive counterpart |
|---|---|
| QAZ 21-domain / 224-subtopic map | present as charter text in `QAZ_3.0_MASTER_PLAN.md` |
| 26-unit security curriculum | present as charter text; unit *nodes* absent |
| Mathematics engine | present — `03_MATHEMATICS_ENGINE`, 23 subjects / 155 templates |
| Language dictionary | present — `04_LANGUAGES`, v1.7 (v1.8 built in repo, not uploaded) |
| **Everything in §2.1–§2.4 and §3** | **absent** |

So the migration target is precise: **the entire specification and data-model layer**, roughly 40–60 Markdown documents plus 6 databases.

---

## 5. Migration executed this pass

| File | Source | Status |
|---|---|---|
| `_PIPELINE_PROBE.md` | generated | written — verifies the path |

The pipeline is proven end to end: read page → get Markdown → create file in `NOTION CONTENT`. What remains is volume, not capability.

**Why the full body lift is not in this pass:** each page's Markdown must pass through the session to be written, and the substantive specifications run 2,000–8,000 words each. Sixty of them is a multi-session job by construction. Attempting it in one pass would either truncate silently or fabricate summaries — both worse than an honest index.

---

## 6. Copy plan — ordered, resumable

1. **Specification layer first** (§2.1, 21 pages). These are the documents GitHub most needs and the ones no other store holds.
2. **State / event layer** (§2.2, 11 pages). Includes the 14-test reference implementation — highest technical value in the whole workspace.
3. **Databases → CSV** (§2.4). Use `QUERY_DATABASE` and write each as CSV via `CREATE_FILE_FROM_TEXT`. Note: `GET_PAGE_MARKDOWN` rejects database IDs, so these need the database route.
4. **Unit nodes** (§2.5, 3 pages) then §3 Sections 01–26.
5. **Deduplicate before writing:** §2.2 contains two IDs for the Reference State Projection Implementation and two for the Integration Contract. Establish which is canonical first; do not create two files for one document.
6. **Name convention in Drive:** `QAZ__<layer>__<document>.md` — mirrors the catalog so the folder is sortable without reading contents.

---

## 7. Second workspace — `notion_mighty-purga`

Nine pages, of which eight are Notion's default onboarding templates (Welcome, To Do List, four sample tasks, a People row). The only substantive page is `HACKERS DELIGHT — The Ultimate Hacker's Single-Source Compilendium` (`3e8921ce-b069-80a0-91c9-f2785c3900ad`), which is a five-volume outline: maths/scientific foundations, programming languages, Linux, dev environments/WSL2, practice & Git.

It substantially overlaps the QAZ charter's territory and the GitHub programming track. **Not migrated** — it needs a comparison against `qaz_academy/docs/PROGRAMMING_LADDER.md` before it is filed anywhere, or the project ends up with two competing operator curricula.

---

## 8. Open questions

| # | Question |
|---|---|
| N-01 | Which of each duplicated pair is canonical — Reference State Projection Implementation (2 IDs) and Integration Contract (2 IDs)? |
| N-02 | Are Sections 01–26 a mirror of `math_engine/`, a superset, or an independent attempt? Verified mapping needed before any merge. |
| N-03 | The QAZ hub states *"A direct HTML file was not found in the currently searchable Conversation or Library file inventory"* — the StitchReaper Technical Education Manual PDF/DOCX is named as the closest surviving source. Is that PDF in Drive? Not located this pass. |
| N-04 | Should Notion remain the authoring surface, with Drive as the archive? Copying without deciding this creates the same two-sources-of-truth problem the Vera structure already has. |
| N-05 | The second workspace duplicates the first's onboarding pages. Merge or retire? |
