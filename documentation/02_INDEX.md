# 02 — Index

Every file in this set, every planning document reviewed, and the counts. The checker
verifies the index and the counts:

```bash
python3 documentation/tools/check_plan.py
```

---

## 0. Project volume map

One row per project. Every project in [`01_PROJECT_REGISTER.md`](01_PROJECT_REGISTER.md)
is named exactly once and has exactly one roadmap; every volume directory appears.

<!-- project-volume-map:start -->
| Volume | Project | Roadmap |
|---|---|---|
| `V01_OPERATING_SYSTEMS` | OS-LINUX | [V01.02](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md) |
| `V01_OPERATING_SYSTEMS` | OS-ANDROID | [V01.09](volumes/V01_OPERATING_SYSTEMS/V01.09_OS_ANDROID_ROADMAP.md) |
| `V01_OPERATING_SYSTEMS` | OS-WINDOWS | [V01.04](volumes/V01_OPERATING_SYSTEMS/V01.04_OS_WINDOWS_ROADMAP.md) |
| `V01_OPERATING_SYSTEMS` | OS-FUSION | [V01.05](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md) |
| `V01_OPERATING_SYSTEMS` | OS-MACOS | [V01.11](volumes/V01_OPERATING_SYSTEMS/V01.11_OS_MACOS_ROADMAP.md) |
| `V01_OPERATING_SYSTEMS` | OS-BSD | [V01.12](volumes/V01_OPERATING_SYSTEMS/V01.12_OS_BSD_ROADMAP.md) |
| `V01_OPERATING_SYSTEMS` | OS-EMBEDDED | [V01.13](volumes/V01_OPERATING_SYSTEMS/V01.13_OS_EMBEDDED_ROADMAP.md) |
| `V02_SHELL_SESSION_FRONTEND` | SH-TERMINAL | [V02.03](volumes/V02_SHELL_SESSION_FRONTEND/V02.03_SH_TERMINAL_ROADMAP.md) |
| `V02_SHELL_SESSION_FRONTEND` | SH-SESSION | [V02.04](volumes/V02_SHELL_SESSION_FRONTEND/V02.04_SH_SESSION_ROADMAP.md) |
| `V02_SHELL_SESSION_FRONTEND` | FE-DESKTOP | [V02.05](volumes/V02_SHELL_SESSION_FRONTEND/V02.05_FE_DESKTOP_ROADMAP.md) |
| `V02_SHELL_SESSION_FRONTEND` | FE-GODOT | [V02.06](volumes/V02_SHELL_SESSION_FRONTEND/V02.06_FE_GODOT_ROADMAP.md) |
| `V02_SHELL_SESSION_FRONTEND` | FE-UE5 | [V02.07](volumes/V02_SHELL_SESSION_FRONTEND/V02.07_FE_UE5_ROADMAP.md) |
| `V03_VERA_BISHOP` | VERA | [V03.00](volumes/V03_VERA_BISHOP/V03.00_ROADMAP.md) |
| `V04_QAZ_ACADEMY` | QAZ-ACADEMY | [V04.00](volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md) |
| `V05_PERSONA_MATH_GEM` | QAZ-PERSONA | [V05.03](volumes/V05_PERSONA_MATH_GEM/V05.03_QAZ_PERSONA_ROADMAP.md) |
| `V05_PERSONA_MATH_GEM` | MATH | [V05.04](volumes/V05_PERSONA_MATH_GEM/V05.04_MATH_ROADMAP.md) |
| `V05_PERSONA_MATH_GEM` | GEM | [V05.05](volumes/V05_PERSONA_MATH_GEM/V05.05_GEM_ROADMAP.md) |
| `V06_ART_AND_ASSETS` | ART | [V06.00](volumes/V06_ART_AND_ASSETS/V06.00_ROADMAP.md) |
| `V07_CORPUS_AND_DATA` | CORPUS | [V07.00](volumes/V07_CORPUS_AND_DATA/V07.00_ROADMAP.md) |
| `V08_INFRA_RELEASE_DOCS` | INFRA | [V08.03](volumes/V08_INFRA_RELEASE_DOCS/V08.03_INFRA_ROADMAP.md) |
| `V08_INFRA_RELEASE_DOCS` | DOCS | [V08.04](volumes/V08_INFRA_RELEASE_DOCS/V08.04_DOCS_ROADMAP.md) |
<!-- project-volume-map:end -->

