# 01 — Project register

**Audited 2026-11-18; core, Linux, doc and workflow checks re-run 2026-12-02.** Core suites, Linux status/evidence, the application registry and the dictionary check were re-run in this workspace. One row per project. A project is a surface with a canonical
path, an owner, a gate and evidence. Snapshots, intake and archives are **not**
projects.

**Repository state (2026-12-04):** consolidation commit `9597678` is the recorded
baseline; planning tip `6d338cb` sat on top of it. The 2026-12-04 series
commits the planning corrections that were in the working tree, including this
register, the index and the next steps. The current list is in
[`00_MASTER_PLAN`](00_MASTER_PLAN.md). `make docs-check-strict` was run
afterwards in a fresh worktree of the committed tip and exits 0, so `release-gate`
has the clean index it requires. The probe bundle
`applications/evidence/2026-12-03-headless-vnc-probe/` is tracked with this set
and indexed in [`applications/evidence/README.md`](../applications/evidence/README.md);
the stray `qemu.pid` was removed. The 2026-12-05 commit records the OVMF re-run,
the Plasma artifact blocker and the tracked probe bundle. A register row is proven when
its evidence exists and is committed, not when its edit exists in the tree.

## 1. Register

| ID | Project | Canonical path | Version | State | Evidence | Blocking gate |
|---|---|---|---|---|---|---|
| **OS-LINUX** | StitchReaperOS Linux | `linux/` | 0.1.0 | three edition ISOs + checksums; one Hyprland BIOS boot to SDDM, **no session or install** | 24/40 OS-T rows done (2 partial, 14 open/blocked); 24/136 OS-L rows done (5 partial, 107 open/blocked); 192 tests, 2 skipped; status/status-JSON/doctor healthy, launcher, keyboard-surface, identity-boundary, menu-policy, preview-cache, loopback, payload-budget, locale-defaults, package-removal, font-coverage, licence-audit, dependency, payload-uninstall, apt-repo, docs-bundle, welcome-page, minimal-variant and recovery-design checks green on staged payload; payload `.deb` build/extract/uninstall and a signed local test-key apt repository proved; package groups, package ledger and offline help added; `applications/check.py` incomplete | E4: build, boot, install, first boot |
| **OS-ANDROID** | Android storage host | `android_host/` | unreleased | source + APK pipeline, no device run | probe skips cleanly | E3: built APK on a handset |
| **OS-WINDOWS** | Windows track | none | — | **not started**; Windows only degrades in StitchRIP | documented pipe fallback | E1: decision + skeleton |
| **OS-FUSION** | Multi-OS packaging | none | — | not started; contract defined | [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md) | Linux E4/E5 + sibling E3 |
| **OS-MACOS** | macOS native host | none | — | **not started**; P4 sibling, non-blocking | [`V01.11`](volumes/V01_OPERATING_SYSTEMS/V01.11_OS_MACOS_ROADMAP.md) | E3: signed bundle on a named Mac |
| **OS-BSD** | FreeBSD/OpenBSD host | none | — | **not started**; P4 sibling, non-blocking | [`V01.12`](volumes/V01_OPERATING_SYSTEMS/V01.12_OS_BSD_ROADMAP.md) | E3: native FreeBSD proof |
| **OS-EMBEDDED** | Headless RTOS bridge | none | — | **not started**; P4 feasibility sibling | [`V01.13`](volumes/V01_OPERATING_SYSTEMS/V01.13_OS_EMBEDDED_ROADMAP.md) | E1: decision + bridge proof |
| **SH-TERMINAL** | StitchRIP terminal | `stitchreaperos/` | 0.4.0 | approved | 679 tests, real PTY; static ownership scan proves no PTY allocation outside the package, with `terminal/session.py` the only production owner | bound: a foreign prompt wider than the window; no clipboard integration (OSC 52); the ownership check is static, not a runtime sandbox |
| **SH-SESSION** | Session service + wire | `stitchreaperos/session/` | 0.4.0 | approved, used by Godot | protocol v1 in `docs/SESSION_PROTOCOL.md`; hardening suite over real sockets; `session --doctor` | Godot and UE5 must run the shared conformance suite on their hosts; one service per home |
| **FE-DESKTOP** | Reference HTML shell + host | `desktop/` | 0.1.0 | approved reference | 7 host tests, browser pass | decide default session |
| **FE-GODOT** | Godot session shell | `vera_bishop/limbs/godot_project/` | unreleased | approved, **frozen** | 7/7 smokes, 1280×720 pass | fallback; no feature work |
| **FE-UE5** | UE5 front end | `ue5/` | source-only | scaffold, uncompiled | 83 tests, no engine | E2: compile + import + terminal |
| **VERA** | Vera Bishop | `vera_bishop/` | 5.2.54 | approved core | 718 tests, 5 skipped | export/forget, unwired engines |
| **QAZ-ACADEMY** | QAZ Academy | `qaz_academy/` | 5.4.93 (catalog 5.2.0) | approved content; QAZ 4.0 specs authored | 200 tests; 374 lessons; 3 QAZ 4.0 specifications | specialist review, 103 domain gaps, architecture adoption |
| **QAZ-PERSONA** | QAZ Persona | `split_repos/qaz-persona/` | split checkout | approved app and library | 107 tests; app entry tests; standalone text session | release from its own repo |
| **MATH** | Mathematics engine | `math_engine/` | 3.0.0 | approved generator | audits + 11 bridge tests | packaged for OS |
| **GEM** | Gem calculator/topology | `desktop/gem.*` | 0.1.0 | approved surface | browser interactions pass | offline proof in installed OS |
| **ART** | Art, rigs, UI tokens | `art/`, `ue5/SourceAssets/` | mixed | references + rigs | rig verifier, GLB audits | 49-bone asset absent; no cloth |
| **CORPUS** | Drive/Notion/dictionary/novels | `catalog/`, `drive_organization/`, `dictionary_pack/` | mixed | inventoried, partly unread | catalogue statuses; dictionary check passes | dictionary pilot; Notion unread |
| **INFRA** | CI, release, docs, tests | `.github/`, `Makefile`, `docs/`, `scripts/` | — | working locally, CI unobserved | 1,464 core tests, 192 Linux, 83 UE5 (1,739 combined); `check.yml` is the only workflow | CI green on a clean clone |
| **DOCS** | Documentation set | `docs/`, `documentation/` | 4.23 plan | 63-part planning set + 163 old parts | `check_plan.py` | generated/hand drift |

