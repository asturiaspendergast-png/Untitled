# 00 — Master plan

**Version 4.23 · 2026-12-02 · Owner: Thomas R. Gilbert II (StitchReaper)**
**Supersedes as a planning source:** `MASTER_ROADMAP.md` v1.0 (2026-10-25), the
navigation role of `docs/000_START_HERE.md`, the ordering in
`applications/unstarted/README.md`, and the roadmap sections of
`docs/stitchreaperos/05_ROADMAP.md`. It does **not** supersede their evidence,
their detail, or the per-track execution notes in `linux/TODO.md` and `ue5/`.

**Repository state (2026-12-02):** consolidation commit `9597678` (501 files,
40,409 insertions) is the recorded baseline; the working tree is clean and
`git status --porcelain` is empty. This planning set is committed on top of that
baseline, and no plan item or gate depends on uncommitted inputs.

**v4.0 adds** 520 second-pack embellishments across eight volumes, one gate-ordered
checklist per project in [`08_PROJECT_CHECKLISTS.md`](08_PROJECT_CHECKLISTS.md), and
the Debian point-release recheck: **13.8**, released 2026-11-21. Priority, freeze and
fusion rules are unchanged.

**v4.1 adds** the OS-T-021 payload-uninstall proof: the `.deb` owns its user
unit, wrappers, launchers and help pages as well as the payload, and
`make payload-uninstall` removes exactly that file list with zero leftovers.
Linux suite at v4.1: **111 tests** (109 pass, 2 browser skips).

**v4.2 adds** the OS-T-029 offline documentation bundle: 17 Linux and app
documents, an index and a local stylesheet are staged under Help, linked from
the Help index, and verified free of external URLs, scripts and remote CSS.
`make docs-bundle` reports 18 HTML pages and 0 network references; the `.deb`
now carries 25 help files (910 files total). Linux suite at v4.2: **114 tests**
(112 pass, 2 browser skips).

**v4.3 adds** the OS-T-027 low-RAM proposal: `config/minimal-variant.json`
defines a GNOME-only 2 GB/8 GB target, removes six optional packages while
retaining all nine protected capabilities, and adds nothing; `make
minimal-variant` validates it against the ledger without building an image.
The offline bundle now carries 18 documents and 19 HTML pages, and the `.deb`
carries 26 help files (911 files total). Linux suite at v4.3: **117 tests** (115 pass,
2 browser skips).

**v4.4 adds** the OS-T-016 recovery design: `config/recovery-policy.json`
names three restore groups, six explicit exclusions, seven ordered steps, five
failure cases and four unimplemented items. `make recovery-design` checks that
policy only; no `stitchreaperos recover` command or restore exists. The design
joins the offline bundle (19 documents, 20 HTML pages), the `.deb` carries 27
help files (912 files total), and the Linux suite at v4.4 was **121 tests** (119 pass, 2
browser skips).

**v4.5 hardens** the recovery-policy check: `inputs.required` and
`inputs.optional` now reject URL values (including `file://`) and non-string
entries, with a negative test for URL and non-string inputs in both lists. The
bundle and `.deb` counts are unchanged. Linux suite at v4.5: **122 tests** (120 pass, 2
browser skips).

**v4.6 adds** the OS-T-007 first-run welcome: a local `welcome.html` links the
Gem, QAZ Academy and Vera guides, a dismiss control closes it, and a one-time
`stitchreaperos-welcome` wrapper/autostart opens it after the first login. The
page is checked by `make welcome-page`; no graphical window or click was run.
The doc bundle now carries 20 documents and 21 HTML pages, the `.deb` carries
29 help files (916 files total; 8 wrappers), and the Linux suite is **127 tests**
(125 pass, 2 browser skips).

**v4.7 settles the OS-T ledger against the tree:** **21 done, 4 partial, 5
open/blocked**. OS-T-001 is backed by `make package-ledger` and
`test_package_ledger.test_every_package_is_recorded`; OS-T-005 by `make stage-gnome`
and the help-page tests. OS-T-002/006/019/022 stay partial with the exact missing
piece named, and OS-T-014/015/017/018/025 name the graphical session, build host,
root system or running installer that would unblock them. No test count changed.

**v4.8 splits the shared package lists into nine declared groups:** live-init,
kernel, network, audio, runtime, console-fonts, installer, boot and
desktop-portal. `make package-groups` requires one declared file per group, the
manifest order, every required anchor and no package shared between groups; six
tests: the real split plus five rejection cases (undeclared file, missing file,
moved anchor, duplicate package, removed group). The package ledger now records **13 groups**, and OS-T-002 is closed. The current
suite and combined totals are recorded under v4.18 below.

**v4.9 closes OS-T-006 with an enforced keyboard surface:** all 11 user-facing
surfaces (shell, terminal, Gem, QAZ Academy, Vera, Files, Notes, Settings,
Browser, Help and installer) must be visible in the menu and carry the same
accelerator in GNOME, Plasma and Hyprland. Hyprland binds live in
`hyprland.conf`; Plasma uses `X-KDE-Shortcuts` plus a KGlobalAccel registry
copy; GNOME uses a system dconf keyfile compiled by the build hook.
`make keyboard-surface` rejects a missing, hidden, untracked or conflicting
surface and runs before staging; 14 tests include rejection cases for every
failure mode. Linux suite is **147 tests** (145 pass, 2 browser skips); combined
**1,693 tests** (1,686 pass, 7 skipped). OS-T ledger **23 done, 2 partial, 5
open/blocked**. No keypress or session was run.

**v4.10 closes OS-L-016 with a source identity boundary:** `make identity-boundary`
requires both live boot entries to name `stitch` and `stitchreaperos`, rejects
installed GDM/SDDM/LightDM/Calamares autologin declarations, keeps the Hyprland
SDDM component under `lib/live/config`, and keeps the smoke account test-only.
The 16 tests include rejection cases for every claimed failure mode; the source
check runs before every stage target. This is source-config inspection only: no
ISO, display manager, installer or installed system was run. Linux suite is
**164 tests** (162 pass, 2 browser skips); combined **1,710 tests** (1,703 pass,
7 skipped). OS-L ledger **16 done, 2 partial, 68 blocked**; OS-T remains 23 done,
2 partial, 5 open/blocked.