---

## 1. This set

### Top level

| File | Purpose | Items |
|---|---|---:|
| `README.md` | Entry point, rule, volume map | — |
| `00_MASTER_PLAN.md` | Part 1: diagnosis, ruling, laws, change log | — |
| `00_MASTER_PLAN_PART2.md` | Part 2: findings, verified truth and status table, phases and gates, supersession | — |
| `01_PROJECT_REGISTER.md` | Projects, states, versions, open owner decisions | — |
| `02_INDEX.md` | This file | — |
| `03_RESEARCH_PROTOCOL.md` | Mandatory research procedure and self-instructions | — |
| `04_GATES.md` | Evidence ladder E0–E5, gate types, anti-claims | — |
| `05_DECISIONS.md` | 22 dated decisions with reversal conditions | — |
| `06_CONTRACTS_AND_RISKS.md` | Six seams, 30 risks | — |
| `07_NEXT_STEPS.md` | Step-by-step queue with commands | — |
| `08_PROJECT_CHECKLISTS.md` | One gate-ordered checkbox list per registered project | — |
| `tools/check_plan.py` | Read-only index and item-count verifier | — |
| `tools/check_estate.py` | Read-only link, volume, count and supersession audit (the gate) | — |
| `tools/recount_estate.py` | Independent recount and link resolver, no shared logic; a cross-check, not a gate | — |
| `tools/test_check_plan.py` | Negative fixtures for volume/project validation | — |

### V01_OPERATING_SYSTEMS — Operating systems (P0)

| File | Purpose | Items |
|---|---|---:|
| `V01.00_OVERVIEW.md` | Tracks, meaning of “OS”, current truth | — |
| `V01.01_DISTRO_RECOMMENDATION.md` | Sourced recommendation, alternatives, triggers | — |
| `V01.02_LINUX_ROADMAP.md` | Build → boot → install → session → release, plus OS-layer expansion | 136 |
| `V01.03_TOOLS_AND_PACKAGES.md` | Original tooling law, package policy, add protocol | 40 |
| `V01.04_OS_WINDOWS_ROADMAP.md` | Windows decision, ConPTY, package, VM proof | 36 |
| `V01.05_FUSION_LATER.md` | Preconditions, options, shared contract | 32 |
| `V01.06_BACKLOG.md` | OS embellishments | 120 |
| `V01.07_RESEARCH.md` | Ledger and 15 open questions | — |
| `V01.08_BUILD_HOST_RUNBOOK.md` | Debian 13.8 amd64 packages, build/smoke commands, G-L1/G-L2/G-L3 evidence and the minimal E4 run (§10) | — |
| `V01.09_OS_ANDROID_ROADMAP.md` | Android APK, device wire, storage decision | 44 |
| `V01.10_OS_BACKLOG_II.md` | OS embellishments, second pack | 110 |
| `V01.11_OS_MACOS_ROADMAP.md` | Native macOS bundle, signing, notarization and host proof | 42 |
| `V01.12_OS_BSD_ROADMAP.md` | FreeBSD-first pkg, jail, boot-environment and OpenBSD portability | 38 |
| `V01.13_OS_EMBEDDED_ROADMAP.md` | Headless RTOS bridge decision, target proof and rejection path | 42 |
| `V01.14_OS_BACKLOG_III.md` | Cross-family, release, port and research embellishments, third pack | 80 |
| `V01.15_SESSION_EVIDENCE_CONTRACT.md` | G-L4 session bundle fields, ten screenshots, fail-closed checker and labelled fixture | — |

