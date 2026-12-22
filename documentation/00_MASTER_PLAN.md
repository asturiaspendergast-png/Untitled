# 00 — Master plan

**Version 4.23 · 2026-12-02 · Owner: Thomas R. Gilbert II (StitchReaper)**
**Owner directive amendment · 2026-12-22:** the delivery order is now **QAZ GEMSTONE
Android app → StitchReaperOS → Windows**, one operating system at a time until
completion. This supersedes the Linux-first sequencing below and in Part 2 for
work order only; the Linux research, gates and evidence remain valid and become
the StitchReaperOS stage. Android device proof is no longer deferred behind a
Linux release.

**Supersedes as a planning source:** `MASTER_ROADMAP.md` v1.0 (2026-10-25), the
navigation role of `docs/000_START_HERE.md`, the ordering in
`applications/unstarted/README.md`, and the roadmap sections of
`docs/stitchreaperos/05_ROADMAP.md`. It does **not** supersede their evidence,
their detail, or the per-track execution notes in `linux/TODO.md` and `ue5/`.

**The status table is in Part 2:** §1, §2, §4 and §7 live in [`00_MASTER_PLAN_PART2.md`](00_MASTER_PLAN_PART2.md), whose §2 holds the verified status table.

**Repository state (2026-12-04):** consolidation commit `9597678` (501 files,
40,409 insertions) is the recorded baseline; planning tip `6d338cb` sat on top of
it. The 2026-12-04 series commits the planning corrections that were in the
working tree — this plan, the register, the index, the next steps, the V01 and
V08 pages, the Linux docs and tests, the estate checker, the master-plan split,
and the regenerated `docs/` index, ledger and census parts. `make
docs-check-strict` was then run in a fresh worktree of the committed tip and
exits 0, so `release-gate` has the clean index it requires. Every evidence entry is tracked: the probe bundle
`applications/evidence/2026-12-03-headless-vnc-probe/` was committed on
2026-12-05 (it had stayed outside the 2026-12-04 set), the build notes under
`linux/docs/builds/` are committed, and the stray `qemu.pid` (written by
`linux/scripts/smoke_iso.py`) was removed. A plan item is done when its named
evidence exists and is committed, not when its edit exists in the tree.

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
open/blocked at that date (30 stated rows)**. OS-T-001 is backed by `make package-ledger` and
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
open/blocked at that date (30 stated rows)**. No keypress or session was run.

**v4.10 closes OS-L-016 with a source identity boundary:** `make identity-boundary`
requires both live boot entries to name `stitch` and `stitchreaperos`, rejects
installed GDM/SDDM/LightDM/Calamares autologin declarations, keeps the Hyprland
SDDM component under `lib/live/config`, and keeps the smoke account test-only.
The 16 tests include rejection cases for every claimed failure mode; the source
check runs before every stage target. This is source-config inspection only: no
ISO, display manager, installer or installed system was run. Linux suite is
**164 tests** (162 pass, 2 browser skips); combined **1,710 tests** (1,703 pass,
7 skipped). OS-L ledger **16 done**; OS-T remains 23 done, 2 partial, 5 open/blocked at that date (30 stated rows).

**v4.11 closes OS-T-017 with a signed local repository:** `make apt-repo` builds
`dist/apt-repo` from the payload `.deb` with `Packages`, `Packages.gz`, a SHA-256
`Release`, an armored `Release.gpg` and a binary public key. An ephemeral local
test key signs the metadata; the private key stays in a temporary GnuPG home.
`apt-get update` against the `file:` source succeeds in an isolated, non-root apt
state, while unsigned metadata and a tampered `Packages` pair are rejected. Six
tests cover the real signature, `gpgv`, `apt-get update`, both rejection cases,
bad input and public-only output. Linux suite is **170 tests** (168 pass, 2
browser skips); combined **1,716 tests** (1,709 pass, 7 skipped). OS-T ledger
**24 done, 2 partial, 4 open/blocked at that date (30 stated rows)**; OS-L moves to **17 done** because OS-L-060 shares the same local-repository proof. No release key,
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

1. **The operating systems are P0, in the owner’s 2026-12-22 order:** QAZ
   GEMSTONE Android app first, then StitchReaperOS, then Windows. Each stage runs
   to a verified stopping point before the next starts.
2. **Everything else is maintenance or support** until each stage’s gate passes.
   No new content track, no second front end rewrite, no engine experiment may
   delay the active stage.
3. **Fusion comes later.** One OS at a time, in layers. A fused image before two
   proven tracks would hide which layer failed.