**v4.11 closes OS-T-017 with a signed local repository:** `make apt-repo` builds
`dist/apt-repo` from the payload `.deb` with `Packages`, `Packages.gz`, a SHA-256
`Release`, an armored `Release.gpg` and a binary public key. An ephemeral local
test key signs the metadata; the private key stays in a temporary GnuPG home.
`apt-get update` against the `file:` source succeeds in an isolated, non-root apt
state, while unsigned metadata and a tampered `Packages` pair are rejected. Six
tests cover the real signature, `gpgv`, `apt-get update`, both rejection cases,
bad input and public-only output. Linux suite is **170 tests** (168 pass, 2
browser skips); combined **1,716 tests** (1,709 pass, 7 skipped). OS-T ledger
**24 done, 2 partial, 4 open/blocked**; OS-L moves to **17 done, 2 partial, 67
blocked** because OS-L-060 shares the same local-repository proof. No release key,
published archive or package installation is claimed.

**v4.12 hardens the first-run welcome marker:** `stitchreaperos-welcome` now opens
the browser or `xdg-open` without replacing the shell, and writes
`$XDG_CONFIG_HOME/stitchreaperos/welcome-shown` only after the launch exits
successfully. A failed launch leaves no marker, so the next login retries instead
of suppressing the welcome. Two regression tests use a fake browser and a fake
`xdg-open`, fail the first launch, verify no marker, then succeed on the next run.
Linux suite is **172 tests** (170 pass, 2 browser skips); combined **1,718 tests**
(1,711 pass, 7 skipped). OS-T and OS-L ledgers are unchanged.

**v4.13 covers the package-group manifest-order guard:** the group-coverage
check already rejected a manifest whose group files were not ordered by file
name, but no test exercised that path. A new regression test swaps two declared
groups and requires the exact ordering error with no other finding. Linux suite
is **173 tests** (171 pass, 2 browser skips); combined **1,719 tests** (1,712
pass, 7 skipped). OS-T and OS-L ledgers are unchanged.

**v4.14 enforces the 64,000-byte filing guard:** `check_estate.py` now measures
every Markdown file in this set and fails above 64,000 bytes, so the completeness
wording in [`02_INDEX.md`](02_INDEX.md) §2.1 and [`README.md`](README.md)
describes a check that runs, not a convention. The largest file,
`00_MASTER_PLAN.md`, stays well below the guard. Counts were unchanged at the then-current 59 files and 1,571-item split
(471 committed, 1,100 backlog); Linux suite **173
tests** (171 pass, 2 browser skips), combined **1,719 tests** (1,712 pass, 7
skipped); OS-T and OS-L ledgers unchanged.

**v4.15 closes the ISO recipe's unverified edges:** the evidence report's G-L1
next gate is asserted by `test_next_gate_names_g_l1_on_debian_13_8`, and four
no-root recipe tests cover script and hook parsing, live-build/package-list
consistency, host naming and edition volume labels. `build.py` now validates the
host itself — Debian 13.8 trixie amd64 — reading `/etc/debian_version` because
`VERSION_ID` names only the major release; the bootstrap script enforces the same
13.8 point pin, and each edition gets its own ISO volume label. `make verify` now
fails with `xorriso not found` instead of silently skipping the label check, and
the build documents no longer claim `/dev/kvm` is absent. Counts were unchanged at the then-current 59 files and 1,571-item split
(471 committed, 1,100 backlog); Linux suite
**178 tests** (176 pass, 2 browser skips), combined **1,724 tests** (1,717 pass,
7 skipped); OS-T and OS-L ledgers unchanged. No ISO was built or booted.

**v4.16 covers both `verify` failure branches:** `test_verify_names_missing_xorriso`
and `test_verify_rejects_wrong_edition_volume_label` use temporary image/checksum
fixtures and a fake `xorriso` to prove the command exits 1 when the tool is absent
and when the image volume label names another edition. Linux suite **180 tests**
(178 pass, 2 browser skips), combined **1,726 tests** (1,719 pass, 7 skipped);
item counts and OS-T/OS-L ledgers unchanged; no ISO was built or booted.

**v4.17 verifies package names against Debian rather than upstream names:** all
**96 unique image packages** (100 list entries) were checked against the live
trixie 13.8 and trixie-backports archive indexes. The invalid `mako` entry is now
`mako-notifier`, the Debian package that provides `/usr/bin/mako`; all 96 names
resolve, with only `hyprland`, `hyprpolkitagent` and `xdg-desktop-portal-hyprland`
confined to trixie-backports and to the Hyprland edition. Sources and exact
versions are in `linux/docs/04_BUILD_AND_TEST.md`. Counts and ledgers unchanged;
no ISO was built or booted.