### V02_SHELL_SESSION_FRONTEND — Shell, session and front end (P1/P2)

| File | Purpose | Items |
|---|---|---:|
| `V02.00_OVERVIEW.md` | Shared truth, per-project map, S0–S6 order | — |
| `V02.01_BACKLOG.md` | Terminal/session/desktop/UE5 embellishments | 90 |
| `V02.02_RESEARCH.md` | Ledger and 8 open questions | — |
| `V02.03_SH_TERMINAL_ROADMAP.md` | Terminal gaps and terminal ownership | 13 |
| `V02.04_SH_SESSION_ROADMAP.md` | Protocol contract and session hardening | 24 |
| `V02.05_FE_DESKTOP_ROADMAP.md` | Default-session decision and shell proof | 8 |
| `V02.06_FE_GODOT_ROADMAP.md` | Freeze, smoke evidence and fallback trigger | 6 |
| `V02.07_FE_UE5_ROADMAP.md` | Source gates, Slate client, perf and release | 25 |
| `V02.08_SHELL_BACKLOG_II.md` | Terminal/session/desktop/UE5 embellishments, second pack | 70 |

### V03_VERA_BISHOP — Vera Bishop (P2)

| File | Purpose | Items |
|---|---|---:|
| `V03.00_ROADMAP.md` | Covenant, unwired engines, memory, body | 48 |
| `V03.01_BACKLOG.md` | Memory/cognition/body/adapters embellishments | 70 |
| `V03.02_RESEARCH.md` | Ledger and 8 open questions | — |
| `V03.03_VERA_BACKLOG_II.md` | Memory/cognition/body/safety embellishments, second pack | 60 |

### V04_QAZ_ACADEMY — QAZ Academy (P2)

| File | Purpose | Items |
|---|---|---:|
| `V04.00_ROADMAP.md` | Review, assessment, coverage, pilots, explorer, knowledge architecture | 61 |
| `V04.01_BACKLOG.md` | Content/assessment/UX embellishments | 90 |
| `V04.02_RESEARCH.md` | Ledger and 8 open questions | — |
| `V04.03_QAZ_BACKLOG_II.md` | Content/assessment/curriculum/UX embellishments, second pack | 70 |

### V05_PERSONA_MATH_GEM — Persona, mathematics, Gem (P2)

| File | Purpose | Items |
|---|---|---:|
| `V05.00_OVERVIEW.md` | Shared truth, per-project map, P0–G0 order | — |
| `V05.01_BACKLOG.md` | Persona/maths/Gem embellishments | 50 |
| `V05.02_RESEARCH.md` | Ledger and 7 open questions | — |
| `V05.03_QAZ_PERSONA_ROADMAP.md` | Persona surface, packaging, release and the QAZ 4.0 charter | 16 |
| `V05.04_MATH_ROADMAP.md` | Subject/template coverage and bridge proof | 12 |
| `V05.05_GEM_ROADMAP.md` | Calculator, topology, offline and launch | 8 |
| `V05.06_PERSONA_MATH_GEM_BACKLOG_II.md` | Persona/maths/Gem embellishments, second pack | 50 |

### V06_ART_AND_ASSETS — Art and assets (P3)

| File | Purpose | Items |
|---|---|---:|
| `V06.00_ROADMAP.md` | Asset truth, tokens, rigs, UE5 import | 28 |
| `V06.01_BACKLOG.md` | Tokens/rigs/textures/pipeline embellishments | 55 |
| `V06.02_RESEARCH.md` | Ledger and 7 open questions | — |
| `V06.03_ART_BACKLOG_II.md` | Tokens/rigs/textures/pipeline embellishments, second pack | 50 |

### V07_CORPUS_AND_DATA — Corpus and data (P3)

