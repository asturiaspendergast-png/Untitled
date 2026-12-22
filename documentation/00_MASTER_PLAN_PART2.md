# 00 — Master plan, Part 2

**Part 2 of [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) · Version 4.23 · 2026-12-02**
**Owner: Thomas R. Gilbert II (StitchReaper)**

This part carries §1 what was found, §2 the verified truth and status table, §4
phases and gates, and §7 the supersession map, verbatim and with their original
numbering. Part 1 keeps §0 the one-page answer, §3 the ruling, §5 the work laws,
§6 what is out of scope, and §8 the change log with the current totals.

**Current figures, re-derived 2026-12-03 (OS-T) and 2026-12-04 (OS-L) from the ledgers, not from prose:**

| Ledger | Full ID range | Done | Partial | Open/blocked | Source |
|---|---:|---:|---:|---:|---|
| OS-L | 136 | 24 | 5 | 107 | [`V01.02`](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md) item-status table |
| OS-T | 40 | 24 | 2 | 14 | [`V01.03`](volumes/V01_OPERATING_SYSTEMS/V01.03_TOOLS_AND_PACKAGES.md) State column |

OS-L: 24 DONE, 5 PARTIAL and 57 BLOCKED rows over OS-L-001–OS-L-086, plus the 50
Phase L10 rows (OS-L-087–OS-L-136) that carry no state row and count as
open/blocked. OS-T: 24 done, 2 partial and 4 open over the 30 rows with a State
column, plus OS-T-031–OS-T-040, which carry none and count as open/blocked. A
figure attached to a date is that date's observation, not a current count.

---

## 1. What was found

### 1.1 The planning layers that existed

| Layer | Document | Date | What it still does well | Why it is not the plan |
|---|---|---|---|---|
| Root roadmap | `MASTER_ROADMAP.md` | 2026-10-25 | Best Drive/Notion/GitHub comparison; G1–G12 gaps | Targets a `v5.3.0/` snapshot that was never created; predates Linux, UE5, the session service and the applications registry |
| Documentation set | `docs/000_START_HERE.md` + 16 volumes, 163 parts | 2026-11 | Deepest description of the estate; generated indexes | Describes; does not sequence. Its own status table is partly historical |
| Drive catalogue | `catalog/00_MASTER_INDEX.md`, `STATUS.md`, `NEXT_30.md` | 2026-10-25, rechecked 2026-11-17 | Authoritative for Drive/Notion inventory | Not a build plan; explicitly says so |
| Applications registry | `applications/README.md`, `registry.json` | 2026-11-18 | Real approval evidence, 10 apps | Classifies apps; does not order the OS work |
| Track notes | `linux/TODO.md`, `linux/docs/*`, `ue5/*` | 2026-11-14 → 18 | Exact commands and exit tests | Each covers one track; no shared priority or supersession |
| Intake plans | `.qaz_import/QAZ_3.0_MASTER_*`, `.juniper_source/master_plan.md`, `intake/.../MASTER_PLATFORM_ROADMAP.md` | 2025–2026 | Source material and charter language | Historical input, not current state |

### 1.2 The drift, named

These are the things that “feel off”. They are real, and each has a fix in this set.