**v4.18 reconciles the build-host runbook with the gate the code enforces:** the
Debian 13.8 contract in
[`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md) now says
`VERSION_ID` is `13` and the point release is read from `/etc/debian_version`,
matching `build.py` and the bootstrap; the stale claim that the bootstrap tolerates
a non-13.8 host is removed, and any other point release is stated as refused. The
runbook also names `make verify`'s exit-`1` requirements — image, sidecar, SHA-256
match, `xorriso` on `PATH` and the edition's own volume label — and
[`04_BUILD_AND_TEST.md`](../linux/docs/04_BUILD_AND_TEST.md) states the same
`iso-check` host contract and `verify` failure set. The same wording is now in the
`make` help, the `build.py` docstring, `linux/TODO.md`, the OS-L-009 exit test and
the next-steps evidence line; stale `no /dev/kvm` claims in this plan and in
`V01.00` are corrected. Counts and ledgers unchanged; no ISO was built or booted.

**v4.19 verifies dependency closure, not only package names:** the three editions
were resolved through their declared `Pre-Depends` and `Depends` against the same
trixie 13.8 and trixie-backports indexes, with alternatives, version constraints
and versioned `Provides` handled. GNOME closes over 984 packages from 70 root
names, Plasma 1,082 from 64, and Hyprland 975 from 72; **no dependency is
unsatisfiable in any edition**. Hyprland reaches backports for exactly 12
packages — its three backports-only packages plus nine libraries/QML modules.
GNOME and Plasma select no backports package. Results, method and limits are in
`linux/docs/04_BUILD_AND_TEST.md`. Counts and ledgers unchanged; nothing was
installed, no image was built.

**v4.20 closes the last loose host checks:** `07_NEXT_STEPS.md` no longer tells a
reader to stop only on “not Debian 13 amd64”. Its Step 1 stop condition and its
stop-conditions list both require exactly `13.8`, and they name any earlier point
release as refused. The same `13.8`-exact stop is now on `V01.02`'s Phase L1, and
the OS-L-009 exit test states that any earlier point release fails, so no
host check still accepts a 13.x host other than `13.8`. Counts and ledgers
unchanged; no ISO was built or booted.

**v4.21 sweeps every remaining host gate:** the whole repository, including
`MASTER_ROADMAP.md` and the legacy `docs/` tree, was re-read for a gate that
would still take a Debian 13 point release other than `13.8`. The executable
gates all compare that exact string — `HOST_RELEASE` in `build.py`, the
bootstrap's `POINT_RELEASE` check, `make iso-check` and the ISO-recipe tests.
`MASTER_ROADMAP.md` states no Debian point release at all; its only `13` is a
`grok-workspace-13.zip` archive name. One legacy page still said “Debian 13.8,
then pinned at 13.7”; it now reads the current point pin. The two documentation
gates that looked only for literal `13.7` — `check_pin` and the superseded-layer
check, plus their independent recount — now reject any live `13.x` pin other than
`13.8`, still allowing previous/historical context. Counts and ledgers unchanged;
no ISO was built or booted.

**v4.23 integrates the QAZ 4.0 specifications:** a persona charter, a D00–D15 knowledge and
mastery matrix, and a knowledge-acquisition and research engine are authored under
`qaz_academy/docs/`, with adoption planned as QA-046–QA-061 and QP-009–QP-016. The live
catalog taxonomy (`domains.json`, D01–D21, 224 subtopics) is unchanged; the Matrix is a
wider planning view, and no capability, mastery or engine claim is made. Counts: 63 files,
1,909 items = 729 committed + 1,180 backlog; 21 projects.

---

## 0. The one-page answer

The estate is not short of content or ideas. It is short of **one truthful order
of work**. Five planning layers disagree, counts have drifted, and the operating
system — the thing that makes the rest shippable — is still a recipe with no
booted image.

The ruling is therefore simple:

1. **The operating systems are P0.** Linux first. Windows and Android stay
   separate until Linux reaches a booted, installed, recoverable release.
2. **Everything else is maintenance or support** until that gate passes. No new
   content track, no second front end rewrite, no engine experiment may delay it.
3. **Fusion comes later.** One OS at a time, in layers. A fused image before two
   proven tracks would hide which layer failed.
4. **Debian 13.8 “trixie” remains the base.** Three editions: GNOME, Plasma,
   Hyprland. The recommendation and its reversal conditions are in
   [`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md).
5. **The tools stay original, the base stays upstream.** StitchRIP, Gem, QAZ,
   Vera, the local host and the boot frames are the original surface. GNOME,
   Plasma, Hyprland, Calamares and Debian are not forked.

**Base decision (2026-11-26):** ship **Debian 13.8 “trixie” amd64**. The Debian 13
base is unchanged; 13.8 is the current point release (2026-11-21) and supersedes the
13.7 pin. Calamares in trixie remains 3.3.14-1 and live-build remains
1:20250505+deb13u1. Sources, alternatives and reversal triggers are in
[`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md).

Everything below is the evidence for those five sentences.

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
| **D3** | OS progress is measured in folders, not boots | The Drive `StitchReaperguildOS` 20-layer scaffold is “almost entirely empty”; Linux has 180 recipe/staging tests (178 pass, 2 skip) but no ISO | Gate E4 requires a booted, installed image; folder counts are not evidence |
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
| Approved | StitchRIP terminal | `stitchreaperos/` | 0.4.0 | 533 tests, real PTY | migrate into OS payload |
| Approved | QAZ Academy | `qaz_academy/` | 5.4.93 | 200 tests, 0 validation errors | specialist review |
| Approved | Vera Bishop core | `vera_bishop/` | 5.2.54 | 718 tests, 5 skipped | export/forget covenant |
| Approved | Reference desktop | `desktop/` | 0.1.0 | 7 host tests, browser pass | decide default session |
| Approved | Math engine | `math_engine/` | 3.0.0 | audits + 11 bridge tests | package for OS |
| Approved | QAZ Persona | `split_repos/qaz-persona/` | split checkout | 107 tests | separate repo release |
| Approved | Godot session shell | `vera_bishop/limbs/godot_project/` | unreleased | 7/7 smokes, 1280×720 pass | frozen; fallback only |
| Incomplete | Linux OS image | `linux/` | 0.1.0 | 180 tests, 2 skipped; 24/30 OS-T rows done (2 partial, 4 blocked); 17/86 OS-L rows done (2 partial, 67 blocked); status/status-JSON/doctor healthy, launcher, keyboard-surface, identity-boundary, menu-policy, preview-cache, loopback, payload-budget, locale-defaults, package-removal, font-coverage, licence-audit, dependency, payload-uninstall, apt-repo, docs-bundle, minimal-variant and recovery-design checks green on staged payload | **build, boot, install** |
| Incomplete | Android host | `android_host/` | unreleased | probe skips cleanly | device proof |
| Incomplete | Dictionary pack | `dictionary_pack/` | v1.7/v1.8 pilot | check passes: 8 files, 2,196,022 bytes | pilot completion |

### 2.2 Tests and content

| Suite | Result |
|---|---|
| Vera | `Ran 718 tests`, OK, 5 skipped |
| StitchRIP | `Ran 533 tests`, OK |
| QAZ Academy | `Ran 200 tests`, OK |
| Docs | `Ran 13 tests`, OK |
| Linux recipe/staging | `Ran 180 tests`, OK, 2 skipped (no browser) |
| UE5 scaffold | `Ran 83 tests`, OK |
| **Core total** | **1,464 run: 1,459 pass, 5 skipped** |
| **With Linux + UE5** | **1,726 run: 1,719 pass, 7 skipped** (Linux 180 run/2 skip, UE5 83 pass) |

QAZ catalog: **4 tracks · 121 modules · 374 lessons · 373.2 learner hours**, 47 sources,
36 language-art cards. Domain coverage: 121 of 224 subtopics mapped, 103 open.

### 2.3 What does not exist

- No built ISO, no booted image, no installer run, no installed system.
- No Unreal Engine build, no `.uasset`, no Slate terminal widget.
- No Android APK built here, no device run.
- No cloth simulation, no GPU-quality render review, no 49-bone GLB.
- No specialist curriculum review, no learner pilot.
- No fused multi-OS image.

---

## 3. The ruling

### 3.1 Priority stack

| Priority | Work | Why this order |
|---|---|---|
| **P0** | Linux image: build → boot → install → first boot → apps offline | Until this passes, no app is shipped and no OS claim is true |
| **P1** | Linux session quality, payload `.deb`, recovery, release 0.1.0 | Makes the first OS maintainable, not just bootable |
| **P1 support** | Shell/session contract, StitchRIP gaps, critical payload fixes | The OS needs a terminal that works and a payload that stages |
| **P2** | UE5 vertical slice, Vera covenant, QAZ review, Persona/Math | Valuable, but none is the armor |
| **P3** | Android device proof, Windows track, corpus/novels, art polish | Deliberately after a proven Linux release |
| **P4** | Fusion evaluation; macOS, BSD and embedded/RTOS sibling tracks | Fusion requires Linux E4/E5 and one sibling E3; siblings start after Linux E5 and do not gate it |

### 3.2 The operating-system decision

- **Separate now.** `linux/`, `android_host/`, and the future Windows, macOS, BSD
  and embedded/RTOS tracks keep their own build, tests and release tags. A failure
  must name its layer. The sibling OS projects are P4 and do not block Linux.
- **Fuse later, by contract, not by merge.** The fusion plan is
  [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md). The shared
  contract (payload layout, launcher names, state paths) is defined now so fusion
  is a packaging change, not a rewrite.
- **Linux is the first track** because it is the only one that can be built,
  booted and installed end to end from a Debian host with free tools.
- **Fusion waits for Linux.** Windows and Android stay separated for maintenance.
  Fusion is not evaluated until Linux is E4/E5 and one other track is E3, with the
  owner’s signature on the shared contract ([`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md)).

