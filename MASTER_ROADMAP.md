# QAZ / StitchReaperOS — Master Roadmap and Integration Plan

> **HISTORICAL — not the planning authority.** This v1.0 document is kept as evidence.
> Current sequence, priorities and gates: [documentation/00_MASTER_PLAN.md](documentation/00_MASTER_PLAN.md).
> The `v5.3.0/` snapshot it describes was never cut; the working tree is the target.

**Version:** 1.0 · **Date:** 2026-10-25 · **Owner:** Thomas R. Gilbert II (StitchReaper)
**Repository:** `asturiaspendergast-png/Untitled` · **Current tip:** `c2da651` (2026-10-25; the Vera 5.2.1 patch and this roadmap's ratification land after it — see `git log -1`)
**Working tree as recorded then (2026-11-15; historical counts, superseded by the 2026-11-17 baseline):** 4 tracks · 121 modules · 374 lessons · 373.2 learner hours; 1,420 tracked tests in the committed tree (historical); with local test edits and the untracked rig-detail tests, `make test` ran 1,446. The tracked figure was not the run count. The frozen `v5.2.0` snapshot remains 120 modules · 360 lessons · 357.8 learner hours.
**Superseded:** the separate Kat master index/roadmap, the QAZ 3.0 roadmap, and the Notion implementation roadmap *as navigation documents only*. Those were the source of truth for their own detail; this document was the map across all of them.

---

## 0. How to read this, and what was actually examined

Three archives describe the same project from different angles, and each has drifted:

- **Google Drive** holds the raw record: charters, the 20-layer OS scaffold, the QAZ 3.0 unit plan, the Kat indexes, and hundreds of unread files.
- **Notion** holds the learning-science architecture: four catalogs, node specification, prerequisite graph, learner state, event ledger, eligibility evaluator, implementation roadmap.
- **GitHub** holds what actually runs: the QAZ Academy catalog, 374 lesson packs, the mathematics engine, the StitchReaperOS terminal, and Vera Bishop's Python tree.

### Coverage ledger

| Source | Read in full this pass | Inventoried only | Not read |
| --- | --- | --- | --- |
| Drive | `MASTER_INDEX.md`, `MASTER_ROADMAP & INDEX`, `KAT_MASTER_HIERARCHY_CATALOG`, `WORKSPACE_5_FILESYSTEM_ORGANIZATION` extract, `QAZ_3.0_MASTER_PLAN` (headings + roadmap), `SOURCE_CHARTER` cleanup log, `20_QAZ_ACADEMY` / `STITCHREAPER OS HIERARCHY` folder trees | `10_LIVING_TREE` layers, `StitchReaperguildOS` 20 layers, `QAZ/` subfolders, Languages pilot v1.7 bundle, dictionary CSVs | ~200 creative-writing docs, `V2.zip` (741 MB), `StitchReaperOs.iso` (1.6 GB), `fixing.zip` (39 MB), `grok-workspace-13.zip` (51 MB), 12 unfiled novels, all `alchamystic@gmail.com` content |
| Notion | `Bishop: Project QAZ` hub, `QAZ Implementation Roadmap v1` | catalog/spec page titles and their stated status | the ~40 individual specification pages (node spec, graph, assessment, eligibility, event ledger, state projection) beyond what the hub states about them |
| GitHub | `v5.2.0` tree (1,485 files), `v0.4.0` tree (1,074 files), catalog counts, docs, tests | lesson bodies (sampled), site HTML | the 31 hand-authored packs were not re-read line by line this pass |

**Honest limitation:** "read every single file" is not achievable in one session — the drive alone contains multi-gigabyte archives and hundreds of unrelated creative-writing documents. This roadmap names exactly what was read, what was sampled, and what remains. The unread inventory is in §10 so it cannot be mistaken for coverage.

---

## 1. The three source hierarchies

### 1.1 Google Drive (`asturiaspendergast@gmail.com`, active account)

```
Drive root
├── Kat/                                  meta-catalog: master index, master roadmap, KAT catalog,
│                                         accounts log, session continuation package
├── VBProject/                            Vera history: 01 core engine … 12–19 live v3.1→v4.7,
│                                         large zips, StitchReaperguildOS migration package
├── VBStruct/                             canonical 4-environment structure (Developer/Python/Shell/Sandbox)
├── scaffolding VB/                       competing numbered structure — unresolved
├── QAZ Academy/                          21 domains · 224 subtopics · Mathematics/ · Programming/
│   └── (workspace root inside Drive: QAZ/)
│       ├── QAZ Academy/                  01_CURRICULUM → 06_REVIEW_REQUIRED
│       ├── QAZ html project (incomplete)
│       └── Reference materials and log records
├── STITCHREAPER OS HIERARCHY/            MASTER_INDEX.md · StitchReaperguildOS/ · 20_QAZ_ACADEMY/
│   └── StitchReaperguildOS/              00_CONTROL … 19_LEGACY_AND_ARCHIVE (+ assets/build/dist/licenses)
└── 10_LIVING_TREE/                       00_root · 01_trunk · 02_bark · 03_branches (b1–b7) ·
                                          04_limbs · 05_leaves · 06_sandbox · 07_tests · 08_vendor_veracodex ·
                                          09/10 source archive
```

Two structural facts matter:

1. **`StitchReaperguildOS` is a 20-layer control hierarchy** (`00_CONTROL` through `19_LEGACY_AND_ARCHIVE`, plus `assets`, `build`, `dist`, `licenses`). Per the Kat index it is *entirely empty except* `08_VERA_BISHOP` — it is target architecture, not built software.
2. **A second, competing Vera structure exists**: `VBStruct` (4 environments, populated) versus `scaffolding VB` (numbered folders, shallow). This was never resolved and is still flagged in the Kat master roadmap.

### 1.2 Notion (`Vera Bishop's Space`)

`Bishop: Project QAZ` is the hub. Its stated architecture:

```
Master Architecture v2
→ Knowledge / Skill / Method / Roadmap catalogs
→ Prerequisite Graph
→ Resources + Assessments
→ Learner State
→ Scheduling
→ Experimental Feedback
→ Curriculum Governance
→ Continuous Revision
```

Established artifacts, per the hub's own status list:

- Master Architecture v2; Four Catalog Architecture; Controlled Node Specification v1
- Prerequisite & Dependency Graph v1; Typed Dependency Edge Catalog (14 pilot edges)
- Method & Evidence Record v1; Method Catalog Pilot v1; Assessment Catalog Pilot v1
- Assessment & Mastery Specification v1; Roadmap Generation Specification v1; Roadmap Generation Engine v1
- Learner State Schema v1; Scheduling & Workload Model v1; Pilot Curriculum Graph v1 (16 nodes)
- Event History & Learning Evidence Ledger v1; Event-Sourced Learner State Engine v1
- Reference State Projection Implementation v1 (Python, stdlib only, **14 tests passing**)
- Graph Traversal & Eligibility Specification v1; Eligibility Rule Test Suite v1 (12 cases, PASS)
- Governance & Curriculum Evolution Specification v1; Data & Analytics Model v1

`QAZ Implementation Roadmap v1` defines phases 0–10: archive/integrity → ontology → adaptive learner engine → measurement/governance → pilot graph → prototype data layer → pilot evaluation → domain expansion → method & cultural library → curriculum scale-up → longitudinal evolution. Its priority queue is: validate pilot graph, build prototype data model, define eligibility logic executably, create method/assessment records, run pathway simulations, review before expansion.

### 1.3 GitHub (`Untitled`, current)

```
Untitled/
├── README.md                 version index
├── MASTER_ROADMAP.md         this document
├── v0.4.0/                   StitchReaperOS workspace snapshot (1,074 files)
│   ├── stitchreaperos/       terminal + boot + VFS (18 Python modules, 5 test modules)
│   ├── vera_bishop/          root · trunk · bark · branches (7) · limbs · leaves · sandbox · vendor
│   ├── math_engine/          v1/v2 generators, placement, reference, audits
│   ├── dictionary_pack/      v1.7 + v1.8 builders
│   ├── drive_organization/   inventory, migration log, review queue
│   └── deliverables/         Drive reconciliation + terminal specs
└── v5.2.0/                   QAZ Academy snapshot (1,485 files)
    ├── qaz_academy/          120 modules · 360 lessons · 357.8 h · 47 sources · 36 art cards
    ├── math_engine/          v3: 33 subjects · 218 templates · bridge in/out
    ├── scripts/              builders + curriculum sources
    └── …                     all of v0.4.0 carried forward
```

Current catalog: **Languages 28/84 · Programming 31/101 · Mathematics 29/87 · Science 33/102** (modules/lessons), 121 modules and 374 lessons, every lesson carrying a 13-part pack, 1,563 tracked test functions, four Node audit harnesses (62,000 + 65,400 + 15,750 checks).

---

## 2. Comparative review — Drive vs Notion vs GitHub

| Capability | Google Drive | Notion | GitHub v5.2.0 | Verdict |
| --- | --- | --- | --- | --- |
| Curriculum charter | `QAZ_3.0_MASTER_PLAN` (26 units, 13-part lesson standard) | Core identity + mission | `QAZ_ACADEMY_CHARTER.md`, adapted 13-part standard | **Aligned in spirit, different scope** |
| Breadth model | 21 domains / 224 subtopics | 21 domains + M0–M11 mastery | 4 tracks / 121 modules / 374 lessons | **Not reconciled** |
| Four-catalog data model | Partial (charter sections) | Fully specified | Absent (monolithic `academy.json`) | **Missing in GitHub** |
| Node specification | 13-part lesson template | Controlled Node Spec v1 (14 sections) | 13-part packs enforced in code | **Two schemas, never merged** |
| Prerequisite graph | Implicit in charter unit order | Spec + 14 typed pilot edges | Per-lesson prerequisite fields + validator | **Data exists, no graph/engine** |
| Assessment & mastery | Charter gates | Full spec + pilots | Mastery levels + policy text | **Policy only, no records** |
| Learner state | Not present | Schema + event-sourced projection (14 tests) | Absent | **Missing in GitHub** |
| Roadmap generation | Charter phase order | Spec + engine v1 + simulations | Static module order | **Missing in GitHub** |
| Event/evidence ledger | GROK_log session history | Ledger spec + database | Lesson logs in text only | **Missing in GitHub** |
| Governance | Kat protocol | Governance spec v1 | `GOVERNANCE_AND_REVIEW.md` + review policy | **Partially aligned** |
| Mathematics engine | Placement + workbook v1 (57 generators / 17 bands) | Pilot nodes for 12 math topics | v3 engine, 33 subjects, 218 templates, audits | **GitHub ahead** |
| Programming curriculum | 26-unit security/engineering charter; units 00–02 built in Notion | Unit 00–02 node specs | 31 general modules incl. security, RE, kernel, forensics | **Themes present, unit ladder absent** |
| StitchReaperOS terminal | Specs v0.1–v0.4 + reconciliation | — | `stitchreaperos/` terminal, boot, VFS, tests | **GitHub ahead** |
| StitchReaperguildOS 20-layer scaffold | Built (empty except Vera) | — | Absent | **Missing in GitHub** |
| Workspace5 live tree (`GROK_log`, `art/`, `src/`, `vera_core/`) | Specified + scaffolded | — | Absent | **Missing in GitHub** |
| Vera Bishop engine | VERIFIED v5 core + history | Identity/personality docs | `vera_bishop/` tree (perception, affect, memory, action) | **Partially ported** |
| Vera v4.7 production rules / ThoughtLattice | In unopened zips | Referenced | Absent | **Missing everywhere accessible** |
| Bridge Trace Contract v0 | Specified only | — | Absent | **Never implemented** |
| Game layer (desktop, dock, physics, VFS UI, companions) | Per GROK_log, built in an older workspace | — | Absent (terminal only) | **Missing in GitHub** |
| Art reference + UI chrome tokens | `art/` in Workspace5 | — | Absent | **Missing in GitHub** |
| GROK_log session record | Canonical, 34 files | — | Only `.drive_refs/` extracts | **Missing as live log** |
| Dictionary pack | v1.7 pilot + evidence CSVs | — | v1.7 + v1.8 builders | **Aligned** |
| Books / novels | Juniper's Breeze + 12 titles | — | Absent | **Out of scope, flagged** |

### What the comparison shows

The project evolved along **three different spines**:

1. **Drive → OS and curriculum source.** The 26-unit QAZ 3.0 charter, the 20-layer `StitchReaperguildOS` scaffold, the Workspace5 tree and the GROK_log are the original operating vision. GitHub carries the *content* of this spine but almost none of its *structure*.
2. **Notion → learning science.** The four catalogs, node spec, learner state, eligibility and roadmap engine were specified in detail, with one 14-test reference implementation, and **never crossed into the repository**.
3. **GitHub → working software.** The academy catalog, lesson packs, math engine and terminal are the only parts that actually execute, but they were built as a standalone education product, not as the QAZ OS's curriculum engine.

So the gap is not missing content — it is **missing connective scaffolding**: the catalogs, the graph, the learner state, the OS control layers, and the live log that would let the three spines share one model.

---

## 3. Missing scaffolding to integrate (G1–G12)

| ID | Gap | Evidence | Integration target |
| --- | --- | --- | --- |
| **G1** | 20-layer `StitchReaperguildOS` control hierarchy absent from the repo | Drive has `00_CONTROL`…`19_LEGACY_AND_ARCHIVE`; GitHub has no such tree | `v5.3.0/os/` mirroring the layer names, each with a README stating purpose and status |
| **G2** | Workspace5 live tree never imported | `GROK_log/`, `art/`, `src/{os,terminal,game,vera,shared}`, `vera_core/`, `engines/`, `research_terminals/`, `archives/`, `tools/` exist only as a spec | `v5.3.0/workspace/` with the same top-level names; no empty placeholder sprawl beyond one README per folder |
| **G3** | Learner-state / event-ledger engine is Notion-only | Hub lists schema, ledger, event-sourced projection, 14 passing tests | New `qaz_engine/` package: events, projection, eligibility, roadmap generation, with the Notion tests ported |
| **G4** | Four-catalog model not represented in data | `academy.json` is one monolithic document | Normalize into `knowledge/`, `skills/`, `methods/`, `roadmaps/` collections joined by IDs |
| **G5** | No assessment or method records | Notion has pilots; GitHub has mastery *policy* only | `qaz_engine/data/assessments.json`, `methods.json` with provenance and evidence status |
| **G6** | 26-unit operator curriculum not built as a ladder | Charter units 00–25; GitHub programming track is 31 general modules | `qaz_academy` operator track keyed `QAZ-U00`…`QAZ-U25`, starting with 00–02 |
| **G7** | Game layer absent | GROK_log documents OS chrome, desktop/dock, physics, companions, Vera NPC; repo has terminal + VFS only | `stitchreaperos/game/` (desktop, dock, physics, companion assets, Vera panel) |
| **G8** | Vera v4.7 production rules, ThoughtLattice, Bridge Trace v0 absent | Searched `vera_bishop/`: no `production_rule`, `thoughtlattice`, or bridge-trace implementation | `vera_bishop/branches/reasoning/` + `vera_bishop/trunk/bridge.py` |
| **G9** | Art reference and UI tokens absent | Workspace5 `art/` mandatory-before-new-character-work rule | `v5.3.0/art/` with palettes, character sheets, companion refs, UI chrome |
| **G10** | GROK_log not live in the repo | Drive has 34 files; repo has extracts only | `workspace/GROK_log/` with dated session entries |
| **G11** | 21-domain / 224-subtopic map not mapped to lessons | Drive hierarchy vs 4 tracks | `qaz_academy/data/domains.json` mapping domain → subtopic → lesson IDs, gaps explicit |
| **G12** | Books/novels catalog absent | Drive has Juniper's Breeze + 12 titles | Out of academy scope; separate `archive/creative/` decision, not this roadmap's build |

---

## 4. Target hierarchy for the next snapshot (v5.3.0) — historical, never cut

> This layout was a proposal. `v5.3.0/` does not exist and is not a work target;
> see [documentation/00_MASTER_PLAN.md](documentation/00_MASTER_PLAN.md) §4.

Do **not** edit `v5.2.0/`. New work lands in the working tree; the earlier proposal
was a complete snapshot carrying v5.2.0 forward plus:

```
v5.3.0/
├── qaz_academy/            # unchanged curriculum + operator track (G6, G11)
├── qaz_engine/             # NEW: events, learner state, eligibility, roadmap gen (G3–G5)
│   ├── events/             # append-only ledger
│   ├── state/              # deterministic projection
│   ├── eligibility/        # rule matrix
│   ├── roadmap/            # pathway generation
│   └── data/               # methods, assessments, sample learner states
├── stitchreaperos/         # terminal (existing) + game layer (G7)
├── vera_bishop/            # existing tree + reasoning branch + bridge (G8)
├── workspace/              # Workspace5 tree + GROK_log (G2, G10)
├── os/                     # 20-layer control scaffold (G1)
├── art/                    # reference + tokens (G9)
├── math_engine/            # unchanged
├── scripts/                # builders, now emitting catalog + engine fixtures
└── docs/                   # charter, review gates, decisions, this roadmap
```

Root also carries `MASTER_ROADMAP.md` (this file), `docs/COVERAGE_LEDGER.md`, and `docs/DECISIONS.md`.

---

## 5. Fifty small todos (quick wins, ≤ half a day each)

| ID | Task | Done when |
| --- | --- | --- |
| S01 | Link this roadmap from the root README | README has a "Roadmap" section pointing here |
| S02 | Add `docs/COVERAGE_LEDGER.md` | §0 of this file extracted and dated |
| S03 | Add `.gitattributes` (LF normalization for md/py/json) | Checkout is stable across platforms |
| S04 | Add `CONTRIBUTING.md` (lesson + review rules) | Rules match the 13-part standard |
| S05 | Add a PR checklist template | Checklist covers tests, sources, review status |
| S06 | Add CI workflow running the 1,563 tracked test functions | Green on push |
| S07 | Add Python 3.11 + 3.12 matrix | Both green |
| S08 | Add `Makefile` targets `validate/test/build/export` | Each target runs the documented command |
| S09 | Add version + test-count badge to README | Badge matches `VERSION` |
| S10 | Test that all 47 source IDs resolve | Failure on unknown source |
| S11 | Add relative-link checker for docs | Broken links fail CI |
| S12 | Add duplicate-source detector | Duplicate URLs reported |
| S13 | Add lesson-ID uniqueness report | Zero collisions |
| S14 | Add prerequisite-cycle report command | Prints cycles or "none" |
| S15 | Export prerequisite graph to DOT/JSON | File generated from catalog |
| S16 | Add JSON Schema for `academy.json` | Schema validates the current file |
| S17 | Validate catalog against the schema in tests | Test added and green |
| S18 | Add sample learner-state fixture | Fixture replays deterministically |
| S19 | Add assessment-record fixture | Validates against schema |
| S20 | Add method-record fixture | Validates against schema |
| S21 | Add `CHANGELOG.md` seeded from v5/v5.2 notes | Covers v4→v5.2 |
| S22 | Add `RELEASE_CHECKLIST.md` | Matches the release process used here |
| S23 | Tag `v5.2.0` in git | Tag points at the snapshot commit |
| S24 | Add version-sync test (`VERSION` vs catalog) | Fails on mismatch |
| S25 | Add `docs/ARCHITECTURE.md` | Describes catalog → site → engine flow |
| S26 | Add `docs/DECISIONS.md` ADR log | First ADRs: version folders, deploy key, schema split |
| S27 | Add a QAZ glossary | Terms used across tracks defined once |
| S28 | Add lesson front-matter linter | All 374 packs pass |
| S29 | Add site smoke test for required DOM IDs | Test fails if explorer breaks |
| S30 | Add site internal-link check | No dead anchors |
| S31 | Accessibility pass on the explorer | Labelled controls, contrast checked |
| S32 | Add print stylesheet for lesson packs | One lesson prints without nav clutter |
| S33 | Language-art export/import round-trip test | JSON survives export→import |
| S34 | Assert math bridge covers 87/87 lessons | Test added |
| S35 | Add workbook-catalog drift check | Regenerating does not change SHAs unexpectedly |
| S36 | Run all four Node audits in CI | 62k/65.4k/15.75k checks green |
| S37 | Document the 33 workbook subjects | Reference table generated |
| S38 | Add dictionary-pack checksum test | v1.7/v1.8 hashes verified |
| S39 | Add `dictionary_pack/README.md` | Explains builders and outputs |
| S40 | Add a terminal demo transcript | `stitchreaperos` session recorded as text |
| S41 | Encode terminal spec conformance list | Each spec clause mapped to a test |
| S42 | Add VFS path-traversal safety tests | Escape attempts rejected |
| S43 | Add `vera_bishop` import smoke test | Package imports cleanly |
| S44 | Add Vera decision log | Personality/bridge choices recorded |
| S45 | Add `GROK_log/2026-10-25.md` | Session entry written |
| S46 | Refresh `drive_organization/DRIVE_INVENTORY.md` | Reflects current Drive tree |
| S47 | Triage `drive_organization/REVIEW_QUEUE.md` | Every item has an owner/status |
| S48 | Add review-ownership matrix per track | Physics/topology/computability owners named |
| S49 | Generate `docs/MISSING_SCAFFOLDING.md` from §3 | Gap table published as its own file |
| S50 | Add a Mermaid repo map to the README | Renders on GitHub |

---

## 6. Twenty-five major todos (multi-week, each with an exit test)

| ID | Milestone | Exit test |
| --- | --- | --- |
| **M01** | Establish `v5.3.0` snapshot layout and living-docs convention | New folder builds, tests pass in snapshot, v5.2.0 untouched |
| **M02** | Implement the four-catalog data model (knowledge/skills/methods/roadmaps) | Generator emits all four catalogs; referential integrity test passes |
| **M03** | Port the Notion learner-state + event-ledger reference implementation | 14+ tests pass, replay is idempotent, supersession handled |
| **M04** | Build deterministic eligibility evaluator | 12-case rule matrix passes against fixtures |
| **M05** | Build roadmap generation engine over the prerequisite graph | Same learner state produces identical pathway |
| **M06** | Populate method catalog pilot with provenance | Every record has origin, evidence status, version |
| **M07** | Build assessment catalog + mastery evidence pipeline | Mastery claim rejected without artifact + defence |
| **M08** | Map 21 domains / 224 subtopics to tracks and lessons | Coverage report: mapped, partial, unmapped |
| **M09** | Author the 26-unit operator curriculum (QAZ-U00…U25), full 00–02 | Units 00–02 have 13-part packs + labs; 03–25 scaffolded |
| **M10** | Build an isolated, ROE-first security lab harness | No lab touches host; scope enforced in code |
| **M11** | Import the 20-layer `StitchReaperguildOS` scaffold | 20 layers present, each with purpose/status README |
| **M12** | Migrate Workspace5 tree + GROK_log into the repo | `workspace/` documented; log continues from Drive |
| **M13** | Build the StitchReaperOS game layer (desktop, dock, physics, companions) | Boot → login → desktop → open terminal works |
| **M14** | Port Vera v4.7 production rules + ThoughtLattice | Rule traces explain a reply; tests cover the lattice |
| **M15** | Implement Bridge Trace Contract v0 end-to-end | One real verb round-trips Shell → Python → Shell with audit |
| **M16** | Build art reference + UI chrome tokens | Palette/tokens consumed by the site and game |
| **M17** | Normalize `academy.json` into a queryable node/edge graph | Graph queries replace ad-hoc scans |
| **M18** | Build the assessment engine with rubric scoring | A scored artifact yields mastery evidence, not a checkbox |
| **M19** | Ship explorer v6: search, progress, evidence capture, offline | Progress survives reload; evidence exports as JSON |
| **M20** | Dictionary pack v2 with evidence CSVs and review queue | Import validates against schema; review queue populated |
| **M21** | Run specialist review for physics, topology, computability, biology | Named reviewers sign off or list defects |
| **M22** | CI/CD: tests, audits, signed release artifacts | Tag produces artifacts + checksums |
| **M23** | Publish a documentation site generated from the repo | Docs build from source, no hand-copied HTML |
| **M24** | Governance: review board, version policy, rollback drills | One rollback exercised end-to-end |
| **M25** | Automate the Drive/Notion/GitHub drift audit | Report lists new, changed, missing records per source |

---

## 7. Sequencing

**Wave 1 — Make the repo truthful (1–2 weeks).** S01–S09, S21–S26, M01, M22, M23, M24. Nothing new is invented; the existing build is documented, tested in CI, and versioned correctly.

**Wave 2 — Cross the Notion architecture into code (3–6 weeks).** M02–M07, S16–S20, S49. This is the highest-value gap: the learning engine exists as specification and one 14-test implementation, and has never run inside the academy.

**Wave 3 — Reconcile breadth (4–8 weeks).** M08, M09, M10, M17, M18, S10–S15. Map the 21 domains, build the operator ladder, and connect the four tracks to one graph.

**Wave 4 — Rebuild the OS spine (6–12 weeks).** M11, M12, M13, M14, M15, M16, S40–S44. Import the 20-layer scaffold, the Workspace5 tree and the game layer; make the bridge executable.

**Wave 5 — Review and scale (ongoing).** M19–M21, M25, specialists, learner pilots, drift audits. Only after the pilot passes should curriculum population expand — the Notion stop conditions apply.

---

## 8. Review gates and stop conditions

Adopted from `QAZ Governance & Curriculum Evolution Specification v1` and the Notion implementation roadmap. **Do not scale** while any of these is true:

- unresolved ontology conflicts between the 13-part and 14-section node schemas
- false prerequisites in the graph
- roadmap decisions that cannot be explained from learner state
- mastery logic that accepts a score without a product and defence
- workload that cannot be scheduled inside the declared hours
- loss of provenance for any lesson, method or assessment
- no rollback path for a curriculum version

Every lesson, pack and assessment remains a **reviewed candidate** until a subject specialist checks the claims, runs the examples in the declared runtime and pilots the assessment with learners. A green test suite proves the catalog is internally consistent; it does not prove the content is correct.

---

## 9. Comparative review — what evolved, what did not

**Evolved and landed in GitHub.** The QAZ Academy catalog (374 lessons, 47 sources), the 13-part lesson standard enforced in code, the mathematics engine (v3, 33 subjects, 218 templates, four audit harnesses), the StitchReaperOS terminal with a real VFS and test suite, Vera Bishop's Python structure, the dictionary pack, and the Drive reconciliation records. These are executable and verified — 1,563 tracked test functions, zero validation errors, fresh-clone reproducible.

**Evolved but stayed in Notion.** The four-catalog data model, controlled node specification, prerequisite and dependency graph, assessment and mastery specification, roadmap generation engine, learner-state schema, event ledger, event-sourced projection, eligibility evaluator, method and assessment pilots, governance and analytics models. The project's most sophisticated thinking is here and has never been executed inside the repository.

**Evolved but stayed in Drive.** The 20-layer `StitchReaperguildOS` scaffold, the Workspace5 live tree, the GROK_log, the 21-domain/224-subtopic hierarchy, the 26-unit QAZ 3.0 charter with its security labs, the art reference, and the game-layer research. The OS vision is still a folder structure, not software.

**Did not evolve anywhere accessible.** Vera's v4.7 production-rule engine and ThoughtLattice (locked in unopened archives), Bridge Trace Contract v0 (specified, never implemented), the game layer's physics and desktop code (described in logs, not recovered), and the 12 unfiled novels.

**The integration decision this roadmap makes.** The repo becomes the single execution surface: Notion's engine moves into `qaz_engine/`, Drive's control layers move into `os/` and `workspace/`, and the academy stays in `qaz_academy/`. The version folders stay immutable; the living documents (`MASTER_ROADMAP.md`, `docs/DECISIONS.md`, `docs/COVERAGE_LEDGER.md`) sit at the root and point into whichever snapshot is current.

---

## 10. Known gaps and unread inventory

These are **not** done and must not be reported as done:

- Specialist review of the advanced-physics, topology, computability and stochastic-process packs
- Audio (deliberately last) and generated images (deliberately excluded — language-art cards stay editable)
- The 200+ creative-writing documents, the four multi-gigabyte archives, and all `alchamystic@gmail.com` content
- The ~40 individual Notion specification pages beyond the hub's status summary
- The 12 unfiled novels and the `BOOKS_AND_NOVELS` catalog decision
- `VBStruct` vs `scaffolding VB` — still unresolved, still blocking OS-level structure
- The "Thomas Compendium" / "Hacker's Delight" compendium referenced in Notion — inventoried by title only

---

## 11. Change log

| Date | Change |
| --- | --- |
| 2026-10-25 | v1.0 — first integrated roadmap across Drive, Notion and GitHub; 12 gaps, 50 small todos, 25 major todos, sequencing and review gates. |
| 2026-10-25 | Ratification pass: [`catalog/RATIFICATION_2026-10-25.md`](catalog/RATIFICATION_2026-10-25.md) replaces this document as the build-status authority and carries the 63-task master checklist. Vera ships 5.2.1 (layered register, StitchRIP `vera` builtin); root `stitchreaperos/` restored from the frozen copy after being found source-less. `v5.3.0` still means the next whole-repo snapshot — the Vera patch does not take that number. |
| 2026-11-15 | Reconciled working-tree counts to 121 modules / 374 lessons / 373.2 h and 1,420 tracked tests (historical); kept the frozen `v5.2.0` snapshot at 120 modules / 360 lessons / 357.8 h. |