4. **Debian 13.8 “trixie” remains the base.** One GNOME edition and one kernel
   (`linux-image-amd64`); Plasma and Hyprland were retired on 2026-12-07. The
   decision is in
   [`00_DISTRO_DECISION`](../linux/docs/00_DISTRO_DECISION.md) and
   [`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md).
5. **The tools stay original, the base stays upstream.** StitchRIP, Gem, QAZ,
   Vera, the local host and the boot frames are the original surface. GNOME,
   Calamares and Debian are not forked.

**Base decision (2026-11-26):** ship **Debian 13.8 “trixie” amd64**. The Debian 13
base is unchanged; 13.8 is the current point release (2026-11-21) and supersedes the
13.7 pin. Calamares in trixie remains 3.3.14-1 and live-build remains
1:20250505+deb13u1. Sources, alternatives and reversal triggers are in
[`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md).

Everything below is the evidence for those five sentences.

---

## Sections 1, 2, 4 and 7 — Part 2

Those four sections are carried verbatim by
[`00_MASTER_PLAN_PART2.md`](00_MASTER_PLAN_PART2.md): §1 what was found, §2 the
verified truth and status table, §4 phases and gates, and §7 the supersession
map. Numbering is unchanged, so every cross-reference reads the same. Part 2,
which owns the status table, states the current OS-L and OS-T splits with their
ledger and the 2026-12-03 re-derivation date; §8 below keeps the same figures in
its current-totals paragraph and treats the dated rows as history.

---

## 3. The ruling

### 3.1 Priority stack

| Priority | Work | Why this order |
|---|---|---|
| **P0** | QAZ GEMSTONE Android app: tests, lint, debug APK, device proof where hardware exists | First stage of the owner’s 2026-12-22 order |
| **P1** | StitchReaperOS: Linux image build → boot → install → first boot → apps offline, then release 0.1.0 | Second stage; starts after the Android stage reaches its verified stopping point |
| **P1 support** | Shell/session contract, StitchRIP gaps, critical payload fixes | The OS needs a terminal that works and a payload that stages |
| **P2** | UE5 vertical slice, Vera covenant, QAZ review, Persona/Math | Valuable, but none is the armor |
| **P3** | Windows track, corpus/novels, art polish | Windows starts only after the StitchReaperOS stage |
| **P4** | Fusion evaluation; macOS, BSD and embedded/RTOS sibling tracks | Fusion requires StitchReaperOS E4/E5 and one sibling E3; siblings start after StitchReaperOS E5 and do not gate it |

### 3.2 The operating-system decision

- **Separate now.** `linux/`, `android_host/`, and the future Windows, macOS, BSD
  and embedded/RTOS tracks keep their own build, tests and release tags. A failure
  must name its layer. The sibling OS projects are P4 and do not block Linux.
- **Fuse later, by contract, not by merge.** The fusion plan is
  [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md). The shared
  contract (payload layout, launcher names, state paths) is defined now so fusion
  is a packaging change, not a rewrite.
- **Android is the first track under the 2026-12-22 owner directive.**
  StitchReaperOS is second and Windows third. Linux remains the only track that
  can be built, booted and installed end to end from a Debian host with free
  tools once its stage begins.