### 3.3 Why Debian, from this tree

This is not a generic distro preference. The existing recipe already depends on
Debian’s package names, archive layout and image tooling:

| Existing tree evidence | What it already assumes | Why that favours Debian |
|---|---|---|
| `linux/config/auto/config` | `lb config --mode debian --distribution trixie --bootloaders "grub-efi grub-pc"`; Hyprland adds `--backports true` only for its edition | This is Debian `live-build` syntax and Debian archive naming. Ubuntu or Fedora would replace the image pipeline, not just the logo. |
| `linux/config/common/package-lists/{60-installer,70-boot}.list.chroot` | `calamares`, `calamares-settings-debian`, `grub-pc-bin`, `grub-efi-amd64-bin` | The installer and its Debian settings are Debian packages; using them removes a port and keeps the supported module sequence. |
| `linux/config/common/package-lists/*.list.chroot` | `live-boot`, `network-manager`, `pipewire-audio`, `python3`, `chromium`, `git` | All resolve from Debian 13 main. The payload is Python and HTML, so a stable base is an advantage, not a limitation. |
| Edition package lists | `gdm3`/`gnome-shell`; `sddm`/`kde-plasma-desktop`; `hyprland`/`waybar`/`wofi` | GNOME and Plasma are in trixie; Hyprland is scoped to `trixie-backports`. Three editions need no third-party repository except that one. |
| `linux/scripts/build.py`, `linux/scripts/stage.py` | `lb`, `debootstrap`, `mksquashfs`, `xorriso`, `grub-mkrescue`, `mcopy`; payload under `includes.chroot` at `/opt/stitchreaperos` | These are the tools and layout `live-build` already expects. The stage is the unit the tests exercise. |
| `linux/VERSION`, `linux/migration/manifest.json` | OS `0.1.0`; payload entries for `desktop`, `art`, `math_engine`, `qaz_academy`, `vera_bishop`, `stitchreaperos` | The tree is a reduced Debian desktop with an original payload, not a distro fork. |

**Conclusion:** keep Debian 13.8 because the tree already uses its installer, image
builder and package names. If a required package disappears or changes schema, that
is a reversal trigger in [`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md)
§7 — not a reason to rebase by default.

**Recommendation (2026-11-26):** ship **Debian 13.8 “trixie” amd64** for Linux,
with GNOME 48, Plasma 6.3 and Hyprland (backports) as three separate editions. Do
not rebase. This follows the recipe’s existing trixie/`live-build`/Calamares path,
not a generic distro ranking.

| Verified upstream fact | Value | Primary source |
|---|---|---|
| Debian stable / latest point release | 13.8 “trixie”, released 2026-11-21 (previous 13.7, 2026-09-12) | <https://www.debian.org/releases/trixie/> |
| Debian 13 support | full support to 2028-08-09; LTS to 2030-06-30 | same |
| Debian 13 live media | live images include Calamares; GNOME 48 and Plasma 6.3 are shipped | <https://www.debian.org/News/2025/20250809> |
| Calamares in trixie | 3.3.14-1 | <https://tracker.debian.org/pkg/calamares> |
| live-build in trixie | 1:20250505+deb13u1 | <https://packages.debian.org/trixie/live-build> |

Facts checked **2026-11-26**. Alternatives and full reversal triggers are in
[`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md) §4 and §7.

**Research self-instruction for the next agent:** recheck the Debian trixie release
page every 30 days and before each ISO; recheck the trixie `calamares` and
`live-build` package pages before each build; recheck Debian/Calamares release
notes every 90 days. Require `make -C linux check` and a blank-disk BIOS **and**
UEFI install before changing the base. Change the recommendation only if Debian 13
loses a required package, Calamares 3.3.14 fails offline install twice, support
ends before the planned release, or the payload needs a Python/kernel unavailable
in trixie/backports. A new distro release, blog benchmark or “newer is better” is
not evidence. Record the source and access date in `V01.01` §9 / `V01.07`.

### 3.4 Freeze rule

Until the Linux gate E4 passes:

- No new content track, no new application, no new engine.
- Fixes to approved apps are allowed only for security, data loss, or a Linux
  payload/staging blocker.
- UE5 work is limited to source-only gates that do not need a Windows/GPU host.
- Research is allowed and encouraged; research does not become a build.