| ID | Drift | Evidence | Fix |
|---|---|---|---|
| **D1** | Five planning authorities, no single source | Root roadmap, docs set, registry, track TODOs, Drive catalogue all claim currency | This folder is the planning source; the others are indexed evidence ([`02_INDEX`](02_INDEX.md)) |
| **D2** | The root roadmap plans a snapshot that does not exist | `MASTER_ROADMAP.md` §4 targets `v5.3.0/`; the tree has only `v0.4.0/` and `v5.2.0/` | Plans now target the **checked-out repository**, not a future snapshot |
| **D3** | OS progress is measured in folders, not boots | The Drive `StitchReaperguildOS` 20-layer scaffold is “almost entirely empty”; Linux has 192 recipe/staging tests (190 pass, 2 skip) and three edition ISOs, but 0/6 live cells | Gate E4 requires a booted, installed image; folder counts and a built ISO are not evidence |
| **D4** | “Approved” is read as “shipped” | 7 approved apps, 0 running in an installed OS | Approval and migration are separate states ([`01_PROJECT_REGISTER`](01_PROJECT_REGISTER.md)) |
| **D5** | The terminal exists three times conceptually | Python `stitchreaperos/` (canonical), Godot shell client, UE5 `SessionClient` | One wire contract in [`06_CONTRACTS_AND_RISKS`](06_CONTRACTS_AND_RISKS.md); clients are clients |
| **D6** | Counts drifted between documents | Vera 545 in `vera_bishop/README.md` vs 718 measured; StitchRIP 522 vs 532; QAZ 360 vs 374 lessons | Verified table below; generated docs own counts |
| **D7** | Generated and hand-written docs can drift; strict mode refuses an unclean index | `make docs-check` renders the checked-out files and exits 0 only when every generated part and count matches; on the clean committed tree, strict/CI mode also exits 0 | Plan counts are checked by `documentation/tools/check_plan.py`; the docs generator stays separate |
| **D8** | Versions are per-package with no map | QAZ catalog 5.2.0, package 5.4.93, Vera 5.2.54, OS 0.1.0, snapshots v0.4.0/v5.2.0 | Version register in [`01_PROJECT_REGISTER`](01_PROJECT_REGISTER.md) |
| **D9** | Scope expands while the first armor gate is unproven | Novels, 26-unit operator curriculum, UE5, art, dictionary all active | Freeze rule in §3.3 |
| **D10** | Research is ad hoc | Distro facts have URLs; most other claims do not | [`03_RESEARCH_PROTOCOL`](03_RESEARCH_PROTOCOL.md) with dated source ledger |

### 1.3 Coverage ledger (honest)

**Read in full this pass:** `MASTER_ROADMAP.md`, `README.md`, `docs/000_START_HERE.md`,
`docs/volumes/V100_indexes/V100.01_document_index.md`, `applications/README.md` and
`registry.json` (summary), `catalog/00_MASTER_INDEX.md` (through §9), `linux/README.md`,
`linux/TODO.md`, `linux/docs/00`–`06`, `ue5/README.md`, `ue5/DECISION.md`,
`stitchreaperos/README.md`, `vera_bishop/README.md`, `android_host/README.md`.

**Indexed only (title, count, or first section):** the other 160 `docs/volumes/` parts,
`catalog/STATUS.md`, `catalog/NEXT_30.md`, `drive_organization/DRIVE_INVENTORY.md`,
`qaz_academy/README.md`, `OWNERSHIP_AND_LICENSES.md`, `CONTRIBUTING.md`,
the 10 `applications/*/APP.md` files, `docs/superpowers/*`.

**Not reviewed:** `intake/` (212 MB of pulls), `.archive-staging/`, `artifacts/`,
`v0.4.0/`, `v5.2.0/`, the novels, the 462 MB root zip, and every Drive item that the
catalogue marks `NOT_ENUMERATED`. No claim here depends on them.

**Audited 2026-11-18:** the test, application and Linux claims below were re-run in
this workspace; skipped tests are not counted as passes. Claims that remain
recorded-only are labelled that way. The distro facts carry sources and access dates.

---

## 2. Verified truth, 2026-12-02

Core, Linux and UE5 counts and checks were last re-measured 2026-12-02 on the
clean committed tree.

### 2.1 Applications

`python3 applications/check.py` → `OK applications=10 approved=7 incomplete=3`.

