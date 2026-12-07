# StitchReaperOS — Linux track

**Status:** Linux-first build track, started 2026-11-14. The image is a recipe and staged payload, not a tested ISO yet. The OS-T ledger is 24 of 40 done, 2 partial and 14 open/blocked, re-derived 2026-12-03 (30 stated rows at 24 done, 2 partial and 4 open; OS-T-031–OS-T-040 are open by derivation).

**Sequence:** [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md) and
[V01.02](../documentation/volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md).
`linux/TODO.md` holds the execution steps (historical ordering, live checkboxes); the
OS-first ruling puts Linux before Windows and Android, which stay separate tracks.

This folder separates the Linux operating system from the Windows and Android tracks. It is the canonical installer path for StitchReaperOS: the former root kiosk/bookworm ISO is retired. This track builds a normal, installable Linux desktop with **one GNOME edition**:

| Edition | Session | Installer | Purpose |
| --- | --- | --- | --- |
| `gnome` | GNOME 48 + GDM | Calamares | The single shipped edition |

The Linux track was consolidated to GNOME on 2026-12-07. The Plasma and Hyprland editions are retired: Plasma's ISO build was blocked in this workspace on missing `lb`/`debootstrap`/`mksquashfs`/`xorriso`/`grub-mkrescue`/`mcopy`, a Debian 13.8 host and root, and Hyprland needed `trixie-backports` and only ever reached QEMU smoke evidence. The decision is recorded in [`docs/00_DISTRO_DECISION.md`](docs/00_DISTRO_DECISION.md); dated build notes under [`docs/builds/`](docs/builds/) are historical evidence of the retired editions, not current targets.

The edition is **StitchReaperOS**, not Debian with a wallpaper. The base is Debian 13.8 “trixie” because it is the current stable point release (rechecked 2026-11-26), ships GNOME 48 in trixie main, and already uses Calamares for its official live images. One shared Debian kernel (`linux-image-amd64` in `config/common/package-lists/10-kernel.list.chroot`) serves the image. The StitchReaper layer supplies the brand, the minimal package policy, the local app host, and the migrated desktop, Gem, QAZ Academy, Vera, and StitchRIP code.

## What is here

```text
linux/
├── config/                 live-build shared base and edition package lists
├── branding/               os-release, Calamares, Plymouth, wallpaper, logo
├── overlay/                files installed into the live root (`/`)
├── apps/                   app integration contracts and migration notes
├── migration/              source → target manifest for existing code
├── scripts/                bootstrap, stage, build, verify, smoke
├── tests/                  recipe and staging tests (no root)
└── docs/                   decision, architecture, app matrix, migration, build, smoke, layers, package removal, font coverage, licence audit
```

The numbered hierarchy is deliberate: `00_control` is this README/TODO/docs, `10_base` is `config/`, `20_branding` is `branding/`, `30_apps` is `apps/` plus `overlay/`, `40_migration` is `migration/`, and `50_tests` is `tests/`. See [`docs/05_LAYER_MAP.md`](docs/05_LAYER_MAP.md).

## Current verification

Checked in the Cloud workspace on 2026-11-15; the status check was added 2026-11-18 and the suite, OS-T ledger and OS-L-016 boundary were re-measured 2026-11-30:

- `make check`: 182 tests, OK, 2 skipped without Playwright. They cover the staged GNOME edition, the package-group split, the staged host catalog check, HTTP checks for the shell, Gem, QAZ Academy, and Gem API, the staged StitchRIP/Vera entry points, the launcher contract, the shared keyboard surface, the identity boundary, the additive menu policy, preview cache headers, loopback-only binding, the payload size budget, the locale/timezone/keyboard defaults, the package removal procedure, the lesson font coverage, the licence declaration audit, the payload dependency audit, the signed local apt repository, status JSON, the package ledger, offline help, hardware report, build manifest, known issues, the recovery design, the welcome page, and the smoke runner's fake-QEMU path.
- `make browser-test`: the staged `/qaz-academy` page rendered, all four navigation tabs worked, search and the lesson dialog ran, progress survived a reload, and art export downloaded the edited card in headless Chromium here. This is a browser-host check only: no ISO was booted and no Linux desktop session was launched.
- Linux CI: the `browser` job in [check.yml](../.github/workflows/check.yml) runs the staged QAZ browser check in the pinned Playwright Python container, with no host package installation. The `release-gate` job runs the rest of the Linux suite; the browser tests are the only part it skips. Neither GitHub execution has been observed from this workspace.
- `make stage`: `build/gnome` is generated successfully.
- `scripts/bootstrap-build-host.sh`: shell syntax and package/GRUB assertions are covered by the tests; it has **not** been executed here because this workspace is not a Debian 13.8 root build host.
- `make smoke-plan`: prints the GNOME × BIOS/UEFI matrix (two cells) without booting.
- `make evidence`: prints the evidence level for every phase from artifacts. With the payload `.deb` built it reports L0 E1, L1–L5 E0, L6 E2 and L7–L9 E0; it never promotes a phase without one.
- `make status`: stages GNOME and checks the payload's versions, host, QAZ catalog, Vera, QAZ Academy and StitchRIP. It reports `status: healthy` here; it does not boot the ISO or launch a desktop session.
- `make status-json`: the same checks as `--json`, with a schema-1 document, summary counts and a six-entry tool inventory. It exits 1 on failure while still emitting valid JSON, so a caller never parses an empty report. It describes the staged payload only.
- `make doctor`: stages GNOME and diagnoses the same checks plus the migration manifest's shape; it names one concrete fix per failure. It reports `diagnosis: no fault found` here and exits 1 with a fault. This is staged-payload diagnosis, not an installed-system repair.
- `make launcher-contract`: stages GNOME and checks that every launcher carries a stable `X-StitchReaper-Id`, that ids are unique, and that the nine primary surfaces exist. It reports 17 launchers and 9 primary surfaces here. It proves menu metadata, not that a menu or session opened.
- `make keyboard-surface`: reads [`config/keyboard-surface.json`](config/keyboard-surface.json) and requires all 11 user-facing surfaces to be visible in the menu and bound to the same accelerator in the GNOME edition. GNOME is checked in the system dconf keyfile, profile and `dconf update` hook. It reports 1 edition and 11 accelerators, and it rejects a missing, hidden, untracked, unbound or conflicting surface. `make stage` and `make stage-gnome` run it first. This is declaration-level proof: no keypress, menu traversal or desktop session was run.
- `make identity-boundary`: reads the live-build boot parameters and the shipped GDM, SDDM, LightDM and Calamares configuration. It requires both live boot entries to use `username=stitch` and `hostname=stitchreaperos`, rejects any installed-system autologin declaration (GDM, SDDM, LightDM or Calamares `doAutologin: true`), and keeps the smoke account test-only. It reports two live entries, zero installed autologins and a test-only smoke account. Source-config inspection only; no ISO, display manager, installer or installed system was run.
- `make menu-policy`: scans the common overlay and the GNOME edition; it reports 11 branded launchers, 4 native surfaces and 0 upstream app shims. It rejects a launcher that shadows a known upstream app desktop id, sets `Hidden`/`NoDisplay`/`OnlyShowIn`/`NotShowIn`, or runs an edition-wrong native binary. Metadata only; no menu was opened.
- `make preview-cache`: starts the staged host on `127.0.0.1` and probes seven responses (`/`, JSON, QAZ Academy, Gem, favicon, a 404 and HEAD). Every response carries `Cache-Control: no-store`, `Pragma: no-cache` and `Expires: 0`. It proves headers, not that a browser honoured them.
- `make loopback-only`: imports the staged host and proves `make_server("0.0.0.0", ...)` is refused and `127.0.0.1` accepted, the CLI exits 2 on a public bind, and the launcher and user unit pin `--host 127.0.0.1`. Binding behaviour only; it does not scan the machine for other listeners.
- `make payload-budget`: stages GNOME, then measures every top-level entry under `/opt/stitchreaperos` and requires one row with a byte cap and reason in [`config/payload-budget.json`](config/payload-budget.json). It reports 27,142,608 bytes in 786 files across 11 components against a 34,000,000-byte total, largest `qaz_academy` at 13,701,118 of 14,500,000, and prints the per-component table. Staging skips git-ignored paths such as the Godot editor cache, so a fresh clone and a used working tree stage the same payload. An unlisted entry, a stale row, a component over its cap or a total over the cap fails; `make stage` and `make stage-gnome` run it, so an over-budget stage exits non-zero. Size measurement only; no image was built.
- `make locale-defaults`: proves the seven shipped carriers agree on `en_US.UTF-8` (`etc/locale.gen`, `etc/default/locale`, `etc/locale.conf`), `Etc/UTC` (`etc/timezone`, the `etc/localtime` symlink to `/usr/share/zoneinfo/Etc/UTC`) and `us` on `pc105` (`etc/default/keyboard`, `etc/vconsole.conf`), against [`config/locale-defaults.json`](config/locale-defaults.json). It rejects a missing file, a contradictory carrier, a malformed locale, a locale its codeset is not generated for, and a zone that is not a real IANA zone with a zone file; `make stage` and `make stage-gnome` run it, so a broken default exits non-zero. Declaration-level proof: the keymap tables themselves come from `xkb-data` and `console-setup`, and no session was started.
- `make package-removal`: reads [`config/package-removal.json`](config/package-removal.json), requires the nine protected capabilities (`python3`, `chromium`, `xdg-utils`, `systemd`, `locales`, `calamares`, `calamares-settings-debian` and the two GRUB module sets) to be listed with evidence that exists, and removes every other package from a disposable copy of the lists and ledger before re-validating the ledger gate. It reports 71 packages, 9 protected and 62 removable simulations; a one-sided edit fails. Recipe-level only: nothing was uninstalled and no image was rebuilt; the procedure is [`docs/07_PACKAGE_REMOVAL.md`](docs/07_PACKAGE_REMOVAL.md).
- `make font-coverage`: reads [`config/font-coverage.json`](config/font-coverage.json) and requires every non-ASCII character in the 374 shipped lesson files (88 distinct, 10,099 occurrences) to fall in a block whose provider package ships in the shared base. It accounts for all four shipped `fonts-*` packages (two providers, two recorded as not required by lessons), matches the `en_US.UTF-8` default to latin and punctuation, and reports 5 scripts and 2 providers. A missing provider, an uncovered character, locale drift, an unaccounted font, a stale script or overlapping blocks fails; `make stage` and `make stage-gnome` run it. Declaration-level only: no font binary or glyph was inspected, no package was installed and no session was started; the procedure is [`docs/08_FONT_COVERAGE.md`](docs/08_FONT_COVERAGE.md).
- `make licence-audit`: reads [`config/licence-audit.json`](config/licence-audit.json) and requires every one of the 54 shared-base packages to carry a licence expression or the explicit `UNRESOLVED` gap, a category and a text source. It reports 54 declarations, 2 resolved from in-tree evidence (`calamares` GPL-3.0-or-later, `python3` PSF-2.0), 52 counted gaps whose Debian texts live on the built image per [`OWNERSHIP_AND_LICENSES.md`](../OWNERSHIP_AND_LICENSES.md) §7, 3 own components (proprietary payload and metadata, MIT `veracodex`) and 4 review rows. A blank licence, a bad category, a duplicate, an unaccounted or stale package, a missing evidence path or a malformed record fails; `make stage` and `make stage-gnome` run it. Declaration coverage only: no legal compatibility review, no licence text is read from an installed package, nothing is installed and no image is built; the procedure is [`docs/09_LICENCE_AUDIT.md`](docs/09_LICENCE_AUDIT.md).
- `make payload-deps`: builds the payload `.deb`, then requires every `Pre-Depends`/`Depends` entry to resolve from the shared common package lists. It reports `python3` resolved against 54 base packages here; an edition-only or unknown dependency fails. It audits metadata only; nothing is installed.
- `make payload-deb`: builds a reproducible `dist/stitchreaperos-linux_0.1.0_all.deb` that owns the payload, the user unit, 8 wrappers, 16 launchers and 29 help files; it extracts the archive, compares the payload with the stage, and runs the extracted status command. `apt install`/`apt remove` on a clean system remains unrun.
- `make apt-repo`: builds `dist/apt-repo` from the payload `.deb`, with `Packages`, `Packages.gz`, a SHA-256 `Release`, an armored `Release.gpg` and a binary public key. It generates an ephemeral local test key (the private key stays in a temporary GnuPG home and is not written to the repository); `apt-get update` against the `file:` source succeeds in an isolated non-root apt state, and unsigned or tampered metadata is rejected. No release key, published archive or package installation is claimed.
- `make payload-uninstall`: builds the `.deb`, extracts it, removes exactly its file list, and requires zero payload, unit, wrapper, launcher or help leftovers. It reports `payload uninstall: ok (919 files; payload=864; units=1; launchers=16; wrappers=8; help=29; leftovers=0)`. This is package-file removal, not `apt remove` on a running system.
- `make docs-bundle`: stages GNOME and verifies the 20 Linux/app documents and 21 local HTML pages under `usr/share/stitchreaperos/help/docs`. Every reference is local; no external URL, script or remote CSS is present. Help links to the bundle. It proves the staged files only; no browser was opened.
- `make welcome-page`: validates the local `welcome.html`: Gem, QAZ Academy and Vera guide links, a dismiss control, inline-only assets and zero network references. The one-time wrapper opens the page in app mode and writes `$XDG_CONFIG_HOME/stitchreaperos/welcome-shown` only after the launch exits successfully; failed browser and `xdg-open` launches leave no marker so the next login retries. Fake-browser and fake-`xdg-open` tests prove the successful first launch, the no-op second run, and both failed-launch retries. No graphical window or click was run.
- `make minimal-variant`: validates `config/minimal-variant.json` against the 71-package ledger and the protected record. It reports GNOME only, a 2,048 MB RAM/8 GB disk target, 71 base packages, 5 optional removals, 66 remaining, all 9 protected capabilities retained, 0 added and no image. This is a proposal; no image or hardware measurement exists.
- `make recovery-design`: validates `config/recovery-policy.json` for a future `stitchreaperos recover`. It names three restore groups (payload, selected user state, unit/launchers), six exclusions (OS packages, boot structures, encryption keys, accounts, network, deleted data), seven ordered steps, five failure cases and four unimplemented items. It rejects a URL or non-string in either input list. It reports a design-only policy; no command, backup, restore or rollback transcript exists.
- `make package-groups`: validates [`config/package-groups.json`](config/package-groups.json) against nine shared list files. It reports 9 groups, 54 packages, 20 required anchors and 0 duplicates; an undeclared file, an empty group, a missing group, an out-of-order manifest, a moved anchor or a duplicate package fails. `make stage` and `make stage-gnome` run it first.
- `make package-ledger`: validates all 71 package-list entries against [`config/package-ledger.json`](config/package-ledger.json), including a reason and exit test across 11 groups.
- `make hardware-report`: writes `build/hardware-report.tar.gz` from local `/proc`, `/sys`, and available diagnostic commands; it needs no root or graphical session.
- `make payload-manifest`: stages GNOME, builds the payload twice, rejects differing hashes, and writes `dist/build-manifest.json`.
- `make known-issues`: regenerates [`docs/known-issues.md`](docs/known-issues.md) from the blocked and partial rows in the roadmap status ledger.
- `make session-evidence`: validates a G-L4 session bundle against [`V01.15`](../documentation/volumes/V01_OPERATING_SYSTEMS/V01.15_SESSION_EVIDENCE_CONTRACT.md): seven note fields, ten OS-L rows, ten exact PNGs and no unexpected PNG. It fails closed and names every missing artifact. It proves bundle shape, not that a screenshot shows anything; no session bundle exists here, so the only passing input is the labelled fixture under `tests/fixtures/e4-session-complete/`. It needs no Debian host, VM or network.
- No ISO has been installed or run on hardware here, and the consolidated GNOME track has no built ISO in this workspace. The dated build notes record historical images of the retired editions — GNOME and Plasma in [`docs/builds/2026-12-02.md`](docs/builds/2026-12-02.md), Hyprland in [`docs/builds/2026-12-04.md`](docs/builds/2026-12-04.md), plus later Hyprland rebuilds that existed under the gitignored `.tools/vm/out/`. They are evidence of work that was done, not current targets. `make smoke` has been run here against the retired Hyprland image and no cell is `ok`; see [`docs/06_SMOKE_TEST.md`](docs/06_SMOKE_TEST.md).