The freeze lifts at Phase 4 in §4. It can be lifted earlier only by an explicit
decision in [`05_DECISIONS.md`](05_DECISIONS.md) with a written reason.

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
- [x] **Linux L0 — truth and evidence.** `make -C linux check` = 180 tests, 2 explicit browser skips; `make -C linux status` = healthy, `make -C linux status-json` = schema-1 report with six tool versions, `make -C linux doctor` = no fault, `make -C linux launcher-contract` = 9 primary surfaces, `make -C linux keyboard-surface` = 11 surfaces and 33 accelerators across three editions, `make -C linux identity-boundary` = 2 live boot entries, 0 installed autologins and a live-only Hyprland component, `make -C linux menu-policy` = 33 additive launchers and 0 upstream app shims, `make -C linux preview-cache` = seven no-store/no-cache responses, `make -C linux loopback-only` = public bind refused and packaged entry points pinned, `make -C linux payload-budget` = 32,383,399 bytes in 861 files inside a 34,000,000-byte total with 11 component caps, `make -C linux locale-defaults` = en_US.UTF-8, Etc/UTC and us on pc105 across seven agreeing files, `make -C linux font-coverage` = 374 lesson files, 88 distinct non-ASCII characters and 10,099 occurrences covered by 5 declared scripts and 2 providers, `make -C linux licence-audit` = 53 shipped packages, 53 declarations, 2 resolved from in-tree evidence and 51 explicit gaps, `make -C linux package-groups` = 9 declared groups, 53 packages, 20 required anchors and 0 duplicates, `make -C linux package-removal` = 9 protected capabilities and 87 removable simulations re-validated against the ledger, `make -C linux payload-deps` = no dependency outside the shared base on the staged payload, `make -C linux payload-uninstall` = 916 files (861 payload) removed with 1 unit, 16 launchers, 8 wrappers, 29 help files and 0 leftovers, `make -C linux apt-repo` = one payload package, a signed `Release`, a binary public key and a successful isolated `apt-get update` while unsigned and tampered metadata are rejected, `make -C linux docs-bundle` = 20 documents, 21 local HTML pages and 0 network references, `make -C linux minimal-variant` = 96 base packages, 6 removed, 90 remaining and all 9 protected capabilities retained with no image, and `make -C linux recovery-design` = 3 restored groups, 6 exclusions, 7 flow steps, 5 failure cases and 4 unimplemented items (design only, no command); `make -C linux evidence` = L0 E1, L6 E2, other phases E0.
- [ ] **Phase 1 / G-L1 — three ISOs.** Blocked: no Debian 13.8 amd64 root host, `live-build`, or `xorriso`.
- [ ] **Phase 2 / G-L2 — boot matrix.** Blocked: no ISO or QEMU/OVMF; 0/6 live boots.
- [ ] **Phase 3 / G-L3 — offline install and first boot.** Blocked: no installer run or installed disk.
- [ ] **Phase 4 / G-L4 — session and payload proof.** Blocked: no Linux display session; nine launchers are staged but unopened.
- [ ] **Phase 5 / G-L5 — maintainability.** Staged status, status JSON and doctor, launcher contract, keyboard surface, additive menu policy, preview cache headers, loopback-only binding, lesson font coverage, licence declaration coverage, dependency audit, package-group split, package ledger, offline help, hardware report, two-build manifest and generated known issues pass; the payload `.deb` builder/extraction proof and signed local repository proof pass; `apt install`/uninstall, update/rollback and recovery remain open.
- [ ] **Phase 6 / G-L6 — release 0.1.0.** Blocked: no signed, reproducible release artifacts.
- [ ] **Phase 7 — second OS track.** Blocked by design until Linux E4/E5; Android and Windows stay separate.
- [ ] **Phase 8 — fusion evaluation.** Blocked: requires Linux E4/E5, one other track E3, and owner sign-off.
- [ ] **Installed wrapper proof.** `/usr/local/bin/stitchreaperos` and `/opt/stitchreaperos/status.py` are staged and tested; no real `/opt` install has executed the wrapper.

Phase 1 cannot start in this runner: it has no root and no `live-build`/`xorriso`
toolchain, and the host is not Debian 13.8 trixie amd64. `/dev/kvm` is readable,
but QEMU/OVMF are absent. It must run on a Debian 13.8 amd64 build host.
Everything up to Phase 1 is prepared and tested here.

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

Totals after the expansion: **64 files, 1,909 items = 729 committed + 1,180
backlog; 21 projects; 8 volumes**. The added sibling tracks are not claims: none
has a host run, and the Linux gates remain the only executable OS path.

---

## 5. Work laws

1. **Evidence before assertion.** No “compiles”, “boots”, “works” or “done” without
   the artifact named in [`04_GATES.md`](04_GATES.md).
2. **Source-only is a state, not a failure.** UE5 and Windows remain source-only
   until a capable host runs them.
3. **Delete nothing.** Frozen snapshots, the Godot shell, old plans and evidence
   stay. Supersession is recorded, not enforced by deletion.
4. **One canonical owner per surface.** The terminal is Python. The OS is Linux.
   The catalog is `qaz_academy/`. Clients do not fork the contract.
5. **Original surface, upstream base.** Identity comes from selection, naming,
   defaults and integration — not from forking Debian or GNOME.
6. **Minimal by default.** A package is added with a written reason and an exit
   test; “it might be useful” is not a reason.
7. **Research before design.** Any item touching an external version, license,
   protocol or standard starts with the research brief in
   [`03_RESEARCH_PROTOCOL`](03_RESEARCH_PROTOCOL.md).
8. **One item, one exit test.** A checklist row without a test is rejected by
   review.

### 5.1 Research self-instructions by topic

The per-workstream table now lives in [`03_RESEARCH_PROTOCOL`](03_RESEARCH_PROTOCOL.md) §13 to keep this file under the 64,000-byte guard. It is part of the plan, not an appendix; the split moved text, it did not delete it.

---

## 6. Out of scope (explicit)

- A custom kernel, init system, compositor or package manager.
- A combined GNOME + Plasma + Hyprland image.
- A hybrid Windows/Linux/Android image.
- Cloud accounts, telemetry, a store, or a subscription.
- Reimplementing GNOME, Plasma or Hyprland.
- Porting the Python/QAZ/PTY backend to C++ for UE5.
- Claiming VR, cloth, final art, or hardware certification that has not been run.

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

Linux is first. Windows and Android remain separate and deferred; fusion is
post-Linux. The project-volume map in [`02_INDEX`](02_INDEX.md) §0 is canonical and
lists exactly one roadmap per registered project; do not duplicate it here.

Historical plans are not wrong; they are **dated**. Where they conflict with this
set, this set wins for sequencing and the older document remains evidence of what
was believed at the time.