| Tier | App | Canonical path | Version | Evidence | Gate |
|---|---|---|---|---|---|
| Approved | StitchRIP terminal | `stitchreaperos/` | 0.4.0 | 679 tests, real PTY; static ownership scan; staged in the OS payload allow-list | launched from a booted image |
| Approved | QAZ Academy | `qaz_academy/` | 5.4.93 | 200 tests, 0 validation errors | specialist review |
| Approved | Vera Bishop core | `vera_bishop/` | 5.2.54 | 718 tests, 5 skipped | export/forget covenant |
| Approved | Reference desktop | `desktop/` | 0.1.0 | 7 host tests, browser pass | decide default session |
| Approved | Math engine | `math_engine/` | 3.0.0 | audits + 11 bridge tests | package for OS |
| Approved | QAZ Persona | `split_repos/qaz-persona/` | split checkout | 107 tests | separate repo release |
| Approved | Godot session shell | `vera_bishop/limbs/godot_project/` | unreleased | 7/7 smokes, 1280×720 pass | frozen; fallback only |
| Incomplete | Linux OS image | `linux/` | 0.1.0 | 192 tests, 2 skipped; 24/40 OS-T rows done (2 partial, 14 open/blocked); 24/136 OS-L rows done (5 partial, 107 open/blocked); all three ISOs and their checksums built, none booted; status/status-JSON/doctor healthy, launcher, keyboard-surface, identity-boundary, menu-policy, preview-cache, loopback, payload-budget, locale-defaults, package-removal, font-coverage, licence-audit, dependency, payload-uninstall, apt-repo, docs-bundle, minimal-variant and recovery-design checks green on staged payload | **boot, install** |
| Incomplete | Android host | `android_host/` | unreleased | probe skips cleanly | device proof |
| Incomplete | Dictionary pack | `dictionary_pack/` | v1.7/v1.8 pilot | check passes: 8 files, 2,196,022 bytes | pilot completion |

### 2.2 Tests and content

| Suite | Result |
|---|---|
| Vera | `Ran 718 tests`, OK, 5 skipped |
| StitchRIP | `Ran 679 tests`, OK |
| QAZ Academy | `Ran 200 tests`, OK |
| Docs | `Ran 13 tests`, OK |
| Linux recipe/staging | `Ran 192 tests`, OK, 2 skipped (no browser) |
| UE5 scaffold | `Ran 83 tests`, OK |
| **Core total** | **1,464 run: 1,459 pass, 5 skipped** |
| **With Linux + UE5** | **1,739 run: 1,732 pass, 7 skipped** (Linux 192 run/2 skip, UE5 83 pass) |

QAZ catalog: **4 tracks · 121 modules · 374 lessons · 373.2 learner hours**, 47 sources,
36 language-art cards. Domain coverage: 121 of 224 subtopics mapped, 103 open.

### 2.3 What does not exist