## Start here

```bash
cd linux
sudo ./scripts/bootstrap-build-host.sh  # Debian 13.8 amd64 build host
make check                  # recipe, staging, and optional browser tests
make browser-test           # optional headless QAZ route, tab, and workflow check
make stage                  # stage the GNOME edition under linux/build/
make payload-deb            # build the payload .deb; no root
make payload-deps           # audit .deb dependencies against the shared base
make payload-uninstall      # prove the .deb file list leaves no unit, launcher or payload
make apt-repo               # build a signed local apt repository and test key
make docs-bundle            # prove the staged offline docs need no network
make welcome-page           # validate the first-run welcome page
make minimal-variant        # validate the low-RAM proposal against the package policy
make recovery-design        # validate the recover design's restore boundaries
make package-groups         # validate the nine shared package-list groups
make package-ledger         # validate package-list entries against the ledger
make hardware-report        # collect a local hardware/boot report; no root
make payload-manifest       # two build comparison + dist/build-manifest.json
make known-issues           # regenerate docs/known-issues.md
make iso-check              # report missing build-host prerequisites (exit 2 when blocked)
make iso-gnome             # root + live-build: build the GNOME ISO
make smoke-plan            # print the ISO smoke matrix; no ISO needed
make evidence              # print the evidence level for every phase
make session-evidence      # validate an E4 session bundle (SESSION_BUNDLE=<dir>)
make status                # stage GNOME and check host/catalog/apps/versions
make status-json           # the same report as schema-1 JSON with tool inventory
make doctor                # diagnose a broken payload with one fix per failure
make launcher-contract     # check stable launcher ids and the nine primary surfaces
make keyboard-surface      # prove the GNOME edition binds the shared keyboard surface
make identity-boundary     # prove the live-user and installed-autologin boundary
make menu-policy           # keep branded launchers additive; upstream names stay visible
make preview-cache         # every preview response is no-store/no-cache
make loopback-only         # the preview host refuses non-loopback binds
make payload-budget        # fail the stage when the payload exceeds its size budget
make locale-defaults       # locale, timezone and keyboard defaults agree
make package-removal       # every package is protected or fully removable
make font-coverage         # every lesson sample has a shipped font provider
make licence-audit         # every shipped package has a licence declaration
make smoke                 # QEMU: live boot -> offline install -> first boot
```