- **Fusion waits for StitchReaperOS.** Windows and Android stay separate for
  maintenance and are not fused. Fusion is not evaluated until StitchReaperOS is
  E4/E5 and one other track is E3, with the owner’s signature on the shared
  contract ([`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md)).

### 3.3 Why Debian, from this tree

This is not a generic distro preference. The existing recipe already depends on
Debian’s package names, archive layout and image tooling:

| Existing tree evidence | What it already assumes | Why that favours Debian |
|---|---|---|
| `linux/config/auto/config` | `lb config --mode debian --distribution trixie --bootloaders "grub-efi grub-pc"`; no backports branch | This is Debian `live-build` syntax and Debian archive naming. Ubuntu or Fedora would replace the image pipeline, not just the logo. |
| `linux/config/common/package-lists/{60-installer,70-boot}.list.chroot` | `calamares`, `calamares-settings-debian`, `grub-pc-bin`, `grub-efi-amd64-bin` | The installer and its Debian settings are Debian packages; using them removes a port and keeps the supported module sequence. |
| `linux/config/common/package-lists/*.list.chroot` | `live-boot`, `network-manager`, `pipewire-audio`, `python3`, `chromium`, `git` | All resolve from Debian 13 main. The payload is Python and HTML, so a stable base is an advantage, not a limitation. |
| Edition package list | `gdm3`/`gnome-shell` | GNOME is in trixie; the one edition needs no third-party repository and no backports archive. |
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
- Reimplementing GNOME.
- Porting the Python/QAZ/PTY backend to C++ for UE5.
- Claiming VR, cloth, final art, or hardware certification that has not been run.

---

## 8. Change log

The `v4.x` notes above and the dated rows preserve the Linux and combined
totals measured at that version; only the current totals below are refreshed.
The current v4.21 totals are **192 Linux tests** (190 pass, 2 browser skips) and
**1,739 combined tests** (1,732 pass, 7 skipped). The Linux total was re-measured
with `make -C linux check` on 2026-12-04. Both ledger splits were re-derived on
2026-12-03 (OS-T) and 2026-12-04 (OS-L) from the ledgers, not from prose: the
OS-T ledger is **24 of 40 done, 2 partial, 14 open/blocked** (30 rows with a State
column read 24 done, 2 partial and 4 open; OS-T-031–OS-T-040 have no State column
and are open by derivation), and the OS-L ledger is **24 of 136 done, 5 partial,
107 open/blocked**. Part 2,
which owns the status table, states the same two splits with their sources.
A dated row quotes the split measured at that version — the OS-T rows over that
date's 30-row ledger, the OS-L rows over that date's pre-L10 ledger — and is
history, not a current count.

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
| 2026-11-30 | v4.7 — OS-T ledger settled against the tree: OS-T-001 closed on `make package-ledger` plus the package-ledger test; OS-T-005 closed on `make stage-gnome` plus the help-page tests. OS-T-002/006/019/022 remain partial with exact missing pieces; OS-T-014/015/017/018/025 name their graphical-session, build-host, root-system or running-installer blockers. Ledger count 21 done, 4 partial, 5 open/blocked at that date (30 stated rows); Linux suite unchanged at 127 tests (125 pass, 2 browser skips), combined 1,673 (1,666 pass, 7 skipped). |
| 2026-11-30 | v4.8 — OS-T-002 closed: the shared package lists are split into nine declared, non-overlapping groups (live-init, kernel, network, audio, runtime, console-fonts, installer, boot, desktop-portal), with the ledger regrouped to 13 groups. `make package-groups` checks the manifest, group files, order, required anchors and duplicate packages; six tests include five rejection cases. |
| 2026-11-30 | v4.9 — OS-T-006 closed: the 11 user-facing surfaces are visible in the menu and bound to the same accelerators in GNOME, Plasma and Hyprland. `make keyboard-surface` reads `config/keyboard-surface.json`, checks the Hyprland binds, the Plasma `X-KDE-Shortcuts` plus KGlobalAccel registry, and the GNOME dconf keyfile/profile/update hook; it rejects missing, hidden, untracked, unbound and conflicting surfaces. Fourteen tests include one rejection case per failure mode. Linux suite re-measured at 147 tests (145 pass, 2 browser skips), combined 1,693 (1,686 pass, 7 skipped); OS-T ledger 23 done, 2 partial, 5 open/blocked. No keypress or session was run. |
| 2026-11-30 | v4.10 — OS-L-016 closed at source-config level: `make identity-boundary` requires both live boot entries to name `stitch`/`stitchreaperos`, rejects installed GDM/SDDM/LightDM/Calamares autologin declarations, keeps the Hyprland SDDM component under `lib/live/config`, and keeps the smoke account test-only. Sixteen tests include rejection cases for every claimed failure mode. Linux suite re-measured at 164 tests (162 pass, 2 browser skips), combined 1,710 (1,703 pass, 7 skipped); OS-L ledger 16 done, 2 partial, 68 blocked. No ISO, display manager, installer or installed system was run. |
| 2026-11-30 | v4.11 — OS-T-017 closed at local-test-key scope: `make apt-repo` builds a flat signed `file:` repository from the payload `.deb` with `Packages`, `Packages.gz`, a SHA-256 `Release`, an armored `Release.gpg` and a binary public key. The private key stays in an ephemeral GnuPG home; only the public test key is written. `apt-get update` succeeds in an isolated non-root apt state, while unsigned and tampered metadata are rejected. Six tests cover the real signature and `gpgv`, `apt-get update`, unsigned rejection, tampered metadata, bad input and public-only output. Linux suite re-measured at 170 tests (168 pass, 2 browser skips), combined 1,716 (1,709 pass, 7 skipped); OS-T ledger 24 done, 2 partial, 4 open/blocked at that date (30 stated rows). No release key, published archive or package installation is claimed. |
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
| 2026-12-07 | v4.24 — Linux consolidated to one GNOME edition on Debian 13.8 trixie with one shared kernel; Plasma and Hyprland are retired as targets (edition trees, Makefile targets, backports branch and edition-only package tests removed). The Linux suite is 182 tests, OK, 2 skipped; keyboard surface 11 accelerators, menu policy 11 branded launchers and 4 native surfaces, package ledger 71 packages, smoke matrix 2 cells. Dated build records for the retired editions remain under `linux/docs/builds/` as evidence. No ISO was built, installed or booted in this workspace. |
| 2026-12-02 | v4.23 — QAZ 4.0 integration: `QAZ_4_0_PERSONA_CHARTER.md`, `QAZ_KNOWLEDGE_MASTERY_MATRIX.md` and `QAZ_RESEARCH_ENGINE.md` are authored as canonical specifications; 24 adoption items added (QA-046–061, QP-009–016). The live D01–D21 catalog taxonomy and its 224-subtopic coverage are unchanged, no engine, mastery or device claim is made, and the GemStone 5.1 prompt is indexed as intake pending a source tree. Totals: 63 files, 1,909 items = 729 committed + 1,180 backlog; 21 projects. |