## 1a. App suite map

Every application project is one individual app in
[`applications/suites.json`](../applications/suites.json). An app is not a tool
inside another app. The OS is left in place and hosts the apps.

| Suite | Individual apps | Libraries | Decision |
|---|---|---|---|
| StitchReaper OS | StitchRIP terminal, Reference desktop, Godot session shell, Linux image, Android host | — | Left in place; not split. |
| QAZ | QAZ Book (Juniper's Breeze), QAZ Academy, QAZ Persona, QAZ Terminal, QAZ Calculator | Mathematics engine, dictionary pack | The terminal and calculator are separate apps. |
| Vera | Vera Bishop, Vera Panel, Vera Body | — | Core, panel and body are separate apps. |

All five QAZ apps have launch entries. `python3 -m apps list` and
`python3 applications/check.py` keep the map honest. The map groups and
launches; it does not copy source.

## 2. States, exactly

| State | Means | May be called |
|---|---|---|
| **E0 described** | A document or folder exists | “planned” |
| **E1 scaffolded** | Source files exist, parse, and have unit tests | “source-only” |
| **E2 built** | A toolchain produced an artifact (ISO, APK, binary, `.uasset`) | “built”, never “works” |
| **E3 ran** | The artifact executed on a named host/device | “ran on X” |
| **E4 proved** | The acceptance test for the surface passed and was recorded | “works on X” |
| **E5 released** | Signed, versioned, documented, reproducible | “released” |

No project is above E1 today except the approved applications, which are E4 **as
applications** and E0 **as OS payload**. That distinction is the whole point of D4.

## 3. Version register

| Surface | Version | Source of truth | Note |
|---|---|---|---|
| Repository snapshot | `v5.2.0/` | folder name | frozen, never edited |
| Earlier snapshot | `v0.4.0/` | folder name | frozen |
| Planning set | 4.23 | this folder | planning only; 1,909 numbered items |
| QAZ catalog | 5.2.0 | `qaz_academy` build metadata | 121 modules / 374 lessons |
| QAZ package | 5.4.93 | `qaz_academy/VERSION` | package code, not catalog |
| Vera | 5.2.54 | `vera_bishop/VERSION` | 5.2.22 appears in older prose |
| StitchRIP | 0.4.0 | registry + `ver` output | terminal product |
| Linux | 0.1.0 | `linux/VERSION` | no release yet |
| UE5 | none | `.uproject` blank | intentional |

**Rule:** a version claim names its file. “Latest” is not a version.

## 4. What is not a project

| Thing | Why not | Where it belongs |
|---|---|---|
| `v0.4.0/`, `v5.2.0/` | immutable evidence | never edited |
| `intake/`, `.archive-staging/`, `artifacts/` | raw pulls and generated copies | evidence, not build targets |
| `split_repos/vera-bishop` | mirror of `vera_bishop/` | mirror check keeps it honest |
| `docs/volumes/` | description of the estate | indexed by [`02_INDEX`](02_INDEX.md) |
| `catalog/metadata/` | inventory records | Drive catalogue |

## 5. Ownership decisions still open

These are the owner’s call, not an agent’s. They block work when named.

| ID | Decision | Blocks | Default if unanswered |
|---|---|---|---|
| A02/A07 | Android: one storage root or two | Android host writes, device proof | read-only, one parameterised root |
| O01 | Reference shell vs GNOME/Plasma as default session | Linux Phase 4 | upstream session; shell is an app |
| O02 | Windows track start date | OS-WINDOWS | deferred |
| V01 | Vera export/forget scope | Vera covenant | local-only export, no delete |
| Q01 | Specialist reviewers for QAZ | content sign-off | authored, not reviewed |
| L01 | Licence/distribution terms for UE5 and the hero asset | UE5 packaging | source-only experiment |
| D01 | Dictionary canonical bytes | dictionary completion | pilot only |
| G01 | QAZ GemStone Android source: the v6 Phase 5.1 prompt names `com.aistudio.qazgemstone.kxmpzq`, but no source tree is in this repository | GemStone HUD and power work | keep the prompt as intake; no project row or build claim until the archive lands |