| File | Purpose | Items |
|---|---|---:|
| `V07.00_ROADMAP.md` | Drive, hashes, dictionary, novels, Notion | 32 |
| `V07.01_BACKLOG.md` | Catalogue/provenance/dictionary embellishments | 50 |
| `V07.02_RESEARCH.md` | Ledger and 6 open questions | — |
| `V07.03_CORPUS_BACKLOG_II.md` | Catalogue/provenance/dictionary/novels embellishments, second pack | 50 |

### V08_INFRA_RELEASE_DOCS — Infrastructure, release, docs (P1 support)

| File | Purpose | Items |
|---|---|---:|
| `V08.00_OVERVIEW.md` | Shared truth, per-project map, I0–I4 order | — |
| `V08.01_BACKLOG.md` | CI/packaging/docs/testing embellishments | 55 |
| `V08.02_RESEARCH.md` | Ledger and 7 open questions | — |
| `V08.03_INFRA_ROADMAP.md` | CI, release gate, packaging and governance | 30 |
| `V08.04_DOCS_ROADMAP.md` | Planning source, links, counts and archiving | 8 |
| `V08.05_INFRA_DOCS_BACKLOG_II.md` | CI/release/docs/testing embellishments, second pack | 60 |

---

## 2. Counts

| Kind | Count |
|---|---:|
| Markdown files in this set | 65 |
| Committed roadmap items | 729 |
| Backlog embellishment items | 1,180 |
| **Total numbered items** | **1,909** |
| Decisions | 22 |
| Risks | 30 |
| Seams | 6 |
| Volumes | 8 |
| Research questions | 76 |

### 2.1 File-size and truncation audit

All 65 Markdown files stay within the 64,000-byte filing guard, which
`check_estate.py` enforces: it fails on any file above the limit instead of
reporting the set complete. Every volume file is also checked for balanced code
fences, a body under every heading, no stub token and no severed final table row,
and the estate checker resolves every relative link. The master plan is split
into two parts, [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) (about 45 KB) and
[`00_MASTER_PLAN_PART2.md`](00_MASTER_PLAN_PART2.md) (about 21 KB), so neither is
near the guard; Part 2 owns the status table that quotes the OS-L and OS-T splits
and names each ledger and the 2026-12-03 re-derivation date. If a future file
exceeds the guard, split it the same way — inside its existing volume with the
next part number, or as another numbered master-plan part — update the
project-volume map and this index, and rerun `make estate-check`; do not truncate
or silently drop the tail.

`make estate-check` recomputes the item totals and compares every quoted figure with
the catalog and the tables. If a table changes and this page does not, the checker fails.

---

## 3. Planning documents reviewed

Disposition legend: **superseded** (no longer the planning source), **indexed**
(evidence, not edited), **used** (still authoritative for its scope).

