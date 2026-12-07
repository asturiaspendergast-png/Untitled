# Build and test

## Host requirements

Build on a **Debian 13.8 (trixie) root-capable host**, VM, or privileged container. live-build expects the build host’s bootloader tools to match the target distribution; do not build trixie images from an unrelated distro.

From `linux/`, run:

```bash
sudo ./scripts/bootstrap-build-host.sh
```

The script refuses non-Debian, non-trixie, non-13.8 and non-amd64 hosts (it reads `/etc/debian_version`, because Debian's `VERSION_ID` names only the major release), installs the exact ISO build package set, checks the required commands, verifies both GRUB module directories (`/usr/lib/grub/i386-pc` and `/usr/lib/grub/x86_64-efi`) and their module artifacts, then prints the first valid build command. It installs `grub-common`, `grub-pc-bin`, `grub-efi-amd64-bin`, `mtools`, `live-build`, `debootstrap`, `debian-archive-keyring`, `squashfs-tools`, `xorriso`, `make`, and `python3`; it deliberately does **not** install QEMU/OVMF, which are only needed for `make smoke`.

`make iso-check` reports the same contract. A missing tool, a non-root invocation and a host that is not Debian 13.8 trixie amd64 each appear in `missing`, the host as one `Debian 13.8 trixie amd64 host (found …)` entry, and `ready` stays false until all are fixed.

Manual equivalent:

```bash
sudo apt-get update
sudo apt-get install -y --no-install-recommends \
  live-build debootstrap debian-archive-keyring \
  squashfs-tools xorriso grub-common grub-pc-bin grub-efi-amd64-bin mtools \
  make python3
```

For the smoke runner, also install `qemu-system-x86` and `ovmf`; `make smoke-plan` does not need them. Optional: `qemu-utils`, `shellcheck`, `actionlint`.

The **Hyprland edition** is the only edition that enables `trixie-backports`; `config/auto/config` adds `--backports true` when `config/edition` is `hyprland`. The build host needs network access to Debian’s backports archive, and the package lists must resolve there rather than being copied from a newer Debian suite. The 2026-12-01 index carries `hyprland` 0.55.2+ds-1~bpo13+1; the build note must record the version actually selected.

**The archive alone is not installable.** The backports Release sets
`NotAutomatic: yes` and `ButAutomaticUpgrades: yes`, so the archive is added at a
priority below trixie and apt keeps trixie's `libxkbcommon0` 1.7.0-2. The first
real build stopped in the chroot install with
`hyprland : Depends: libxkbcommon0 (>= 1.12.3) but 1.7.0-2 is to be installed`.
The edition therefore also ships
`config/editions/hyprland/includes.chroot_before_packages/etc/apt/preferences.d/00-hyprland-backports.pref`,
which pins only `libxkbcommon0`, `libxkbregistry0` and `libxkbcommon-x11-0` to
`release n=trixie-backports` at priority 500. `stage.py` copies an edition's
`includes.chroot_before_packages` tree into the stage, and live-build installs it
before any package. Do not reach for `--apt-options "-t trixie-backports"`: it
leaks into live-build's own `apt-get update`/`upgrade` (`E: Invalid operation
trixie-backports`, then an interactive upgrade prompt). Do not pin `Package: *`
either: a trial build then selected 96 backports packages, including
`linux-image 7.3.4`, mesa and pipewire, instead of the trixie base this edition
keeps. The pin selects on the codename because the backports Release names
`Suite: stable-backports` and `Codename: trixie-backports` and carries no
`Archive:` field, so `release a=` matches nothing. The real build installed 15
backports packages; see [`builds/2026-12-04.md`](builds/2026-12-04.md).

### Package-name verification (2026-12-01)

Every entry in the common and edition `*.list.chroot` files was checked against
the Debian archive indexes for **trixie 13.8** and **trixie-backports**:

- `https://deb.debian.org/debian/dists/trixie/Release` — Version 13.8, dated 2026-11-21.
- `https://deb.debian.org/debian/dists/trixie-backports/Release` — dated 2026-12-01.
- `https://deb.debian.org/debian/dists/<suite>/<component>/binary-amd64/Packages.xz` for `main`, `contrib`, `non-free` and `non-free-firmware`.

All **97 unique names** (101 entries) resolve. 94 are in trixie; only
`hyprland` 0.55.2+ds-1~bpo13+1, `hyprpolkitagent` 0.1.3-2~bpo13+1 and
`xdg-desktop-portal-hyprland` 1.4.1-1~bpo13+1 are backports-only, and those
three are confined to the Hyprland edition. `mako-notifier` 1.10.0-1 is the
Debian package that provides `/usr/bin/mako`; the invalid `mako` name is not
used in any suite.

### Dependency-closure verification (2026-12-01)

Every package list was resolved through its declared `Pre-Depends` and `Depends`,
transitively, against the same archive indexes. This is a metadata check: nothing
was installed, no package was built and no ISO exists.

- `https://deb.debian.org/debian/dists/trixie/Release` — Version 13.8, dated 2026-11-21.
- `https://deb.debian.org/debian/dists/trixie-backports/Release` — dated 2026-12-01.
- `https://deb.debian.org/debian/dists/<suite>/<component>/binary-amd64/Packages.xz` for `main`, `contrib`, `non-free` and `non-free-firmware`.

Method: every edition resolves against `trixie`; Hyprland also resolves against
`trixie-backports`, the same suites `--backports true` enables. Alternative
dependencies use the first branch that resolves; version constraints use Debian
version ordering; a virtual dependency is satisfied by a package whose versioned
`Provides` matches; package selection prefers `trixie` (apt pin 500) over
`trixie-backports` (pin 100). `Recommends` and `Suggests` are excluded because
`config/auto/config` passes `--apt-recommends false`.

| Edition | Root names | Closure | Clauses | Virtual names | From backports | Unsatisfied |
|---|---|---|---|---|---|---|
| GNOME | 70 | 984 | 4,786 | 28 | 0 | 0 |
| Plasma | 64 | 1,082 | 6,299 | 18 | 0 | 0 |
| Hyprland | 72 | 975 | 4,648 | 29 | 15 | 0 |

**Unsatisfied dependencies: none in any edition.** Only Hyprland reaches outside
trixie, for 15 backports packages: `hyprland` 0.55.2+ds-1~bpo13+1,
`hyprpolkitagent` 0.1.3-2~bpo13+1, `libaquamarine10` 0.11.0-2~bpo13+1,
`libhyprcursor0` 0.1.14-1~bpo13+1, `libhyprgraphics4` 0.5.1-2~bpo13+1,
`libhyprlang2` 0.6.8-4~bpo13+2, `libhyprutils10` 0.11.1-1~bpo13+1,
`libhyprutils12` 0.13.1-2~bpo13+1, `libhyprutils13` 0.14.4-2~bpo13+1,
`libhyprwire3` 0.3.1-4~bpo13+1, `qml6-module-org-hyprland-style` 0.1.0-1~bpo13+1
`libxkbcommon0` 1.13.1-1~bpo13+1, `libxkbregistry0` 1.13.1-1~bpo13+1,
`libxkbcommon-x11-0` 1.13.1-1~bpo13+1 and
`xdg-desktop-portal-hyprland` 1.4.1-1~bpo13+1. The three xkbcommon names are
the ones this pass left out: it preferred trixie wherever a version satisfied the
constraint, while a real 2026-12-04 build installed the backports `libxkbcommon0`
and with it all 15. GNOME and Plasma select no backports package.

The resolver was falsified against known negatives before the run: a non-existent
name, a version above every candidate and a wrong versioned `Provides` all fail,
while real packages and the virtual names resolve (`default-logind` via
`libpam-systemd`, `localsearch` via `tracker-miner-fs`/`tracker-extract`,
`libndr6` via `samba-libs`, `qt6-base-private-abi` via `libqt6core6t64`).

A Recommends-inclusive pass, which is **not** what the image does, reports three
unavailable names: `wsdd` (via `gvfs-backends`), `touchegg` (via `cinnamon`) and
`software-properties-qt` (via `plasma-discover`). None exists in trixie or
trixie-backports and nothing provides them; `--apt-recommends false` keeps them
out of the image.

Limits: this proves declared dependency metadata resolves in the named indexes on
amd64. It does not prove installability — `Conflicts`/`Breaks`, file conflicts,
maintainer scripts, free space and the `trixie` security/update suites are not
resolved, recommends are out of scope, and no package was installed, no image was
built and no session was run. A later real build (2026-12-04) did install the
chroot and build the Hyprland ISO; it needed the pin above, so this pass's `0
unsatisfied` did not by itself make the edition installable. See
[`builds/2026-12-04.md`](builds/2026-12-04.md).

The current Cloud workspace is **not** a Debian build host: it has no root and no live-build/debootstrap toolchain, so `lb build` cannot run here. `/dev/kvm` is readable, and QEMU 8.2.2 plus OVMF from `.tools` booted the Hyprland ISO under BIOS; the squashfs was built in a KVM guest and the ISO was reassembled with a host-side `xorriso`. Staging and recipe tests run here; `lb build` does not. The OS-T ledger is 24 of 40 done, 2 partial and 14 open/blocked, re-derived 2026-12-03 (30 stated rows at 24 done, 2 partial and 4 open; OS-T-031–OS-T-040 have no State column and are open by derivation); a closed row names the test or target below that covers it, and an open row names the missing session, build host, root system or installer.

## Commands

```bash
cd linux

make check                 # recipe + staging tests, no root
make browser-test          # headless QAZ route, tab, and workflow check
make stage                 # stage all editions under build/
make stage-gnome
make stage-plasma
make stage-hyprland
make payload-deb           # build the staged payload .deb; no root
make payload-deps          # audit .deb dependencies against the shared base
make payload-uninstall     # prove the .deb file list leaves no unit, launcher or payload
make apt-repo              # build a signed local apt repository and test key
make docs-bundle           # prove the staged offline docs need no network
make welcome-page          # validate the first-run welcome page
make minimal-variant       # validate the low-RAM proposal against the package policy
make recovery-design       # validate the recover design's restore boundaries
make package-groups        # validate the nine shared package-list groups
make package-ledger        # validate package-list entries against the ledger
make package-removal       # every package is protected or fully removable
make font-coverage         # every lesson sample has a shipped font provider
make licence-audit         # every shipped package has a licence declaration
make hardware-report       # collect a local hardware/boot report; no root
make payload-manifest      # two build comparison + dist/build-manifest.json
make known-issues          # regenerate docs/known-issues.md from the roadmap
make iso-check             # exit 0 only on a root Debian 13.8 host with the tools; exit 2 otherwise
make iso-gnome             # build GNOME live/install ISO
make iso-plasma            # build Plasma live/install ISO
make iso-hyprland          # build Hyprland live/install ISO
make smoke-plan            # print the ISO smoke matrix; no ISO needed
make evidence              # print the current evidence level for every phase
make status                # stage GNOME and check host/catalog/apps/versions
make status-json           # the same report as schema-1 JSON with tool inventory
make doctor                # diagnose a broken payload with one fix per failure
make launcher-contract     # check stable launcher ids and the nine primary surfaces
make keyboard-surface      # prove all three editions bind the shared keyboard surface
make identity-boundary     # prove the live user and installed-autologin boundary
make smoke                 # BIOS/UEFI boot -> offline Calamares -> first boot
make verify                # inspect images, sidecars and volume labels (needs xorriso)
```

`make smoke` exits 2 when an ISO, QEMU, or OVMF is missing. Use `make smoke-plan` to see the matrix without those inputs. The full evidence contract is in [`06_SMOKE_TEST.md`](06_SMOKE_TEST.md).

`make verify` exits `1`, not `2`, when it cannot verify. A missing image, a missing `.sha256` sidecar, a checksum mismatch, an absent `xorriso` (`xorriso not found; cannot verify the ISO volume label`) and a volume label that names another edition all fail the command. `xorriso` is in the install set above; `make verify` never skips the label check and never reports a pass for an image it did not inspect.

`make status` stages GNOME, then runs `scripts/status.py` against the staged payload. It checks `LINUX_VERSION`/`MIGRATION.json`, the real `desktop/host.py --check` state, the QAZ catalog counts, Vera, QAZ Academy and StitchRIP. It exits 0 only for `status: healthy`. This proves the payload is internally consistent and can answer its own state request; it does **not** prove a Linux session, an installed system, or an ISO boot.

`make status-json` runs the same `checks()` rows as `make status` and prints a
schema-1 JSON document: `root`, `healthy`, `summary` counts, one `checks` entry per
surface, and a `tools` inventory with each surface's role and version. Values the
payload cannot supply are `null`. A failing check still emits valid JSON and exits
1, so callers never have to parse a partial report. It proves the same staged-payload
state as the human output; it is not a session or installed-system check.

`make doctor` runs the same checks plus a migration-manifest shape check
(absolute `payload_root`, safe unique targets). It prints one cause and one fix per
failed check — for example the user-service restart when the host is stopped, or
the payload reinstall command when a component is missing — then exits 0 only when
it prints `diagnosis: no fault found`. It diagnoses a staged payload; it does not
repair an installed system or replace the installer's own error log.

`make launcher-contract` stages GNOME, then runs `scripts/launcher_contract.py`
against the staged `usr/share/applications`. Every launcher must carry a stable
`X-StitchReaper-Id`; ids must be unique; the nine primary surfaces (shell,
terminal, gem, academy, vera, files, notes, settings, browser) must exist. It also
covers the per-app help entries generated at stage time. This proves menu metadata,
not that a desktop menu rendered or a launcher started a program.

`make keyboard-surface` reads `config/keyboard-surface.json` and checks the same
11 user-facing surfaces in all three editions: shell, terminal, Gem, QAZ
Academy, Vera, Files, Notes, Settings, Browser, Help and installer. Each must be
visible in the menu, carry a unique accelerator, and agree with the edition's
native source: Hyprland `bind` lines, Plasma `X-KDE-Shortcuts` plus a
`/usr/share/kglobalaccel` registration copy, and the GNOME system dconf keyfile
with its `system-db:local` profile and executable `dconf update` hook. A missing
or hidden entry, an untracked visible launcher, an absent or conflicting
accelerator, a wrong command, or an edition whose menu launcher/package is
missing fails; `make stage`, `make stage-gnome`, `make stage-plasma` and
`make stage-hyprland` run it before staging. It reports 3 editions, 11 surfaces
and 33 accelerators. This is declaration-level proof only: no keypress, menu
traversal, display manager or desktop session was run, and `dconf update` itself
runs only on a real Debian build host.

`make identity-boundary` reads the live-build boot parameters, the shipped GDM,
SDDM, LightDM and Calamares configuration, and the Hyprland live-only SDDM
component. It requires both live boot entries to set `username=stitch` and
`hostname=stitchreaperos`, rejects any installed-system automatic or timed login
(including `doAutologin: true`), rejects a live-only component copied outside
`lib/live/config`, and requires the disposable smoke account to remain test-only.
`make stage`, `make stage-gnome`, `make stage-plasma` and `make stage-hyprland`
run it before staging. This is source-config inspection only: no ISO, display
manager, installer or installed system was run.

`make menu-policy` runs `scripts/menu_policy.py` over the common overlay and all
three edition overlays. It rejects a branded entry that shadows a known upstream
application desktop id, sets `Hidden`, `NoDisplay`, `OnlyShowIn` or `NotShowIn`,
or points a native surface at another edition's binary. It reports 33 branded
launchers, 12 native surfaces and 0 upstream app shims across GNOME, Plasma and
Hyprland. The one non-application exception, the hidden Debian Calamares alias,
must exec the branded installer. This is source metadata; no menu was opened.

`make preview-cache` runs `scripts/cache_headers.py` against the staged payload.
It starts `desktop/host.py` on `127.0.0.1` with an ephemeral port and probes `/`,
`/api/state`, `/qaz-academy`, `/desktop/gem.html`, `/favicon.ico`, a missing path
and `HEAD /`. All seven responses must carry `Cache-Control: no-store`,
`Pragma: no-cache` and `Expires: 0` with the expected status. It proves the
headers a client receives; it does not open a browser or prove a browser obeyed
them.

`make loopback-only` runs `scripts/loopback_only.py` against the same stage. It
imports the shipped `desktop/host.py`, requires `make_server("0.0.0.0", ...)` to
raise and `make_server("127.0.0.1", ...)` to bind a loopback address, requires
the CLI to exit 2 with a non-loopback explanation, and requires
`stitchreaperos-open` and `stitchreaperos-host.service` to pin `--host 127.0.0.1`.
This is binding behaviour only; it does not scan the machine for unrelated
listeners or prove a desktop session.

`make payload-budget` stages GNOME, then runs `scripts/payload_budget.py` against
the staged payload and prints the per-component table. It sums the apparent bytes of every top-level entry under `/opt/stitchreaperos`
and requires one row in `config/payload-budget.json` per entry, with a byte cap
and a reason; a component over its cap, a total over the total cap, an entry with
no row, a row with no entry, or component caps that add up above the total all
fail. `make stage` and `make stage-gnome` run it after staging, so an over-budget
stage exits non-zero. It reports 32,424,726 bytes in 864 files across 11
components against a 34,000,000-byte total. It measures the staged payload only;
it says nothing about the ISO, and it does not prove the payload runs.

`make locale-defaults` stages GNOME, then runs `scripts/locale_defaults.py`
against the seven files the image carries and against
`config/locale-defaults.json`. It requires `en_US.UTF-8` in `etc/locale.gen`,
`etc/default/locale` and `etc/locale.conf`; `Etc/UTC` in `etc/timezone` and in the
`etc/localtime` symlink target `/usr/share/zoneinfo/Etc/UTC`; and `us` with model
`pc105` in `etc/default/keyboard` and `etc/vconsole.conf`. It fails on a missing
file, a carrier that disagrees with the record or with another carrier, a locale
that is not well formed, a codeset that is not generated, a codeset outside the
recorded set, a zone that `zoneinfo` and a zone file do not resolve, and a
non-symlink `etc/localtime`. `make stage` and `make stage-gnome` run it after the
budget, so a broken default exits non-zero. It proves the declarations; the
keymap tables come from `xkb-data` and `console-setup`, no session is started,
and the installer's locale page is not exercised.

`make package-groups` reads `config/package-groups.json` and every shared
`config/common/package-lists/*.list.chroot`. It requires nine groups, one declared
file per group, the files in manifest order, a non-empty list, every declared
required anchor and no package shared with another group. An undeclared file, an empty group, a missing group, an out-of-order manifest, a
moved required package, a duplicate package or a missing group entry fails. It reports 9 groups, 54 packages, 20 required anchors and 0 duplicates.
`make stage`, `make stage-gnome`, `make stage-plasma` and `make stage-hyprland` run
it before staging. Source-level only: no package is installed and no image is built.

`make package-removal` runs `scripts/package_removal.py --self-check` over
`config/package-removal.json` and the package lists. The record names nine
protected capabilities — `python3`, `chromium`, `xdg-utils`, `systemd`,
`locales`, `calamares`, `calamares-settings-debian` and the two GRUB module sets —
each with a file or hook in this tree that fails without it. Every other package
is removed from a disposable copy of the lists and the ledger, and
`package_ledger.validate` is re-run on that copy; a one-sided edit (list only or
ledger only) fails. It reports 97 packages, 9 protected and 88 removable
simulations. Recipe-level only: no `apt`/`dpkg` removal, no ISO rebuild and no
session; the procedure is [`07_PACKAGE_REMOVAL.md`](07_PACKAGE_REMOVAL.md).

`make font-coverage` reads `config/font-coverage.json`, the real
`config/common/package-lists`, the real `config/locale-defaults.json` and the
`qaz_academy/lessons` markdown. It requires every non-ASCII character in the 374
lesson files (88 distinct, 10,099 occurrences) to fall in a declared Unicode
block whose provider ships in the shared base; it also requires every shipped
`fonts-*` package to be a provider or recorded as not required, the
`en_US.UTF-8` default to map to latin and punctuation, and every declared script
to be used by the corpus. It reports 5 scripts and 2 providers. A missing
provider, an uncovered character, locale drift, an unaccounted font, a stale
script, a sample outside its own blocks or overlapping blocks fails; a malformed
record exits 2. `make stage` and `make stage-gnome` run it. This is a
declaration-level check: no font binary or glyph is inspected, no package is
installed and no session is started. See [`08_FONT_COVERAGE.md`](08_FONT_COVERAGE.md).

`make licence-audit` reads `config/licence-audit.json`, the real
`config/common/package-lists` and the repository evidence paths. It requires one
declaration per shipped common package with a licence expression or the explicit
`UNRESOLVED` gap, a category from the record's allowed set, and a text source
(`repo:` evidence or `image:` built-image metadata). It reports 54 packages, 2
resolved from in-tree evidence, 52 counted gaps, 3 own components and 4 review
rows. An unaccounted or stale package, a blank licence, a bad category, a
duplicate, a missing `repo:` evidence path or a malformed record fails; a
malformed record exits 2. `make stage` and `make stage-gnome` run it. This is
declaration coverage, not a legal review and not a reading of licence texts; see
[`09_LICENCE_AUDIT.md`](09_LICENCE_AUDIT.md).

## Payload .deb

`make payload-deb` stages GNOME and builds
`dist/stitchreaperos-linux_<version>_all.deb` with `dpkg-deb --root-owner-group`.
It packages `/opt/stitchreaperos`, the `stitchreaperos-host.service` user unit,
the eight wrappers, all 16 StitchReaper launchers (including the six help
entries) and the 29-file offline help and documentation bundle (5 app pages,
welcome page, 20 bundled documents, help and bundle indexes, local stylesheet). It does not touch `/etc/os-release`
or any base-system file, does not install into `/`, and needs no root. The
package tests rebuild twice for a byte-identical archive, extract with
`dpkg-deb -x`, compare the tree with the stage, and run the extracted `status.py`
to `status: healthy`. `apt install`/`apt remove` against a running system remains
root/system-gated and is not proved by this build check.

`make payload-uninstall` builds the same `.deb`, reads its data archive, requires
every packaged path to be one of the owned surfaces, extracts it, removes exactly
the package's file list, and requires no payload, unit, wrapper, launcher or help
path to remain. It reports `payload uninstall: ok (919 files; payload=864;
units=1; launchers=16; wrappers=8; help=29; leftovers=0)`. This is a source-side
uninstall simulation, not `apt remove`; it does not run maintainer scripts or
prove a running system.

## Local signed repository

`make apt-repo` builds `dist/apt-repo` from the payload `.deb`: a flat `file:`
archive with `Packages`, `Packages.gz`, a SHA-256 `Release`, an armored
`Release.gpg` and a binary public key. `scripts/apt_repo.py` can use an existing
GnuPG home and key (`--gpg-home`, `--key`); with neither it generates an
ephemeral local test key, keeps the private key in a temporary GnuPG home, and
writes only the public key into the repository. `apt-get update` against the
source succeeds in an isolated, non-root apt state, and unsigned metadata or a
tampered `Packages` pair is rejected. The test source is `file:` and the
command does not install the package or touch the host's apt lists.

Six tests cover the real signature and `gpgv` verification, the isolated
`apt-get update`, unsigned rejection, tampered metadata, bad input and
public-only key output. This closes OS-T-017 at local-test-key scope: no release
signing key, published archive or client-machine install is claimed.

## Offline documentation bundle

`make docs-bundle` stages GNOME, then verifies the bundle under
`usr/share/stitchreaperos/help/docs`. It holds 20 documents — the Linux README,
the design and build/operate docs, the minimal-variant and recovery designs,
the welcome page, known issues and the five app contracts —
plus an index and a local stylesheet. Every page is a self-contained HTML copy;
external URLs are replaced with `[external link omitted]`, there is no script,
remote CSS, image fetch or web font, and every local reference resolves. The
Help index links to the bundle, so the five app pages and the full Linux set are
reachable with no network. It reports `docs bundle: ok (20 documents, 21 HTML
pages, 0 network references)`. This proves the staged files and their links;
no browser was opened.

## Minimal variant proposal

`make minimal-variant` validates `config/minimal-variant.json` against the
97-package ledger and the nine protected capabilities. The proposal is GNOME
only, targets 2,048 MB RAM and 8 GB disk, removes six optional packages
(`gnome-backgrounds`, `gnome-disk-utility`, `gnome-system-monitor`, `loupe`,
`plymouth-themes`, `sddm`), adds nothing, and leaves 90 packages. It reports
`minimal variant: ok (GNOME; 2,048 MB RAM target; 8 GB disk; 97 base packages;
6 removed; 91 remaining; 9 protected capabilities retained; 0 added; no image)`.
It refuses a protected package, an unknown package, an addition, or a proposal
that claims a tested memory limit. This is a document-only proposal: the
current lists are unchanged and no image, session, installer or hardware was
measured. The gate before applying it is in [`10_MINIMAL_VARIANT.md`](10_MINIMAL_VARIANT.md).

## Recovery design

`make recovery-design` validates `config/recovery-policy.json` for a future
`stitchreaperos recover`. The design restores only the payload, named user state
(QAZ Academy progress, Gem workbooks and Vera state) and the unit/launchers,
from a local `.deb`, an optional local state archive and a local manifest with
SHA-256 entries. It explicitly does not restore OS packages, the kernel or
firmware, boot structures, encryption keys, accounts, network configuration or
deleted data. Seven ordered steps cover verification, stopping the user
service, a rollback copy, installation, state restore and a final
`status`/`doctor` check; five failure cases and four unimplemented items are
recorded. It reports `recovery design: ok (3 restored groups; 6 exclusions;
7 flow steps; 5 failure cases; 4 unimplemented items; design only, no command)`.
The validator rejects a design that drops the bootloader exclusion, accepts a
network input, puts a URL or non-string in `inputs.required`/`inputs.optional`,
points at a URL, loses the rollback step, or claims a shipped command. The input
policy is enforced by `test_url_or_non_string_input_is_rejected`, which fails if
`inputs.required` or `inputs.optional` accepts a URL or non-string. This is a design gate: no `recover` command, backup, restore or
rollback transcript exists, and none was run. The full design is
[`11_RECOVERY_DESIGN.md`](11_RECOVERY_DESIGN.md).

## First-run welcome

`make welcome-page` validates `usr/share/stitchreaperos/help/welcome.html` in
the overlay: it requires local links to the Gem, QAZ Academy and Vera guide
pages, a `welcome-dismiss` control that closes the window, inline-only assets
and no network reference. It reports `welcome page: ok (3 app links; dismiss
control; 0 network references)`.
`stitchreaperos-welcome` opens the local file in Chromium app mode and writes
`$XDG_CONFIG_HOME/stitchreaperos/welcome-shown` only after that launch exits
successfully; `/etc/xdg/autostart/stitchreaperos-welcome.desktop` runs it at
login. A failed browser or `xdg-open` launch leaves no marker, so the next login
retries. A fake-browser test proves the first launch and the no-op second run;
two failed-launch tests prove the failed browser and `xdg-open` paths do not
suppress the retry. The page is static and local; no graphical window, click,
display-manager autostart or hardware run exists. The design is
[`12_WELCOME.md`](12_WELCOME.md).

`make payload-deps` builds the `.deb`, then reads its `Pre-Depends` and `Depends`
fields with `dpkg-deb -f` and requires every entry to resolve from
`config/common/package-lists` — the packages present on all three editions. An
edition-only dependency is rejected because the package must install on GNOME,
Plasma and Hyprland alike. It reports the dependency, the resolving package and
the shared-base count, then exits 0 only for `dependency audit: ok`. This is a
metadata audit: it does not install the package, resolve apt versions, or prove
the package can be fetched.

`build.py iso` stages the selected edition, runs `lb config` and `lb build` in the generated tree, then writes:

```text
dist/stitchreaperos-linux-<edition>-<version>-amd64.iso
dist/stitchreaperos-linux-<edition>-<version>-amd64.iso.sha256
```

The generated live-build tree is disposable and ignored. Re-run `make stage` after changing package lists, overlays, branding, or the migration manifest.

## Staged QAZ browser check

`make browser-test` runs a headless Chromium check against a disposable staged GNOME payload. It verifies that `/qaz-academy` returns the QAZ page, that the curriculum panel is visible, and that all four navigation tabs select and reveal their panels. It also searches the curriculum, opens and closes a lesson dialog, checks a lesson and verifies progress survives a reload, and saves and exports an edited art card.

This is a browser-host test. It does **not** boot an ISO, start a display manager, or launch the page inside a Linux desktop session.

```bash
cd linux
python3 -m pip install -r requirements-browser.txt
python3 -m playwright install chromium
# On a headless host, install Chromium's system libraries/fonts too:
# python3 -m playwright install --with-deps chromium
make browser-test
```

The dependency is test-only and is not staged into the image. `make check` discovers the same test; without Playwright it skips with the install command, while `make browser-test` makes that dependency explicit by exiting 2 rather than reporting a skip as a pass. On a headless container or build host, Chromium also needs its NSS, X11, and font system packages; `--with-deps` installs them when run with the necessary privileges.

[`.github/workflows/check.yml`](../../.github/workflows/check.yml) has two relevant jobs. `release-gate` runs the full unprivileged Linux suite, including the staged QAZ browser check when Playwright is available. `browser` runs `make browser-test` in the pinned Playwright Python container after installing `requirements-browser.txt` and Chromium with `--with-deps`; the container already carries Chromium's system libraries, so no privileged host package installation is needed. Neither job has been observed running on GitHub from this workspace.

## What `make check` proves

- The Linux source tree exists and has a parseable version.
- `/etc/os-release` identity is StitchReaperOS, not Debian.
- Package lists are syntactically valid, non-empty, and free of obvious duplicates.
- Every migration source exists and every installed target is inside `/opt/stitchreaperos`.
- Every app launcher parses, has the required desktop-entry keys, and carries a unique `X-StitchReaper-Id`; the nine primary surfaces exist and a missing or duplicate id fails the contract.
- Both live boot entries use `username=stitch` and `hostname=stitchreaperos`; no installed GDM, SDDM, LightDM or Calamares configuration enables autologin; the Hyprland SDDM component stays live-only; the smoke account stays test-only.
- Edition launchers use the correct file manager/editor/settings binary.
- Branding files, Calamares descriptor, Plymouth files, service unit, and wrappers exist.
- All three editions stage into separate temporary trees.
- The staged host runs its own `--check` from the staged layout and sees the catalog.
- The staged host serves `/api/state`, `/api/gem`, the reference shell, Gem, and QAZ Academy over HTTP; server paths outside the allowed roots return 404.
- When Playwright and Chromium are installed, headless Chromium loads `/qaz-academy` from a disposable stage and exercises all four navigation tabs, search, the lesson dialog, progress persistence across a reload, and art export. This is separate from ISO/session verification; see “Staged QAZ browser check” above.
- The staged StitchRIP and Vera modules both import and print usage from the installed payload layout.
- The payload `.deb` builds reproducibly, extracts to the staged `/opt` tree, and the extracted status command reports healthy.
- The `.deb` dependency audit accepts `python3` from the shared base and rejects an unknown or edition-only dependency.
- `status --json` is valid parseable JSON on both healthy and failing stages, its tool versions match the human detail lines, and the human output remains unchanged without the flag.
- `doctor` reports no fault on a healthy stage and names the service fix, catalog reinstall or manifest repair for each injected fault; the wrapper dispatches `status` and `doctor` and rejects unknown commands.
- Every shared package list is declared exactly once in `config/package-groups.json`, carries its required anchors, and shares no package with another group; every package-list entry has a package-ledger row with a reason and exit test; offline help pages exist for every app README.
- Every package-list entry is either protected by `config/package-removal.json` with existing evidence or provably removable without leaving a stale ledger row; a one-sided removal fails.
- Every non-ASCII character in the shipped lesson markdown falls in a declared font block whose provider is in the shared base; every shipped `fonts-*` package is accounted for and the locale default matches the record.
- Every shipped common package has one licence declaration with a category and a text source, or the explicit counted `UNRESOLVED` gap; a blank, duplicate or stale declaration fails.
- The manifest test builds the payload twice and confirms matching package and payload hashes.
- The hardware-report command produces one tar.gz from a fake-root fixture without host commands or root.
- Known issues are generated from blocked/partial roadmap items, so an open P0 cannot silently disappear.
- Shell hooks and wrappers pass `sh -n`; Python scripts compile.
- No staged path escapes the payload root.

`make check` does **not** prove that the ISO boots, that Calamares installs, that a display manager starts, that the kernel has drivers for a given machine, or that the apps render correctly in a real session. The identity-boundary check inspects source declarations; it does not prove an installed system keeps the live account out. The smoke runner is the next step, but it is only evidence when it is actually run on a host with the image, QEMU, and OVMF.

## ISO test matrix

Run these on the build host and record results in `docs/builds/YYYY-MM-DD.md`. The automated subset is described in [`06_SMOKE_TEST.md`](06_SMOKE_TEST.md); do not replace a blank manual row with a claim from a dry run.

| Test | GNOME | Plasma | Hyprland | Evidence |
| --- | --- | --- | --- | --- |
| ISO generated and checksum verified | ☐ | ☐ | ☐ | file list + sha256 |
| BIOS boot to live desktop | ☐ | ☐ | ☐ | QEMU screenshot |
| UEFI/OVMF boot to live desktop | ☐ | ☐ | ☐ | QEMU screenshot |
| Plymouth theme visible | ☐ | ☐ | ☐ | boot screenshot |
| Display manager login | ☐ | ☐ | ☐ | screenshot |
| Calamares starts from live session | ☐ | ☐ | ☐ | screenshot |
| Install to blank disk succeeds | ☐ | ☐ | ☐ | installer log |
| Installed disk boots | ☐ | ☐ | ☐ | QEMU screenshot |
| Network (virtio) works | ☐ | ☐ | ☐ | `ip addr`, browser |
| Audio device appears | ☐ | ☐ | ☐ | `wpctl status` |
| StitchRIP opens | ☐ | ☐ | ☐ | screenshot |
| Gem opens and `7+8=15` | ☐ | ☐ | ☐ | screenshot |
| QAZ Academy works offline | ☐ | ☐ | ☐ | screenshot |
| Vera opens and exits cleanly | ☐ | ☐ | ☐ | terminal transcript |
| No console errors in the session journal | ☐ | ☐ | ☐ | `journalctl -b` excerpt |

The Hyprland column includes the backports package resolution and must confirm that SDDM selects `hyprland.desktop`, not a fallback session.

## QEMU examples

```bash
# BIOS
qemu-system-x86_64 -m 4096 -smp 2 -enable-kvm \
  -drive file=dist/stitchreaperos-linux-gnome-0.1.0-amd64.iso,media=cdrom,readonly=on \
  -boot d

# UEFI (OVMF path varies)
qemu-system-x86_64 -m 4096 -smp 2 -enable-kvm \
  -bios /usr/share/OVMF/OVMF_CODE.fd \
  -drive file=dist/stitchreaperos-linux-plasma-0.1.0-amd64.iso,media=cdrom,readonly=on \
  -boot d
```

If `/dev/kvm` is unavailable, remove `-enable-kvm`; expect a slow software-rendered boot.

## Calamares validation

The recipe installs `calamares` and `calamares-settings-debian`, then overlays the StitchReaper branding component. The Debian settings package owns the install sequence. A hook points `settings.conf` at `branding: stitchreaperos`.

The image ships both non-conflicting GRUB module sets (`grub-pc-bin` and `grub-efi-amd64-bin`) plus `efibootmgr` and `dosfstools`. A narrow override of Debian's `calamares-bootloader-config` helper verifies the target has the matching GRUB modules and runs `update-grub` without installing the conflicting `grub-pc`/`grub-efi` metapackages. This is meant to make offline BIOS and UEFI installs possible; the helper itself is not yet exercised by a real install.

Do not claim the installer works until:

1. Calamares starts from the live session.
2. With networking disabled, it partitions a blank disk and installs GRUB for the booted firmware. The offline helper must find the matching GRUB modules; it must not fetch a metapackage.
3. The installed system boots without the live medium.
4. The installed user can log in, and the live `stitch` autologin does not leak into the installed system.

## Honest current status

- `make browser-test` passed here against a disposable staged payload: `/qaz-academy` rendered, all four tabs switched panels, search and the lesson dialog ran, progress survived a reload, and art export downloaded the edited card in headless Chromium. No ISO or Linux desktop session was started; see “Staged QAZ browser check”.
- The Linux CI workflows are installed for relevant pushes/manual runs and pull requests; neither has been executed by GitHub in this workspace. Their syntax and repository policy invariants are covered locally by `actionlint` and `.github/tests/test_workflows.py`.
- Staging and recipe tests can run here.
- `make payload-deb` builds and extracts the payload `.deb` here; `make payload-uninstall` removes its file list with zero leftovers, `make apt-repo` builds and signs a local `file:` repository and proves `apt-get update` in an isolated non-root apt state, `make docs-bundle` verifies the staged offline docs with 0 network references, `make minimal-variant` checks the low-RAM proposal without building an image, `make recovery-design` checks the recovery boundaries without shipping a command, and `make welcome-page` checks the first-run page without opening a window. `apt install`/`apt remove` on a clean system remain unrun; they are the remaining G-L5 proof. The repository uses a local test key, not a release key.
- The ISO build is blocked by missing privileges and tools; `make iso-check` is expected to exit 2 here.
- The OS-L-016 identity boundary is source-config checked only; no boot, installer, display-manager, or hardware test has been run.
- The images are unsigned and have no Secure Boot support yet.
