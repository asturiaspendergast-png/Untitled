# StitchReaperOS — Linux track

**Status:** Linux-first build track, started 2026-11-14. The image is a recipe and staged payload, not a tested ISO yet.

This folder separates the Linux operating system from the Windows and Android tracks. It is the canonical installer path for StitchReaperOS: the former root kiosk/bookworm ISO is retired. This track builds a normal, installable Linux desktop, with three editions sharing one base:

| Edition | Session | Installer | Purpose |
| --- | --- | --- | --- |
| `gnome` | GNOME 48 + GDM | Calamares | The default, lower-friction edition |
| `plasma` | KDE Plasma 6.3 + SDDM | Calamares | The configurable edition |
| `hyprland` | Hyprland + SDDM | Calamares | The tiling Wayland edition, from `trixie-backports` |

All three editions are **StitchReaperOS**, not Debian with a wallpaper. The base is Debian 13.7 “trixie” because it is current stable, supports the GNOME and Plasma desktops, and has Hyprland in its official backports. It also already uses Calamares for its official live images. The StitchReaper layer supplies the brand, the minimal package policy, the local app host, and the migrated desktop, Gem, QAZ Academy, Vera, and StitchRIP code.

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
└── docs/                   decision, architecture, app matrix, migration, build, smoke, layers
```

The numbered hierarchy is deliberate: `00_control` is this README/TODO/docs, `10_base` is `config/`, `20_branding` is `branding/`, `30_apps` is `apps/` plus `overlay/`, `40_migration` is `migration/`, and `50_tests` is `tests/`. See [`docs/05_LAYER_MAP.md`](docs/05_LAYER_MAP.md).

## Current verification

Checked in the Cloud workspace on 2026-11-15:

- `make check`: all recipe and staging tests pass, including all three staged editions, the staged host catalog check, HTTP checks for the shell, Gem, QAZ Academy, and Gem API, the staged StitchRIP/Vera entry points, and the smoke runner's fake-QEMU path. The optional QAZ browser tests are part of the same discovery when Playwright is installed; they skip with an explicit reason otherwise.
- `make browser-test`: the staged `/qaz-academy` page rendered, all four navigation tabs worked, search and the lesson dialog ran, progress survived a reload, and art export downloaded the edited card in headless Chromium here. This is a browser-host check only: no ISO was booted and no Linux desktop session was launched.
- Linux CI: pushes/manual runs use Playwright's `--with-deps` setup ([linux.yml](../.github/workflows/linux.yml)) and run the staged QAZ browser check. Pull requests use the pinned Playwright Python container ([linux-pr.yml](../.github/workflows/linux-pr.yml)) with no host package installation and run the full unprivileged Linux test suite, including that browser check. Neither GitHub execution has been observed from this workspace.
- `make stage`: `build/gnome`, `build/plasma`, and `build/hyprland` are generated successfully.
- `scripts/bootstrap-build-host.sh`: shell syntax and package/GRUB assertions are covered by the tests; it has **not** been executed here because this workspace is not a Debian 13 root build host.
- `make smoke-plan`: prints the GNOME/Plasma/Hyprland × BIOS/UEFI matrix without booting.
- `make iso-check`: exits 2 as expected because this workspace has no root, `lb`, `debootstrap`, `mksquashfs`, `xorriso`, `grub-mkrescue`, or `mcopy`.
- No ISO has been built, booted, installed, or run on hardware. `make smoke` has therefore not been run here; see [`docs/06_SMOKE_TEST.md`](docs/06_SMOKE_TEST.md).

## Start here

```bash
cd linux
sudo ./scripts/bootstrap-build-host.sh  # Debian 13 amd64 build host
make check                  # recipe, staging, and optional browser tests
make browser-test           # optional headless QAZ route, tab, and workflow check
make stage                  # stage all editions under linux/build/
make iso-check              # report missing build-host prerequisites
make iso-gnome             # root + live-build: build the GNOME ISO
make iso-plasma            # root + live-build: build the Plasma ISO
make iso-hyprland          # root + live-build: build the Hyprland ISO
make smoke-plan            # print the ISO smoke matrix; no ISO needed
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
- No custom kernel, no forked desktop shell, no reimplementation of GNOME, Plasma, or Hyprland.
- No wholesale removal of upstream apps. The reduction is a package-list policy plus branded launchers; upstream packages stay updatable.
- No claim that an ISO has booted. This workspace has no root, `/dev/kvm`, or live-build toolchain; see the build document.

## Migrated StitchReaper surfaces

The first app slice is intentionally small and runs from the installed payload:

- **StitchRIP** — the real terminal package, launched from a branded launcher.
- **Gem** — the existing calculator/topology page, served by the local shell host.
- **QAZ Academy** — the offline explorer, served from its staged academy file at `/qaz-academy`.
- **Vera Bishop** — the existing Python terminal demo, launched from a branded launcher.
- **Reference shell** — the existing HTML desktop, available as the local host landing page.

See [`docs/03_MIGRATION.md`](docs/03_MIGRATION.md) and [`migration/manifest.json`](migration/manifest.json) for the source paths and exact targets. The todo list is [`TODO.md`](TODO.md).