| Document | Date | Disposition | Notes |
|---|---|---|---|
| `MASTER_ROADMAP.md` | 2026-10-25 | superseded for sequencing; indexed | targets a `v5.3.0/` snapshot that does not exist; predates Linux, UE5 and the registry |
| `docs/000_START_HERE.md` + 16 volumes (163 parts) | 2026-11 | indexed | estate description; its status table is historical |
| `docs/volumes/V100_indexes/*` | generated | used | document index, hash ledger, duplicates, size census |
| `docs/stitchreaperos/01–06` | 2026-11 | indexed | vision, persona, architecture, gap audit, roadmap, math/Gem |
| `docs/stitchreaperos/visual/README.md` | 2026-11-07 | used | visual review evidence |
| `docs/superpowers/plans` + `specs` | 2026-11-02 | indexed | session baseline design |
| `catalog/00_MASTER_INDEX.md` | 2026-10-25, rechecked 2026-11-17 | used | authoritative Drive/Notion inventory |
| `catalog/STATUS.md`, `NEXT_30.md` | generated/dated | indexed | Notion transfer status and next actions |
| `catalog/RATIFICATION_2026-10-25.md` | 2026-10-25 | indexed | historical build-status authority |
| `drive_organization/DRIVE_INVENTORY.md` | 2026-11 | used | Drive inventory and check |
| `applications/README.md` + `registry.json` + 10 `APP.md` | 2026-11-18 | used | app approval authority |
| `applications/unstarted/README.md` | 2026-11 | superseded for ordering | design-goal backlog, now folded into priorities |
| `linux/README.md`, `linux/TODO.md`, `linux/docs/00–12` | 2026-11-26 | used for execution detail, package removal, font coverage, licence audit, welcome and recovery design | this set owns order and acceptance |
| `ue5/README.md`, `DECISION.md`, `VERTICAL_SLICE.md`, `ASSET_PIPELINE.md`, `VERA_PHASE1.md` | 2026-11-17 | used | UE5 decision and gates |
| `ue5/Source/README.md` | 2026-11-17 | used | terminal/session source map |
| `stitchreaperos/README.md`, `docs/COMMANDS.md` | current | used | terminal product and generated command reference |
| `vera_bishop/README.md`, `TREE.md`, `CHANGELOG.md` | current | used | Vera architecture and limits |
| `qaz_academy/README.md`, `docs/catalog/*` | current | used | catalog and curriculum |
| `qaz_academy/docs/QAZ_4_0_PERSONA_CHARTER.md` | 2026-12-01 | used | QAZ 4.0 identity, boundaries and epistemic doctrine |
| `qaz_academy/docs/QAZ_KNOWLEDGE_MASTERY_MATRIX.md` | 2026-12-01 | used | D00–D15 taxonomy, catalogs, mastery evidence, capability ledger |
| `qaz_academy/docs/QAZ_RESEARCH_ENGINE.md` | 2026-12-01 | used | KAE module contracts, source/claim/evidence records, answer gates |
| QAZ domain index and pilot nodes (attachment `QAZ_DOMAIN_INDEX_AND_PILOT_NODES_v1.md`) | 2026-12-01 | used | domain register, XC competencies, six pilot node specs |
| QAZ GemStone v6 Phase 5.1 prompt (attachment) | 2026-12-01 | indexed | Android HUD and power manager; no source tree in this repository |
| `android_host/README.md`, `protocol/CONTRACT.md` | current | used | Android host contract |
| `desktop/README.md` | current | used | reference shell |
| `OWNERSHIP_AND_LICENSES.md` | 2026-11-15 | used | licence authority |
| `CONTRIBUTING.md` | current | used | working rules |
| `Makefile` | current | used | gate commands |
| `.qaz_import/QAZ_3.0_MASTER_PLAN.md`, `QAZ_3.0_MASTER_ROADMAP.md` | intake | indexed | historical charter input; both bannered, and QAZ 3.0 persona scope is superseded by QAZ 4.0 |
| `.juniper_source/master_plan.md` | intake | indexed | Juniper narrative source; labelled not a planning authority |
| `intake/.../MASTER_PLATFORM_ROADMAP.md` | intake | indexed | historical input |
| `intake/.../VERA_BISHOP.../DEVELOPMENT_ROADMAP.md` | intake | indexed | historical input |

---

## 4. Supersession

| Old planning source | New authority |
|---|---|
| `MASTER_ROADMAP.md` §4 target layout (`v5.3.0/`) | working tree; this set |
| `MASTER_ROADMAP.md` waves | [`00_MASTER_PLAN`](00_MASTER_PLAN.md) §4 phases |
| `docs/000_START_HERE.md` reading order | [`README`](README.md) + this index |
| `applications/unstarted/README.md` order | priority stack in [`00_MASTER_PLAN`](00_MASTER_PLAN.md) §3 |
| `docs/stitchreaperos/05_ROADMAP.md` phases | [`00_MASTER_PLAN`](00_MASTER_PLAN.md) + [`V02`](volumes/V02_SHELL_SESSION_FRONTEND/V02.00_OVERVIEW.md) |
| `linux/TODO.md` ordering | [`V01.02`](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md); TODO stays as steps |
| `ue5/VERA_PHASE1.md` gates | unchanged; referenced by [`V02`](volumes/V02_SHELL_SESSION_FRONTEND/V02.00_OVERVIEW.md) |