---

## 8. Change log

Dated rows preserve the Linux and combined totals measured at that version.
The current v4.21 totals are **180 Linux tests** (178 pass, 2 browser skips) and
**1,726 combined tests** (1,719 pass, 7 skipped). The OS-T ledger is **24 done, 2
partial, 4 open/blocked**; the OS-L ledger is **17 done, 2 partial, 67 blocked**.

| Date | Change |
|---|---|
| 2026-11-17 | v2.0 — consolidated five planning layers; verified 1,456 core tests (1,451 pass, 5 skipped) and 10 app tiers; OS-first ruling; 8 phases; 580-item embellishment backlog; research protocol; distro recommendation with current sources. |
| 2026-11-18 | v2.1 — OS-L-058 status command proved on the staged payload; Linux suite re-measured at 24 tests (2 skipped without a browser); totals refreshed to 1,563 including Linux and UE5. |
| 2026-11-18 | v2.2 — re-indexed project-volume map; fixed plan/version drift; added Debian evidence from the actual `linux/` package lists and build config, the master phase checklist, per-topic research self-instructions, and per-project todo/research controls in all eight volumes. |
| 2026-11-18 | v2.3 — split every multi-project roadmap into one file per registered project (V01 Windows/Android, V02 five projects, V05 three, V08 two); preserved item IDs and counts; index/checker now require exactly one roadmap link per project. |
| 2026-11-23 | v2.4 — OS-T-004 `stitchreaperos doctor` proved on the staged payload with five tests; Linux suite re-measured at 46 tests and totals refreshed to 1,592 with Linux and UE5. |
| 2026-11-23 | v2.5 — OS-T-008/OS-T-009 launcher contract proved: 18 source launchers and generated help entries carry stable `X-StitchReaper-Id` keys; Linux suite re-measured at 50 tests and totals refreshed to 1,596. |
| 2026-11-23 | v2.6 — OS-T-020 payload dependency audit proved: `.deb` `Depends` must resolve from the shared common package lists; Linux suite re-measured at 54 tests and totals refreshed to 1,600. |
| 2026-11-23 | v2.7 — OS-T-030 `status --json` proved: one schema-1 report derived from the status checks, including a six-tool inventory; Linux suite re-measured at 58 tests and totals refreshed to 1,604. |
| 2026-11-23 | v2.8 — OS-T-010 additive menu policy proved: branded launchers never shadow or hide upstream app entries and native binaries match each edition; 33 branded launchers, 12 native surfaces, 0 shims. Linux suite re-measured at 62 tests; totals refreshed to 1,608. |
| 2026-11-23 | v2.9 — OS-T-011/OS-T-012 preview contracts proved: every probed response is no-store/no-cache and the host refuses non-loopback binds, with launcher and unit pinned to 127.0.0.1. Linux suite re-measured at 66 tests; totals refreshed to 1,612. |
| 2026-11-23 | v3.0 — OS-T-013 payload size budget proved: every top-level payload entry needs a capped, reasoned row in `config/payload-budget.json`, and staging fails above a component or the 34,000,000-byte total; measured 32,383,399 bytes in 861 files. Linux suite re-measured at 73 tests; totals refreshed to 1,619. |
| 2026-11-23 | v3.1 — OS-T-024 locale/timezone/keyboard defaults proved: seven shipped files and `config/locale-defaults.json` agree on en_US.UTF-8, Etc/UTC (symlinked to `/usr/share/zoneinfo/Etc/UTC`) and us on pc105, and staging fails on a missing file, drift, a malformed or ungenerated locale, or an unknown zone. Linux suite re-measured at 81 tests; totals refreshed to 1,627. |
| 2026-11-23 | v3.2 — OS-T-026 package removal procedure proved: 96 package-list entries are either one of 9 protected capabilities with in-repo evidence in `config/package-removal.json` or fully removable; `make package-removal` removes each removable package from a disposable copy of the lists and ledger and re-validates the ledger gate, and a one-sided edit fails it. Linux suite re-measured at 89 tests; totals refreshed to 1,635. |
| 2026-11-26 | v3.3 — OS-T-023 lesson font coverage proved: `config/font-coverage.json` declares 5 scripts and their providers; all 88 distinct non-ASCII characters in 374 shipped lesson files (10,099 occurrences) fall in a declared block, every shipped `fonts-*` package is a provider or recorded as not required, and the `en_US.UTF-8` default maps to latin and punctuation. `make font-coverage` fails on a missing provider, an uncovered character, locale drift, an unaccounted font, a stale script or overlapping blocks. Linux suite re-measured at 98 tests; totals refreshed to 1,644. |
| 2026-11-26 | v3.4 — OS-T-028 licence declaration coverage proved: `config/licence-audit.json` declares all 53 shared-base packages with a licence expression or the explicit `UNRESOLVED` gap, a category and a text source. Two are resolved from in-tree evidence (`calamares` GPL-3.0-or-later, `python3` PSF-2.0), 51 are counted gaps because `OWNERSHIP_AND_LICENSES.md` §7 puts Debian licence texts on the built image, and 3 own components (proprietary payload and metadata, MIT `veracodex`) are identified. The gate refuses an unaccounted package, a stale row, a blank licence, a bad category, a duplicate, a missing evidence path and a malformed record. Linux suite re-measured at 108 tests; totals refreshed to 1,654. |
| 2026-11-26 | v4.0 — planning review and expansion: 520 new embellishments in eight second-pack volumes (the then-current 1,571-item split: 471 committed, 1,100 backlog), one gate-ordered checklist per project in `08_PROJECT_CHECKLISTS.md`, and a Debian point-release recheck. Debian **13.8** was released 2026-11-21 and replaces 13.7 as the current pin; Calamares in trixie remains 3.3.14-1 and live-build 1:20250505+deb13u1. Priority, Linux-first, separation and fusion-later rules are unchanged. |
| 2026-11-29 | v4.1 — OS-T-021 payload uninstall cleanliness proved: the `.deb` now owns the payload, the user unit, 7 wrappers, 16 launchers and 6 help pages; `make payload-uninstall` extracts it, removes exactly its file list, and requires zero leftovers (891 files; payload 861; units 1). Linux suite re-measured at 111 tests (109 pass, 2 browser skips); totals refreshed to 1,657. |
| 2026-11-29 | v4.2 — OS-T-029 offline documentation bundle proved: 17 Linux and app documents plus a local index and stylesheet are staged under `usr/share/stitchreaperos/help/docs`, linked from Help, and `make docs-bundle` verifies 18 HTML pages with 0 external URLs, scripts or remote CSS. The `.deb` now owns 25 help files (910 files total; payload 861). Linux suite re-measured at 114 tests (112 pass, 2 browser skips); totals refreshed to 1,660. |
| 2026-11-29 | v4.3 — OS-T-027 low-RAM minimal-variant proposal added: `config/minimal-variant.json` targets GNOME at 2,048 MB RAM and 8 GB disk, removes 6 optional packages, adds none and retains all 9 protected capabilities. `make minimal-variant` validates it against the 96-package ledger and protected record; it is a proposal only, with no image, session or hardware measurement. The offline bundle gained the proposal (18 documents, 19 HTML pages) and the `.deb` owns 26 help files (911 total). Linux suite re-measured at 117 tests (115 pass, 2 browser skips); totals refreshed to 1,663. |
| 2026-11-29 | v4.4 — OS-T-016 recovery design added: `config/recovery-policy.json` scopes `stitchreaperos recover` to payload, named user state, and the unit/launchers; it excludes OS packages, boot structures, encryption keys, accounts, network and deleted data, and records seven ordered steps, five failure cases and four unimplemented items. `make recovery-design` validates the policy only; no command or restore exists. The design joined the offline bundle (19 documents, 20 HTML pages) and the `.deb` (912 files, 27 help files). Linux suite re-measured at 121 tests (119 pass, 2 browser skips); totals refreshed to 1,667. |
| 2026-11-29 | v4.5 — recovery-policy validation hardened: `inputs.required` and `inputs.optional` reject URL values and non-string entries, with a negative subtest covering both fields and all four cases. Linux suite re-measured at 122 tests (120 pass, 2 browser skips); totals refreshed to 1,668. Bundle (19 documents, 20 HTML pages) and `.deb` (912 files, 27 help files) are unchanged. |
| 2026-11-29 | v4.6 — OS-T-007 first-run welcome added: a local `welcome.html` links the Gem, QAZ Academy and Vera guides and has a dismiss control; a one-time `stitchreaperos-welcome` wrapper/autostart opens it after first login, with a marker for later logins. `make welcome-page` checks the local links and rejects external references, and five tests cover the page and wrapper. Bundle refreshed to 20 documents/21 HTML pages; `.deb` to 916 files/29 help files/8 wrappers. Linux suite re-measured at 127 tests (125 pass, 2 browser skips); totals refreshed to 1,673. No window or click was run. |
| 2026-11-30 | v4.7 — OS-T ledger settled against the tree: OS-T-001 closed on `make package-ledger` plus the package-ledger test; OS-T-005 closed on `make stage-gnome` plus the help-page tests. OS-T-002/006/019/022 remain partial with exact missing pieces; OS-T-014/015/017/018/025 name their graphical-session, build-host, root-system or running-installer blockers. Ledger count 21 done, 4 partial, 5 open/blocked; Linux suite unchanged at 127 tests (125 pass, 2 browser skips), combined 1,673 (1,666 pass, 7 skipped). |
| 2026-11-30 | v4.8 — OS-T-002 closed: the shared package lists are split into nine declared, non-overlapping groups (live-init, kernel, network, audio, runtime, console-fonts, installer, boot, desktop-portal), with the ledger regrouped to 13 groups. `make package-groups` checks the manifest, group files, order, required anchors and duplicate packages; six tests include five rejection cases. |
| 2026-11-30 | v4.9 — OS-T-006 closed: the 11 user-facing surfaces are visible in the menu and bound to the same accelerators in GNOME, Plasma and Hyprland. `make keyboard-surface` reads `config/keyboard-surface.json`, checks the Hyprland binds, the Plasma `X-KDE-Shortcuts` plus KGlobalAccel registry, and the GNOME dconf keyfile/profile/update hook; it rejects missing, hidden, untracked, unbound and conflicting surfaces. Fourteen tests include one rejection case per failure mode. Linux suite re-measured at 147 tests (145 pass, 2 browser skips), combined 1,693 (1,686 pass, 7 skipped); OS-T ledger 23 done, 2 partial, 5 open/blocked. No keypress or session was run. |
| 2026-11-30 | v4.10 — OS-L-016 closed at source-config level: `make identity-boundary` requires both live boot entries to name `stitch`/`stitchreaperos`, rejects installed GDM/SDDM/LightDM/Calamares autologin declarations, keeps the Hyprland SDDM component under `lib/live/config`, and keeps the smoke account test-only. Sixteen tests include rejection cases for every claimed failure mode. Linux suite re-measured at 164 tests (162 pass, 2 browser skips), combined 1,710 (1,703 pass, 7 skipped); OS-L ledger 16 done, 2 partial, 68 blocked. No ISO, display manager, installer or installed system was run. |
| 2026-11-30 | v4.11 — OS-T-017 closed at local-test-key scope: `make apt-repo` builds a flat signed `file:` repository from the payload `.deb` with `Packages`, `Packages.gz`, a SHA-256 `Release`, an armored `Release.gpg` and a binary public key. The private key stays in an ephemeral GnuPG home; only the public test key is written. `apt-get update` succeeds in an isolated non-root apt state, while unsigned and tampered metadata are rejected. Six tests cover the real signature and `gpgv`, `apt-get update`, unsigned rejection, tampered metadata, bad input and public-only output. Linux suite re-measured at 170 tests (168 pass, 2 browser skips), combined 1,716 (1,709 pass, 7 skipped); OS-T ledger 24 done, 2 partial, 4 open/blocked. No release key, published archive or package installation is claimed. |
| 2026-11-30 | v4.12 — welcome marker ordering hardened: `stitchreaperos-welcome` no longer replaces itself with the browser or `xdg-open`; it records the launch status and writes `welcome-shown` only after a successful exit. A failed launch leaves no marker, so the next attempt retries. Two regression tests cover a failed fake browser and a failed fake `xdg-open`, then prove the next run succeeds. Linux suite re-measured at 172 tests (170 pass, 2 browser skips), combined 1,718 (1,711 pass, 7 skipped); OS-T/OS-L ledgers unchanged. |
| 2026-11-30 | v4.13 — package-group ordering guard covered: a regression test swaps two declared groups in `config/package-groups.json` and requires `make package-groups` to report exactly `groups must be ordered by file name`, with no other finding. Linux suite re-measured at 173 tests (171 pass, 2 browser skips), combined 1,719 (1,712 pass, 7 skipped); OS-T/OS-L ledgers unchanged. |
| 2026-11-30 | v4.14 — filing guard enforced: `check_estate.py` now measures every Markdown file in the planning set and fails above 64,000 bytes, so the “all files complete” wording in 02_INDEX.md §2.1 and README.md is backed by a running check rather than an unverified claim; a future oversized file must be split, never truncated. Largest file `00_MASTER_PLAN.md` stays below the guard. Counts unchanged at the then-current 59 files and 1,571-item split (471 committed, 1,100 backlog); Linux suite 173 tests (171 pass, 2 browser skips), combined 1,719 (1,712 pass, 7 skipped); OS-T/OS-L ledgers unchanged. |
| 2026-11-30 | v4.15 — ISO recipe edges closed: the G-L1 next gate is now test-asserted, four no-root recipe tests cover script/hook parsing, live-build config and package-list consistency, host naming and edition labels; `build.py` validates Debian 13.8 trixie amd64 (via `/etc/debian_version`), the bootstrap enforces the 13.8 point pin, volume labels are edition-specific, `make verify` fails loudly without `xorriso`, and the false “no `/dev/kvm`” build-doc claims are corrected. Linux suite 178 tests (176 pass, 2 browser skips), combined 1,724 (1,717 pass, 7 skipped); item counts and OS-T/OS-L ledgers unchanged. No ISO built or booted. |
| 2026-11-30 | v4.16 — both `build.py verify` failure branches covered: `test_verify_names_missing_xorriso` proves a missing `xorriso` exits 1 naming the tool, and `test_verify_rejects_wrong_edition_volume_label` proves a plasma label on a gnome image exits 1 naming `STITCHREAPEROS_GNOME`. Both use temporary image/checksum fixtures. Linux suite 180 tests (178 pass, 2 browser skips), combined 1,726 (1,719 pass, 7 skipped); item counts and OS-T/OS-L ledgers unchanged. No ISO built or booted. |
| 2026-12-01 | v4.17 — all 96 unique package names in the Linux image lists checked against the live Debian 13.8 trixie and trixie-backports indexes. The invalid `mako` entry is fixed to `mako-notifier` (provider of `/usr/bin/mako`) in the Hyprland list and package ledger; only `hyprland`, `hyprpolkitagent` and `xdg-desktop-portal-hyprland` are backports-only, all confined to the Hyprland edition. Sources, archive dates and exact versions recorded in `linux/docs/04_BUILD_AND_TEST.md`. Counts and ledgers unchanged; no ISO built or booted. |
| 2026-12-01 | v4.18 — build-host docs reconciled with the enforced gate: `V01.08` and `linux/docs/04_BUILD_AND_TEST.md` now state `VERSION_ID=13` with the `13.8` point release read from `/etc/debian_version`, drop the stale claim that the bootstrap tolerates a non-13.8 host, and name `make verify`'s exit-1 requirements — image, sidecar, SHA-256 match, `xorriso` on `PATH` and each edition's own volume label. `make iso-check` is documented as reporting a host mismatch in `missing`; the `make` help, `build.py` docstring, `linux/TODO.md`, the OS-L-009 exit test and the next-steps evidence line carry the same contract, and stale `no /dev/kvm` claims are corrected. No count or ledger changed; no ISO built or booted. |
| 2026-12-01 | v4.19 — dependency closure checked source-only for all three editions against the trixie 13.8 (2026-11-21) and trixie-backports (2026-12-01) indexes: 70/64/72 unique roots close over 984/1,082/975 packages with **0 unsatisfiable dependencies**; Hyprland needs exactly 12 backports packages. Alternatives, version constraints and versioned proves resolved with Debian ordering and apt-like suite preference; `Recommends` excluded because `--apt-recommends false`. Recorded in `linux/docs/04_BUILD_AND_TEST.md`; no install, no ISO, counts unchanged. |
| 2026-12-01 | v4.20 — the last host checks that accepted any Debian 13 point release now require exactly `13.8`: `07_NEXT_STEPS.md` Step 1's stop condition and the stop-conditions list, `V01.02`'s Phase L1 stop line, and the OS-L-009 exit test, which now also states that any earlier point release fails. `make plan-check`, `make docs-check` and `make estate-check` re-run green; counts and ledgers unchanged; no ISO built or booted. |
| 2026-12-01 | v4.21 — whole-repository host-gate sweep for any Debian 13 point release other than `13.8`: the executable gates compare the exact string (`HOST_RELEASE` in `build.py`, the bootstrap point pin, `make iso-check`, the ISO-recipe tests); `MASTER_ROADMAP.md` states no Debian point release at all, so it holds no gate, and the legacy `docs/` tree held one stale sentence (“Debian 13.8, then pinned at 13.7” in `docs/stitchreaperos/05_ROADMAP.md`), now the current point pin. `check_pin`, `check_superseded` and the independent recount now reject any live Debian 13 point release other than `13.8`, not just literal `13.7`, while previous/historical context still passes. `make plan-check`, `make docs-check` and `make estate-check` re-run green; counts and ledgers unchanged; no ISO built or booted. |
| 2026-12-02 | v4.22 — OS-layer expansion: Linux stays first; Android and Windows remain siblings, and macOS, BSD and embedded/RTOS become separate sibling projects with P4 priority and their own roadmaps, dependencies and done definitions. Adds 314 new items (234 committed, 80 backlog), including the 50-item Linux hardening expansion, 10 original-tooling items and a fourth-family fusion matrix. Totals: 63 files, 1,885 items = 705 committed + 1,180 backlog; 21 projects. No sibling host run is claimed, and no source code changed. |
| 2026-12-02 | v4.23 — QAZ 4.0 integration: `QAZ_4_0_PERSONA_CHARTER.md`, `QAZ_KNOWLEDGE_MASTERY_MATRIX.md` and `QAZ_RESEARCH_ENGINE.md` are authored as canonical specifications; 24 adoption items added (QA-046–061, QP-009–016). The live D01–D21 catalog taxonomy and its 224-subtopic coverage are unchanged, no engine, mastery or device claim is made, and the GemStone 5.1 prompt is indexed as intake pending a source tree. Totals: 63 files, 1,909 items = 729 committed + 1,180 backlog; 21 projects. |
