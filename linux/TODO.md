# StitchReaperOS Linux todo — execution detail

> **Historical ordering; live steps.** Linux work is sequenced in
> [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md) and
> [V01.02](../documentation/volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md).
> This file keeps the exact commands, checkboxes and evidence notes.

This is the Linux-only queue. It is ordered by dependency, not by date. A task is done only when its exit test is true on a clean machine. The OS-T ledger is 24 of 40 done, 2 partial and 14 open/blocked (2026-12-03, re-derived from the V01.03 State column: 30 stated rows at 24 done, 2 partial and 4 open, plus OS-T-031–OS-T-040, which have no State column); the OS-L ledger is 24 of 136 done, 5 partial and 107 open/blocked (2026-12-04, re-derived from the V01.02 item-status table; OS-L-024/025 are partial on measured boot evidence).

## Current verification (2026-11-15; status added 2026-11-18; suite, OS-T ledger and OS-L-016 boundary re-measured 2026-11-30, Cloud workspace)

- [x] `make check`: 192 tests, OK, 2 skipped (no Playwright). All recipe, staging, staged HTTP, terminal-entry, status/doctor, status-json, launcher-contract, keyboard-surface, identity-boundary, menu-policy, preview-cache, loopback-only, payload-budget, locale-defaults, package-groups, package-removal, font-coverage, licence-audit, dependency-audit, payload-uninstall, apt-repo, docs-bundle, welcome-page, minimal-variant, recovery-design, package-ledger, help, hardware-report, manifest, known-issues and fake-QEMU tests pass.
- [x] `make browser-test`: the staged `/qaz-academy` route and all four tabs render and switch, search filters the curriculum, the lesson dialog opens and closes, progress persists across a reload, and art export downloads the edited card in headless Chromium. This is a browser-host check, not an ISO boot or Linux desktop-session launch.
- [x] Linux CI: `.github/workflows/check.yml` has a `release-gate` job for the full unprivileged suite and a `browser` job for the staged QAZ check in the pinned Playwright Python container. Neither GitHub execution has been observed from this workspace.
- [x] `make stage`: all three editions stage; each staged host returns `catalog.available`.
- [x] `scripts/bootstrap-build-host.sh`: shell syntax and package/GRUB assertions are covered by tests; not executed here because this workspace is not a Debian 13 root build host.
- [x] `make smoke-plan`: prints the GNOME/Plasma/Hyprland × BIOS/UEFI matrix without booting.
- [x] `make iso-check`: exits 2 as expected; the missing tool set, the missing root privilege and the `Debian 13.8 trixie amd64 host (found …)` entry are all named in `missing`.
- [x] `make evidence`: one command prints the evidence level per phase from artifacts; with the payload `.deb` built, L0 is E1, L6 is E2, and L1–L5/L7–L9 are E0 because no ISO, boot, install or session artifact exists under `linux/dist/` or `build/`. The rebuilt Hyprland images live in `.tools/vm/out/`, which the report does not scan, so it prints `0/3 ISOs`.
- [x] `make status`: stages GNOME and reports `status: healthy` for payload versions, host, catalog, Vera, QAZ and StitchRIP. This is staged-payload proof, not a Linux session launch.
- [ ] Real ISO smoke run (`make smoke`): the runner ran here on 2026-12-04, but the GNOME cell was blocked (no ISO in the tree) and the Hyprland cell failed (no branded frame; the 2026-12-05 OVMF re-run reaches GRUB's menu, whose font glyphs are missing, but selects no entry), so no cell is `ok`. No offline Calamares install and no first boot ran; see `docs/06_SMOKE_TEST.md` and `docs/builds/2026-12-04.md`.
- [ ] Display-manager login, app launch, and hardware checks: SDDM starts but no session is reached, and no app launch or hardware check was run.

## Done in the recipe

- [x] Choose Debian 13 (point pin 13.8 “trixie”, rechecked 2026-11-26) as the base; record why and the alternatives in `docs/00_DISTRO_DECISION.md`.
- [x] Split into one shared base and three editions: GNOME 48, Plasma 6.3, and Hyprland from `trixie-backports`.
- [x] Define the minimal package policy: no office suite, no games, no duplicate browser, no full GNOME/KDE application bundles. Keep `git` as the explicit QAZ/StitchRIP workflow dependency.
- [x] Add a Calamares installer package and Debian settings package to the build recipe.
- [x] Add non-conflicting GRUB module packages plus an offline bootloader helper for BIOS and UEFI installs.
- [x] Add StitchReaperOS identity in `/etc/os-release`, `/etc/lsb-release`, hostname, issue, wallpapers, logo, Plymouth, the GDM greeter, and Calamares branding.
- [x] Add the Linux hierarchy, migration manifest, app manifest, and staging builder.
- [x] Stage the existing desktop, Gem, QAZ Academy site/catalog, Vera, math engine, art, and StitchRIP package into `/opt/stitchreaperos`.
- [x] Add branded launchers for the reference shell, StitchRIP, Gem, QAZ Academy, Vera, Files, Notes, Settings, and Browser.
- [x] Add a local user service for the read-only StitchReaper host and an autostart fallback.
- [x] Add unprivileged recipe/staging tests and a deterministic payload check (`host.py --check`).
- [x] Add a repeatable QEMU smoke runner covering all three editions, BIOS/UEFI, an offline Calamares install, and first boot; add a QEMU-only fw_cfg hook and fake-QEMU tests. Real execution remains in P0.

## P0 — build and prove the base OS

- [ ] Bootstrap a root-capable Debian 13.8 amd64 machine with `sudo ./scripts/bootstrap-build-host.sh`; it installs the exact ISO prerequisites and checks both GRUB module directories.
  - Exit test: the bootstrap prints `/usr/lib/grub/i386-pc` and `/usr/lib/grub/x86_64-efi`, then `make iso-check` exits 0, not 2.
- [x] Build the GNOME ISO with `make iso-gnome` (2026-12-02).
  - Exit test: the ISO and `.sha256` were verified on the build host; they are not
    in this workspace (`linux/dist/` is absent).
- [x] Build the Plasma ISO with `make iso-plasma` (2026-12-02); `sha256sum -c` OK.
- [x] Build the Hyprland ISO with `make iso-hyprland` (2026-12-04); this is the only edition that enables `trixie-backports`.
  - Exit test: all three editions have separate images and volume labels; three
    later Hyprland rebuilds are under `.tools/vm/out/`.
- [ ] Boot all three images in QEMU with UEFI and BIOS firmware, with software rendering.
  - Attempted 2026-12-04: the Hyprland BIOS boot reaches SDDM but no session; its
    UEFI boot prints GRUB's `unicode.pf2` but still reaches the menu on the
    original artifact (no live system under UEFI, 2026-12-05); the GNOME cell
    was blocked (no ISO in the tree); the Plasma artifact is absent too, and
    `make iso-plasma` refuses on `missing prerequisites` (2026-12-05). No live
    desktop was reached.
- [ ] Run Calamares from the live desktop and install to a blank virtual disk with networking disabled.
  - Exit test: partitioned disk, GRUB installed for the booted firmware, first boot reaches the same desktop; no leftover live user assumptions and no network fetch for the bootloader.
- [ ] Verify the first boot of the installed system with networking disabled.
  - Exit test: settings, terminal, file manager, browser, Gem, QAZ Academy, and StitchRIP open without a network.
- [x] Record the ISO size, build time, and SHA-256 in a dated build note (GNOME and
  Plasma in `docs/builds/2026-12-02.md`, Hyprland in `docs/builds/2026-12-04.md`).
  - Exit test: both dated notes exist with the exact image hashes.

## P1 — branding and session quality

- [ ] Confirm GDM shows the StitchReaper logo and dark wallpaper on a clean profile.
  - Exit test: greeter screenshot and no fallback Debian branding.
- [ ] Confirm SDDM uses the upstream Breeze theme, opens Plasma, and autologins only in the live session, never on the installed system.
  - Exit test: installed system asks for the account password after logout.
- [ ] Confirm the Hyprland edition selects the `hyprland.desktop` Wayland session under SDDM, starts Waybar, and does not fall back to another desktop.
  - Exit test: `echo $XDG_CURRENT_DESKTOP` reports Hyprland; the installed system asks for the account password after logout.
- [ ] Confirm Plymouth theme appears on all three editions and falls back cleanly when `splash` is removed.
  - Exit test: normal boot + `plymouth.enable=0` boot both work.
- [ ] Replace the current Plasma first-login workaround with a tested wallpaper/look-and-feel package.
  - Exit test: a fresh Plasma account gets the StitchReaper wallpaper without a script error.
- [ ] Add a GRUB theme and a branded boot menu; keep BIOS and UEFI entries identical.
  - Exit test: both firmware modes show StitchReaperOS labels and boot the same kernel.
- [ ] Add a first-run welcome that states the three authorities and links to Gem, QAZ Academy, and Vera.
  - Exit test: dismissible, keyboard reachable, no network requirement.
- [ ] Replace placeholder launcher icons with a complete icon set at 16/32/48/64/128/256 px.
  - Exit test: no missing-icon boxes in GNOME, Plasma, or Hyprland launchers.

## P2 — app migration and integration

- [ ] Package the StitchReaper payload as a `.deb` instead of copying it into the image.
  - Exit test: `apt install ./stitchreaperos-linux_*.deb` reproduces `/opt/stitchreaperos`; uninstall leaves no stale service.
  - Current: `make payload-deb` builds a reproducible `dist/stitchreaperos-linux_<version>_all.deb` and the tests extract it, compare it with the stage, and run its status command. `make payload-uninstall` removes the package file list from an extracted root and requires zero leftovers. `apt install`/`apt remove` on a clean system remains unrun.
- [x] Audit the payload `.deb` dependencies against the shared image base.
  - Exit test: every `Pre-Depends`/`Depends` entry resolves from the common package lists; an edition-only or unknown package fails.
  - Verified 2026-11-23: `make payload-deps` reports `python3` resolved against 53 shared-base packages; four tests cover the real package, an unknown dependency, an edition-only dependency, and alternatives/qualifiers. Metadata audit only; no install was run.
- [x] Prove payload uninstall leaves no unit, launcher, wrapper, help page, or payload file.
  - Exit test: `make payload-uninstall` extracts the built `.deb`, removes exactly its file list, and requires no matching path to remain.
  - Verified 2026-11-29: `payload uninstall: ok (916 files; payload=861; units=1; launchers=16; wrappers=8; help=29; leftovers=0)`. Source-side package-file removal only; no `apt remove` on a running system.
- [x] Build a signed local apt repository from the payload `.deb`.
  - Exit test: `make apt-repo` produces `Packages`, `Packages.gz`, a SHA-256 `Release`, an armored `Release.gpg` and a binary public key; `apt-get update` against the `file:` source exits 0, while unsigned or tampered metadata is rejected.
  - Verified 2026-11-30: `make apt-repo` reports `apt repo: ok (1 package(s); signed=yes)`. Six tests cover the real signature, isolated `apt-get update`, unsigned rejection, tampered metadata, bad input and public-only key output. Uses an ephemeral local test key; no release key, published archive or package installation is claimed.
- [x] Add a payload size budget that fails the stage above the cap.
  - Exit test: `make payload-budget` fails when any component or the total exceeds `config/payload-budget.json`.
  - Verified 2026-11-23: `make stage-gnome` now ends with `payload budget: ok (32,383,399 bytes of 34,000,000; 861 files; 11 components; largest vera_bishop 15,069,949 / 15,500,000)`. Seven tests cover the real stage, an over-budget component, an unlisted entry, a stale row, a total breach, the CLI and the stage wiring. Measurement only; no image was built.
- [x] Ship an explicit locale, timezone and keyboard default and prove it.
  - Exit test: `make locale-defaults` fails when a declared value is missing, contradicts another carrier, or names a locale codeset, zone or keymap that does not exist.
  - Verified 2026-11-23: `make locale-defaults` reports `locale defaults: ok (en_US.UTF-8; Etc/UTC -> /usr/share/zoneinfo/Etc/UTC; us on pc105; 7 files agree)`. Eight tests cover the real stage, a contradictory `KEYMAP`, a missing `etc/timezone`, an unknown zone, a malformed locale, an ungenerated locale, the CLI exit codes and the stage wiring. Declaration-level proof only: no session was started and the installer's own locale page was not run.
- [x] Document the package removal procedure and prove the gate.
  - Exit test: removing a package passes the same ledger gate; a one-sided edit fails.
  - Verified 2026-11-23: `make package-removal` reports `package removal: ok (96 packages; 9 protected; 87 removable simulations passed; ledger gate re-validated after each)`. Eight tests cover the protected refusal, an unknown package, a complete simulation, the list-only and ledger-only failures, the atomic apply, and the rollback when the gate fails. Recipe-level proof only: no installed-system removal and no ISO rebuild.
- [x] Prove lesson-sample font coverage against the shipped base.
  - Exit test: `make font-coverage` fails when a lesson character has no shipped provider, a provider is missing, a shipped font is unaccounted for, or the locale default drifts.
  - Verified 2026-11-26: `make font-coverage` reports `font coverage: ok (374 lesson files; 88 distinct non-ASCII characters; 10099 occurrences; 5 scripts [greek 499, ipa 17, latin 2160, punctuation 6765, symbols 658]; 2 providers; default locale en_US.UTF-8)`. Nine tests cover the pass path, a missing provider, an uncovered CJK character, locale drift, an unaccounted font, a stale script, overlapping blocks, the CLI exit codes and an untouched-tree hash. Declaration-level proof only: no font binary or glyph was inspected, no package was installed and no ISO or session was run.
- [x] Audit licence declaration coverage for every shared-base package.
  - Exit test: `make licence-audit` fails on an unaccounted or stale package, a blank licence, a category outside the allowed set, a duplicate declaration, a missing evidence path or a malformed record.
  - Verified 2026-11-26: `make licence-audit` reports `licence audit: ok (53 shipped packages; 53 declarations; 2 resolved from in-tree evidence; 0 resolved from image metadata; 51 explicit gaps; categories firmware 1, font 4, metapackage 1, permissive 1, redistribution-sensitive 1, strong-copyleft 1, unresolved 44; 3 own components; 4 review rows)`. Ten tests cover the pass path, each refusal, the CLI exit codes and an untouched-tree hash. Declaration coverage only: no legal compatibility review, no licence text read from an installed package, no install or ISO and no session. Procedure: [`docs/09_LICENCE_AUDIT.md`](docs/09_LICENCE_AUDIT.md).
- [ ] Make `stitchreaperos-host.service` start reliably on GNOME, Plasma, and Hyprland and bind only to loopback.
  - Exit test: `systemctl --user status` is active; a second start does not bind a second port; no external listener.
- [ ] Make the QAZ Academy page work fully offline from the staged file.
  - Exit test: all tabs, search, lesson dialog, progress, and art export work with the network physically disconnected.
  - Current check: `make browser-test` proves the staged `/qaz-academy` route and four tabs render and switch, search and the lesson dialog work, progress survives a reload, and art export downloads the edited card in headless Chromium; this is a browser-host check, not a Linux desktop-session launch.
- [ ] Make Gem open with a clean server state and no workbook frame error.
  - Exit test: calculator, topology, settings, touch/nib/keyboard, and `7+8=15` pass on the installed system.
- [ ] Give Vera a proper desktop surface rather than a terminal-only demo, or explicitly keep the terminal surface.
  - Exit test: launch from the menu, send one prompt, close cleanly; no orphan process.
- [ ] Decide whether the reference HTML shell is the default session or an app on top of GNOME/Plasma/Hyprland.
  - Exit test: recorded decision; the installed system does not have two competing desktops by accident.
- [x] Add a single `/usr/local/bin/stitchreaperos` status command covering host, catalog, Vera, QAZ, and versions.
  - Exit test: one command prints healthy/unhealthy without opening a browser.
  - Verified 2026-11-18 on the staged GNOME payload: `make status` prints `status: healthy`; four tests cover healthy, missing Vera, broken catalog, and a migration-version mismatch.
- [x] Give every launcher a stable `X-StitchReaper-Id` and enforce the launcher contract.
  - Exit test: all nine primary launchers expose the key; a test fails on a missing or duplicate key.
  - Verified 2026-11-23 on the staged GNOME payload: `make launcher-contract` prints 17 launchers and `9 primary surfaces`; four tests cover the staged contract, a missing key, a duplicate id, and the source launchers for all three editions. Menu metadata only: no menu or session was opened.
- [x] Keep upstream app names visible in advanced menus.
  - Exit test: no branded entry shadows or hides an upstream app entry.
  - Verified 2026-11-23: `make menu-policy` scans the common overlay and all three editions, reports 33 branded launchers, 12 native surfaces and 0 upstream app shims, and rejects a shadowing filename, a `Hidden`/`NoDisplay`/`OnlyShowIn`/`NotShowIn` launcher, or an edition-wrong native binary. Menu metadata only; no menu was opened.
- [x] Send no-store/no-cache headers from the local preview server.
  - Exit test: every preview response carries `Cache-Control: no-store`, `Pragma: no-cache` and `Expires: 0`.
  - Verified 2026-11-23 on the staged GNOME payload: `make preview-cache` probes seven responses and reports `cache headers: ok`; two tests cover the clean payload and a deliberately removed header. No browser was opened.
- [x] Bind the preview host to loopback only.
  - Exit test: a non-loopback bind is refused; the default, launcher and user unit use `127.0.0.1`.
  - Verified 2026-11-23 on the staged GNOME payload: `make loopback-only` reports `loopback-only: ok`; two tests cover the clean payload and a deliberately removed bind guard. Binding behaviour only; no claim about other host processes.
- [x] Add a machine-readable `stitchreaperos status --json` with a tool inventory.
  - Exit test: stable parseable JSON from the same checks as the human status; a failing check still emits valid JSON and exits 1.
  - Verified 2026-11-23 on the staged GNOME payload: `make status-json` prints schema 1, six checks, six tool versions and `healthy: true`; four tests cover healthy output, a missing Vera failure, unchanged human output, and wrapper dispatch. Staged payload only; nothing was installed.
- [x] Add a `stitchreaperos doctor` command that explains a broken payload with a fix.
  - Exit test: detects a stopped host, missing catalog and bad config; suggests a fix.
  - Verified 2026-11-23 on the staged GNOME payload: `make doctor` prints `diagnosis: no fault found`; five tests cover healthy, stopped host, missing catalog, malformed migration config, and wrapper status/doctor dispatch.
- [x] Add offline application help pages generated from the existing READMEs.
  - Exit test: every preloaded app has a menu-accessible help entry.
  - Verified 2026-11-18: `scripts/help_pages.py` writes one page per app README, the stage verifies the index, and the Help menu entry calls `stitchreaperos-help`; `test_help_pages` has 4 passing tests, including one per-app menu entry.
- [x] Prove the shared keyboard surface (OS-T-006).
  - Exit test: all 11 user-facing surfaces are visible in the menu and bound to the same accelerator in GNOME, Plasma and Hyprland; a missing, hidden, untracked, unbound or conflicting surface fails the stage.
  - Verified 2026-11-30: `make keyboard-surface` reports 3 editions and 33 accelerators; `test_keyboard_surface` has 14 tests, including the clean tree and one rejection case per failure mode. Hyprland binds, Plasma `X-KDE-Shortcuts`/KGlobalAccel entries and the GNOME dconf keyfile/profile/hook are declaration-level proof only; no keypress or session was run.
- [x] Prove the live-user and installed-autologin boundary (OS-L-016).
  - Exit test: both live boot entries name `stitch`; no installed GDM, SDDM, LightDM or Calamares configuration enables autologin; the Hyprland SDDM autologin component stays live-only; the smoke account stays test-only.
  - Verified 2026-11-30: `make identity-boundary` reports 2 live boot entries, 0 installed autologins, a live-only Hyprland component and a test-only smoke account; `test_identity_boundary` has 16 tests. Source-config inspection only; no ISO, display manager, installer or installed system was run.
- [x] Add an offline documentation bundle covering the Linux docs and app contracts.
  - Exit test: `make docs-bundle` verifies every page and local link and rejects any external URL, script or remote CSS.
  - Verified 2026-11-29: `docs bundle: ok (20 documents, 21 HTML pages, 0 network references)`. The bundle is staged under `usr/share/stitchreaperos/help/docs` and linked from Help. No browser was opened.
- [x] Add a low-RAM minimal-variant proposal without building an image.
  - Exit test: `make minimal-variant` validates every removal against the package ledger, refuses a protected or unknown package, and states that no image exists.
  - Verified 2026-11-29: `minimal variant: ok (GNOME; 2,048 MB RAM target; 8 GB disk; 96 base packages; 6 removed; 90 remaining; 9 protected capabilities retained; 0 added; no image)`. Proposal only; the RAM target is unmeasured.
- [x] Design `stitchreaperos recover` without shipping it.
  - Exit test: `make recovery-design` names what recovery restores and what it does not, and rejects a design that omits a bootloader exclusion, accepts a network input, puts a URL or non-string in a required/optional input, or loses its rollback step.
  - Verified 2026-11-29: `recovery design: ok (3 restored groups; 6 exclusions; 7 flow steps; 5 failure cases; 4 unimplemented items; design only, no command)`. The design is a policy check; no command, backup, restore, rollback transcript or hardware test exists.
- [x] Add a one-time first-run welcome page.
  - Exit test: `make welcome-page` requires local Gem, QAZ Academy and Vera links, a dismiss control, and zero network references.
  - Verified 2026-11-29: `welcome page: ok (3 app links; dismiss control; 0 network references)`. The autostart wrapper opens the page and marks `$XDG_CONFIG_HOME/stitchreaperos/welcome-shown` only after a successful browser or `xdg-open` launch; failed launches leave no marker and the next run retries. Fake-browser and fake-`xdg-open` tests prove the successful no-op second run and both failed-launch retries. No graphical window, click or display-manager run exists.
- [x] Split the shared package lists into reviewable groups.
  - Exit test: `make package-groups` rejects an undeclared file, an empty group, a missing group, an out-of-order manifest, a moved required package and a duplicate package.
  - Verified 2026-11-30: `package groups: ok (9 groups; 53 packages; 20 required anchors; 0 duplicates)`. The nine common lists are live-init, kernel, network, audio, runtime, console-fonts, installer, boot and desktop-portal; the ledger now records 13 groups. Eight tests cover the real split and the rejection paths, including an emptied group and an out-of-order manifest. Source-level only; no package was installed.
- [x] Record every added package with a reason and exit test.
  - Exit test: package ledger complete.
  - Verified 2026-11-18: `config/package-ledger.json` covers all 96 package-list entries in 13 groups; `make package-ledger` and 2 tests validate coverage and reject a missing row.

## P3 — system completeness

- [ ] Test Wi-Fi, Ethernet, audio, suspend/resume, Bluetooth, printers, and common Intel/AMD graphics on real hardware.
  - Exit test: a named hardware matrix with pass/fail and logs.
- [x] Add a hardware report command to collect logs.
  - Exit test: one command produces a shareable bundle.
  - Verified 2026-11-18: `make hardware-report` writes `build/hardware-report.tar.gz`; `test_hardware_report` exercises a fake root with commands disabled, so the test does not depend on this host’s hardware.
- [ ] Add a signed package repository and an update path for the StitchReaper payload.
  - Exit test: one update and one rollback on a clean installed system.
- [ ] Decide on Flatpak or another optional app channel; keep the base image minimal.
  - Exit test: no preinstalled store, no snap dependency, documented install path.
- [ ] Add encrypted-install and LUKS unlock coverage in Calamares.
  - Exit test: encrypted install boots, unlocks, and resumes.
- [ ] Add a recovery/rollback path (snapshot or documented backup) and test it.
  - Exit test: restore a previous state without reinstalling.
- [ ] Test Secure Boot and document the unsigned-image limitation.
  - Exit test: firmware matrix states whether the image boots; no silent claim.
- [ ] Add accessibility checks: Orca, keyboard-only install, high contrast, large text.
  - Exit test: install and first-run are keyboard usable; Orca starts from the live session.

## P4 — release

- [ ] Freeze Debian package versions and record the snapshot date.
  - Exit test: a rebuild uses the same package versions.
- [ ] Produce a reproducible build manifest and signed checksums.
  - Exit test: two builds produce matching payload hashes; ISO hash differences are explained.
  - Manifest side done 2026-11-18: `make payload-manifest` builds twice, rejects differing hashes, and writes `dist/build-manifest.json`; `test_build_manifest` proves the record. Signing remains blocked by the absent release key (OS-L-075).
- [ ] Write release notes and a known-issues page generated from the roadmap status ledger.
  - Exit test: no claim exceeds the evidence in `docs/builds/`.
  - Known-issues side done 2026-11-18; count reconciled 2026-12-04: `make known-issues` generates `docs/known-issues.md` from the 62 blocked/partial rows in the V01.02 item-status table (24 done; the 50 Phase L10 rows carry no state row yet, so the page covers the 86 stated rows); 3 tests ensure no P0 item is hidden. Release notes remain blocked by the absent release (OS-L-076).
- [ ] Tag the Linux track separately from Windows and Android.
  - Exit test: an annotated tag points at this tree; older tracks are untouched.

## Not now

- A custom kernel, init system, compositor, or package manager.
- A combined GNOME + Plasma + Hyprland image. Separate editions keep each session testable and smaller.
- Windows `.exe`, Android APK, or a hybrid multi-OS image.
- Cloud accounts, telemetry, or a store.