- No `ok` live cell (one Hyprland BIOS boot reaches SDDM; the UEFI cell reaches GRUB's menu with the font glyphs missing), no installer run, no installed system.
- No Unreal Engine build, no `.uasset`, no Slate terminal widget.
- No Android APK built here, no device run.
- No cloth simulation, no GPU-quality render review, no 49-bone GLB.
- No specialist curriculum review, no learner pilot.
- No fused multi-OS image.

---

## 4. Phases and gates

Evidence levels are defined in [`04_GATES.md`](04_GATES.md). A phase is done when
its gate is evidenced, not when its checklist is ticked.

| Phase | Scope | Exit gate | Evidence artifact |
|---|---|---|---|
| **0** | Consolidate planning; freeze scope; verify counts | `check_plan.py` exits 0; §2 counts reproduce | this folder |
| **1** | Build host + three ISOs | 3 ISOs + 3 `.sha256`, `make iso-check` exits 0 | `linux/dist/`, dated build note |
| **2** | Boot matrix | `smoke.json` shows 6/6 cells `ok` for live boot | `linux/build/smoke/` |
| **3** | Offline install + first boot | 6/6 install and first-boot phases ok; installed disk boots without medium | `smoke.json`, serial logs |
| **4** | Session + payload proof | All 9 launchers open from an installed desktop; QAZ/Gem/StitchRIP/Vera work offline | screenshots, journal excerpt, `docs/builds/` |
| **5** | Maintainability | Payload `.deb` install/uninstall; signed local repository; `stitchreaperos` status, status `--json` and doctor commands, launcher contract and dependency audit (proved on staged payload); recovery path exercised | package test log, restore record |
| **6** | Release 0.1.0 | Signed checksums, release notes, named hardware matrix, no claim above evidence | release tag + notes |
| **7** | Second OS track | Android **or** Windows reaches E3 with device/VM evidence | device log or VM capture |
| **8** | Fusion evaluation | Both tracks E4; shared contract tests pass on both | fusion decision record |

### 4.1 Master todo checklist

Checked rows have the named evidence. Unchecked rows are blocked or unproven, not
“in progress”.

- [x] **Phase 0 — planning truth.** `python3 documentation/tools/check_plan.py` exits 0; the index links resolve; 1,909 numbered items are indexed.
- [x] **Linux L0 — truth and evidence.** `make -C linux check` = 182 tests, 2 explicit browser skips; `make -C linux status` = healthy, `make -C linux status-json` = schema-1 report with six tool versions, `make -C linux doctor` = no fault, `make -C linux launcher-contract` = 9 primary surfaces, `make -C linux keyboard-surface` = 11 surfaces and 11 accelerators in the one GNOME edition, `make -C linux identity-boundary` = 2 live boot entries and 0 installed autologins, `make -C linux menu-policy` = 11 additive launchers and 0 upstream app shims, `make -C linux preview-cache` = seven no-store/no-cache responses, `make -C linux loopback-only` = public bind refused and packaged entry points pinned, `make -C linux payload-budget` = 27,142,608 bytes in 786 files inside a 34,000,000-byte total with 11 component caps, `make -C linux locale-defaults` = en_US.UTF-8, Etc/UTC and us on pc105 across seven agreeing files, `make -C linux font-coverage` = 374 lesson files, 88 distinct non-ASCII characters and 10,099 occurrences covered by 5 declared scripts and 2 providers, `make -C linux licence-audit` = 54 shipped packages, 54 declarations, 2 resolved from in-tree evidence and 52 explicit gaps, `make -C linux package-groups` = 9 declared groups, 54 packages, 20 required anchors and 0 duplicates, `make -C linux package-removal` = 9 protected capabilities and 62 removable simulations re-validated against the ledger, `make -C linux payload-deps` = no dependency outside the shared base on the staged payload, `make -C linux payload-uninstall` = 841 files (786 payload) removed with 1 unit, 16 launchers, 8 wrappers, 29 help files and 0 leftovers, `make -C linux apt-repo` = one payload package, a signed `Release`, a binary public key and a successful isolated `apt-get update` while unsigned and tampered metadata are rejected, `make -C linux docs-bundle` = 20 documents, 21 local HTML pages and 0 network references, `make -C linux minimal-variant` = 71 base packages, 5 removed, 66 remaining and all 9 protected capabilities retained with no image, and `make -C linux recovery-design` = 3 restored groups, 6 exclusions, 7 flow steps, 5 failure cases and 4 unimplemented items (design only, no command); `make -C linux evidence` = L0 E1, L6 E2, other phases E0.
- [x] **Phase 1 / G-L1 — three ISOs.** GNOME and Plasma built 2026-12-02, Hyprland 2026-12-04, each with a `.sha256`; the later Hyprland rebuilds are not sidecar'd, and `make iso-check` ran in the guest, not on this host.
- [ ] **Phase 2 / G-L2 — boot matrix.** Open: 0/6 live cells are `ok`. QEMU 8.2.2 and OVMF from `.tools` ran the Hyprland BIOS/UEFI cells; BIOS reaches SDDM, UEFI reaches GRUB's menu with missing font glyphs. Neither selects an entry.
- [ ] **Phase 3 / G-L3 — offline install and first boot.** Blocked: no installer run or installed disk.
- [ ] **Phase 4 / G-L4 — session and payload proof.** Blocked: no Linux display session; nine launchers are staged but unopened.
- [ ] **Phase 5 / G-L5 — maintainability.** Staged status, status JSON and doctor, launcher contract, keyboard surface, additive menu policy, preview cache headers, loopback-only binding, lesson font coverage, licence declaration coverage, dependency audit, package-group split, package ledger, offline help, hardware report, two-build manifest and generated known issues pass; the payload `.deb` builder/extraction proof and signed local repository proof pass; `apt install`/uninstall, update/rollback and recovery remain open.
- [ ] **Phase 6 / G-L6 — release 0.1.0.** Blocked: no signed, reproducible release artifacts.
- [ ] **Phase 7 — second OS track.** Blocked by design until Linux E4/E5; Android and Windows stay separate.
- [ ] **Phase 8 — fusion evaluation.** Blocked: requires Linux E4/E5, one other track E3, and owner sign-off.
- [ ] **Installed wrapper proof.** `/usr/local/bin/stitchreaperos` and `/opt/stitchreaperos/status.py` are staged and tested; no real `/opt` install has executed the wrapper.

Phase 1 ran outside this runner's own build path: the GNOME/Plasma ISOs were
built in a Debian 13.8 KVM guest on 2026-12-02 and the Hyprland ISO on
2026-12-04; the later Hyprland images were reassembled host-side with `xorriso`
from `.tools/iso-root`. This runner still has no root, so `make iso-check`
cannot run here; `/dev/kvm` is readable and QEMU 8.2.2/OVMF from `.tools` ran the
boot attempts. Phase 2 stays open at 0/6 live cells.

### 4.2 Project checklists

[`08_PROJECT_CHECKLISTS.md`](08_PROJECT_CHECKLISTS.md) has one gate-ordered checkbox
list for each of the 21 registered projects. It is the fastest way to see what is
next without reading every roadmap. Linux leads; the sibling OS checklists are
non-blocking and start only after Linux E5.

| Project group | Projects | Checklist |
|---|---|---|
| Operating systems | OS-LINUX, OS-ANDROID, OS-WINDOWS, OS-FUSION, OS-MACOS, OS-BSD, OS-EMBEDDED | [§ OS](08_PROJECT_CHECKLISTS.md#os-linux--p0) |
| Shell and front ends | SH-TERMINAL, SH-SESSION, FE-DESKTOP, FE-GODOT, FE-UE5 | [§ Shell](08_PROJECT_CHECKLISTS.md#sh-terminal--p1-support) |
| Applications | VERA, QAZ-ACADEMY, QAZ-PERSONA, MATH, GEM | [§ Apps](08_PROJECT_CHECKLISTS.md#vera--p2) |
| Assets and corpus | ART, CORPUS | [§ Data](08_PROJECT_CHECKLISTS.md#art--p3) |
| Support | INFRA, DOCS | [§ Support](08_PROJECT_CHECKLISTS.md#infra--p1-support) |

### 4.3 Embellishment expansion

v4.0 adds **520 new backlog ideas** in eight second-pack volumes. They are not
commitments and did not change the committed baseline recorded at that time. Each
pack extends the existing backlog for its volume; the full per-file counts are in
[`02_INDEX`](02_INDEX.md) §2.

| Volume | New pack | Items | Focus |
|---|---|---:|---|
| V01 OS | [`V01.10`](volumes/V01_OPERATING_SYSTEMS/V01.10_OS_BACKLOG_II.md) | 110 | supply chain, installer, boot, accessibility, security, hardware, Windows, Android, fusion |
| V02 Shell | [`V02.08`](volumes/V02_SHELL_SESSION_FRONTEND/V02.08_SHELL_BACKLOG_II.md) | 70 | terminal UX, protocol, desktop, Godot, UE5, conformance |
| V03 Vera | [`V03.03`](volumes/V03_VERA_BISHOP/V03.03_VERA_BACKLOG_II.md) | 60 | memory, cognition, body, adapters, safety, evidence |
| V04 QAZ | [`V04.03`](volumes/V04_QAZ_ACADEMY/V04.03_QAZ_BACKLOG_II.md) | 70 | review, assessment, curriculum, explorer, data, pilots |
| V05 Persona/Math/Gem | [`V05.06`](volumes/V05_PERSONA_MATH_GEM/V05.06_PERSONA_MATH_GEM_BACKLOG_II.md) | 50 | evaluation, symbolic checks, Gem UX |
| V06 Art | [`V06.03`](volumes/V06_ART_AND_ASSETS/V06.03_ART_BACKLOG_II.md) | 50 | tokens, rigs, textures, pipeline, licensing |
| V07 Corpus | [`V07.03`](volumes/V07_CORPUS_AND_DATA/V07.03_CORPUS_BACKLOG_II.md) | 50 | catalogue, provenance, dictionary, preservation |
| V08 Infra/Docs | [`V08.05`](volumes/V08_INFRA_RELEASE_DOCS/V08.05_INFRA_DOCS_BACKLOG_II.md) | 60 | CI, release, docs, testing, supply chain, disaster recovery |

### 4.4 OS-layer expansion (v4.22)

The OS layer is now seven separately maintainable projects in one volume: Linux
leads, Android and Windows remain siblings, and macOS, BSD and embedded/RTOS are
new P4 siblings with their own roadmaps, dependencies and done definitions. Fusion
is still last and still needs Linux E4/E5 plus one sibling at E3.

| Project | Roadmap | New items | Done definition |
|---|---|---:|---|
| OS-MACOS | [`V01.11`](volumes/V01_OPERATING_SYSTEMS/V01.11_OS_MACOS_ROADMAP.md) | 42 | Signed, notarized native bundle on named Apple Silicon and Intel Macs |
| OS-BSD | [`V01.12`](volumes/V01_OPERATING_SYSTEMS/V01.12_OS_BSD_ROADMAP.md) | 38 | Native FreeBSD `pkg`, `rc.d`, jail isolation and ZFS rollback |
| OS-EMBEDDED | [`V01.13`](volumes/V01_OPERATING_SYSTEMS/V01.13_OS_EMBEDDED_ROADMAP.md) | 42 | Headless bridge on a named board, or a documented rejection |
| OS-LINUX expansion | [`V01.02`](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md) | 50 | Promoted hardening, installer, session and accessibility items |
| OS-WINDOWS expansion | [`V01.04`](volumes/V01_OPERATING_SYSTEMS/V01.04_OS_WINDOWS_ROADMAP.md) | 20 | ConPTY, packaging, offline and clean-uninstall proof |
| OS-ANDROID expansion | [`V01.09`](volumes/V01_OPERATING_SYSTEMS/V01.09_OS_ANDROID_ROADMAP.md) | 20 | Storage, protocol, signing and device proof |
| OS-FUSION expansion | [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md) | 12 | Four-family difference matrix and cross-track movement |
| Original tooling | [`V01.03`](volumes/V01_OPERATING_SYSTEMS/V01.03_TOOLS_AND_PACKAGES.md) | 10 | Tool identity, state ownership, offline and provenance contracts |
| OS backlog III | [`V01.14`](volumes/V01_OPERATING_SYSTEMS/V01.14_OS_BACKLOG_III.md) | 80 | Cross-family, release, port and research embellishments (backlog) |

Totals after the expansion: **65 files, 1,909 items = 729 committed + 1,180
backlog; 21 projects; 8 volumes**. The added sibling tracks are not claims: none
has a host run, and the Linux gates remain the only executable OS path.

---

## 7. Supersession map

| Question | Authoritative document |
|---|---|
| What is the order of work across projects? | this file |
| What state is a project in? | [`01_PROJECT_REGISTER.md`](01_PROJECT_REGISTER.md) |
| What exactly do I do next? | [`07_NEXT_STEPS.md`](07_NEXT_STEPS.md) |
| What is the Linux build procedure? | `linux/docs/04_BUILD_AND_TEST.md` (execution detail) |
| What does the Debian build host need, package by package? | [`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md) |
| What is the Linux acceptance test? | [`V01.02`](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md) (gate) + `linux/TODO.md` (steps) |
| Why Debian, and when would that change? | [`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md) |
| Is an app approved? | `applications/registry.json` |
| What does the estate contain? | `docs/volumes/` (V01–V100) |
| What is in Drive/Notion? | `catalog/00_MASTER_INDEX.md` |
| What is the terminal wire protocol? | [`06_CONTRACTS_AND_RISKS.md`](06_CONTRACTS_AND_RISKS.md) §1 |
| Why was a choice made? | [`05_DECISIONS.md`](05_DECISIONS.md) |
| What is risky? | [`06_CONTRACTS_AND_RISKS.md`](06_CONTRACTS_AND_RISKS.md) §4 |

### 7.1 Project navigation

The owner directive of 2026-12-22 sets the work order to **QAZ GEMSTONE Android
app → StitchReaperOS → Windows**, one stage at a time. Windows and Android remain
separate tracks; fusion is post-StitchReaperOS. The project-volume map in
[`02_INDEX`](02_INDEX.md) §0 is canonical and lists exactly one roadmap per
registered project; do not duplicate it here.

Historical plans are not wrong; they are **dated**. Where they conflict with this
set, this set wins for sequencing and the older document remains evidence of what
was believed at the time.