**Nothing was deleted.** Old plans remain where they were; this page is the map.

---

## 5. How to add a file

1. Put it in the right volume with the next number.
2. Add an `<!-- items: N -->` marker if it has checklist rows.
3. Add a row here with its purpose and count.
4. Run the checker.
5. If it changes a decision or scope, update
   [`05_DECISIONS`](05_DECISIONS.md) and [`00_MASTER_PLAN`](00_MASTER_PLAN.md) §8.

---

## 6. Verification record — 2026-11-30

An independent recount ([`tools/recount_estate.py`](tools/recount_estate.py))
shares no parsing logic with [`tools/check_estate.py`](tools/check_estate.py):
it uses csv tables, character-shape item IDs, a hand-written link scanner and a
character-loop anchor slugger. It re-derived 63 files, 1,885 items (705
committed, 1,180 backlog), the second-pack counts 110/70/60/70/50/50/50/60,
the third OS pack 80, 21 projects, 8 volumes, 22 decisions, 76 questions, 121 modules, 374 lessons,
373.2 learner hours, 1,477 test functions, 87 bridge mappings, 6 contracts and
30 risks, and resolved 227 links including 5 fragments.

The wrong figure was **seven seams**; the verified value is **6**.

| Finding | Carried by | Why it was wrong | Verified |
|---|---|---|---|
| Seam count said **7** | `06_CONTRACTS_AND_RISKS.md` line 3; the `02_INDEX` file table and count table | the file defines six numbered contracts — session, payload, catalog, Vera, app registry, documentation — and no seventh contract exists in the repo | **6** |
| Backlog said **1,102** in a shell count | a shell filter over `X-B###` cells | `AR-B019` and `AR-B025` are cross-references in `V06.02_RESEARCH.md`'s “Blocks” column, not item rows; the first-column rows are 1,100 | **1,100** |
| Backlog **0** and projects **24** in the first verifier run | `tools/recount_estate.py` | verifier defects: it split `OS-B230` into `OS` and `B230`, and counted the six state rows in `01_PROJECT_REGISTER.md` §2 as projects | fixed in the verifier; **1,100** and **18** stand |
| The **87**-lesson math claim is local | `V05.01`, `V05.02`, `V05.04` | not a catalog total: `math_engine/src/qaz_math_bridge.json` holds 87 mappings | **87**, correct |

**Recheck 2026-12-02.** After the QAZ 4.0 integration and the session-evidence
contract the set was 64 files and 1,909 items (729 committed, 1,180 backlog), with 21
projects, 8 volumes and 1,477 tracked test functions; `plan-check`, `docs-check`,
`estate-check` and `docs-check-strict` exit 0 on the committed tree **at that
date**. That run predates the 2026-12-04 series, which commits the corrections and
proves the strict pass in a fresh worktree — see
[`00_MASTER_PLAN`](00_MASTER_PLAN.md) for the current state. `V01.15` adds the
contract, one file and nine Linux tests without minting an item; the 1,477 figure
counts the three catalog suites in `V100.05`, not `linux/tests`. The 2026-11-30 paragraph
above records that day's run and is kept as history, not as the current count.

The five em-dash anchors (`#os-linux--p0` and the four sibling checklist
links) resolve under the independent slugger and GitHub's rule: punctuation is
removed and every space becomes one hyphen, so a dropped em dash leaves two.
The catalog-total exemption was re-checked over every file; no claim outside
the exempted files disagrees with 121 modules, 374 lessons or 373.2 learner
hours.