`make browser-test` is a Playwright check against a disposable staged GNOME payload. It covers the route and four tabs plus search, the lesson dialog, progress persistence across a reload, and art export. It is not an ISO boot and does not launch a Linux desktop session. Install its test-only dependency and Chromium with:

```bash
python3 -m pip install -r requirements-browser.txt
python3 -m playwright install chromium
# On a headless host, install Chromium's system dependencies too:
# python3 -m playwright install --with-deps chromium
```

The detailed build prerequisites and the exact meaning of “verified” are in [`docs/04_BUILD_AND_TEST.md`](docs/04_BUILD_AND_TEST.md). The base decision and research links are in [`docs/00_DISTRO_DECISION.md`](docs/00_DISTRO_DECISION.md).

## What is deliberately not here

- No Windows or Android files. Keep those tracks separate until each is complete.
- No custom kernel, no forked desktop shell, no reimplementation of GNOME.
- No wholesale removal of upstream apps. The reduction is a package-list policy plus branded launchers; upstream packages stay updatable.
- No claim that an ISO has booted. This workspace has no root or live-build toolchain; `/dev/kvm` is readable, but QEMU/OVMF are absent. See the build document.

## Migrated StitchReaper surfaces

The first app slice is intentionally small and runs from the installed payload:

- **StitchRIP** — the real terminal package, launched from a branded launcher.
- **Gem** — the existing calculator/topology page, served by the local shell host.
- **QAZ Academy** — the offline explorer, served from its staged academy file at `/qaz-academy`.
- **Vera Bishop** — the existing Python terminal demo, launched from a branded launcher.
- **Reference shell** — the existing HTML desktop, available as the local host landing page.

See [`docs/03_MIGRATION.md`](docs/03_MIGRATION.md) and [`migration/manifest.json`](migration/manifest.json) for the source paths and exact targets. The todo list is [`TODO.md`](TODO.md).
