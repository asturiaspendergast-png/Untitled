# StitchReaperOS Linux todo

This is the Linux-only queue. It is ordered by dependency, not by date. A task is done only when its exit test is true on a clean machine.

## Current verification (2026-11-15, Cloud workspace)

- [x] `make check`: all recipe, staging, staged HTTP, terminal-entry, and fake-QEMU smoke tests pass. The optional QAZ browser tests are included when Playwright is installed and skip with an explicit reason otherwise.
- [x] `make browser-test`: the staged `/qaz-academy` route and all four tabs render and switch, search filters the curriculum, the lesson dialog opens and closes, progress persists across a reload, and art export downloads the edited card in headless Chromium. This is a browser-host check, not an ISO boot or Linux desktop-session launch.
- [x] Linux CI: `linux.yml` runs the staged QAZ browser check on pushes/manual runs with `--with-deps`; `linux-pr.yml` runs the full unprivileged Linux suite for relevant pull requests in the pinned Playwright Python container, without host package installation. Neither GitHub execution has been observed from this workspace.
- [x] `make stage`: all three editions stage; each staged host returns `catalog.available`.
- [x] `scripts/bootstrap-build-host.sh`: shell syntax and package/GRUB assertions are covered by tests; not executed here because this workspace is not a Debian 13 root build host.
- [x] `make smoke-plan`: prints the GNOME/Plasma/Hyprland × BIOS/UEFI matrix without booting.
- [x] `make iso-check`: exits 2 as expected; `lb`, `debootstrap`, `mksquashfs`, `xorriso`, `grub-mkrescue`, `mcopy`, and root are absent.
- [ ] Real ISO smoke run (`make smoke`): BIOS/UEFI boot, offline Calamares install, and first boot are **not run**. The runner and test-only QEMU hook are prepared; see `docs/06_SMOKE_TEST.md`.
- [ ] Display-manager login, app launch, and hardware checks: **not run**.

## Done in the recipe

- [x] Choose Debian 13.7 “trixie” as the base; record why and the alternatives in `docs/00_DISTRO_DECISION.md`.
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

- [ ] Bootstrap a root-capable Debian 13 amd64 machine with `sudo ./scripts/bootstrap-build-host.sh`; it installs the exact ISO prerequisites and checks both GRUB module directories.
  - Exit test: the bootstrap prints `/usr/lib/grub/i386-pc` and `/usr/lib/grub/x86_64-efi`, then `make iso-check` exits 0, not 2.
- [ ] Build the GNOME ISO with `make iso-gnome`.
  - Exit test: `linux/dist/stitchreaperos-linux-gnome-0.1.0-amd64.iso` and `.sha256` exist.
- [ ] Build the Plasma ISO with `make iso-plasma`.
- [ ] Build the Hyprland ISO with `make iso-hyprland`; this is the only edition that enables `trixie-backports`.
  - Exit test: all three editions have separate images and volume labels.
- [ ] Boot all three images in QEMU with UEFI and BIOS firmware, with software rendering.
  - Exit test: GRUB → Plymouth → display manager → live desktop; no missing library dialog.
- [ ] Run Calamares from the live desktop and install to a blank virtual disk with networking disabled.
  - Exit test: partitioned disk, GRUB installed for the booted firmware, first boot reaches the same desktop; no leftover live user assumptions and no network fetch for the bootloader.
- [ ] Verify the first boot of the installed system with networking disabled.
  - Exit test: settings, terminal, file manager, browser, Gem, QAZ Academy, and StitchRIP open without a network.
- [ ] Record the ISO size, build time, and SHA-256 in a dated build note.
  - Exit test: `docs/builds/YYYY-MM-DD.md` exists with the exact image hashes.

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
- [ ] Add a single `/usr/local/bin/stitchreaperos` status command covering host, catalog, Vera, QAZ, and versions.
  - Exit test: one command prints healthy/unhealthy without opening a browser.
- [ ] Add offline application help pages generated from the existing READMEs.
  - Exit test: every preloaded app has a menu-accessible help entry.

## P3 — system completeness

- [ ] Test Wi-Fi, Ethernet, audio, suspend/resume, Bluetooth, printers, and common Intel/AMD graphics on real hardware.
  - Exit test: a named hardware matrix with pass/fail and logs.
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
- [ ] Write release notes and a known-issues page generated from this TODO.
  - Exit test: no claim exceeds the evidence in `docs/builds/`.
- [ ] Tag the Linux track separately from Windows and Android.
  - Exit test: an annotated tag points at this tree; older tracks are untouched.

## Not now

- A custom kernel, init system, compositor, or package manager.
- A combined GNOME + Plasma + Hyprland image. Separate editions keep each session testable and smaller.
- Windows `.exe`, Android APK, or a hybrid multi-OS image.
- Cloud accounts, telemetry, or a store.
