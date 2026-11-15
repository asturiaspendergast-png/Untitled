# Build and test

## Host requirements

Build on a **Debian 13 (trixie) root-capable host**, VM, or privileged container. live-build expects the build host’s bootloader tools to match the target distribution; do not build trixie images from an unrelated distro.

From `linux/`, run:

```bash
sudo ./scripts/bootstrap-build-host.sh
```

The script refuses non-Debian or non-trixie hosts, refuses non-amd64 hosts, installs the exact ISO build package set, checks the required commands, verifies both GRUB module directories (`/usr/lib/grub/i386-pc` and `/usr/lib/grub/x86_64-efi`) and their module artifacts, then prints the first valid build command. It installs `grub-common`, `grub-pc-bin`, `grub-efi-amd64-bin`, `mtools`, `live-build`, `debootstrap`, `debian-archive-keyring`, `squashfs-tools`, `xorriso`, `make`, and `python3`; it deliberately does **not** install QEMU/OVMF, which are only needed for `make smoke`.

Manual equivalent:

```bash
sudo apt-get update
sudo apt-get install -y --no-install-recommends \
  live-build debootstrap debian-archive-keyring \
  squashfs-tools xorriso grub-common grub-pc-bin grub-efi-amd64-bin mtools \
  make python3
```

For the smoke runner, also install `qemu-system-x86` and `ovmf`; `make smoke-plan` does not need them. Optional: `qemu-utils`, `shellcheck`, `actionlint`.

The **Hyprland edition** is the only edition that enables `trixie-backports`; `config/auto/config` adds `--backports true` when `config/edition` is `hyprland`. The build host needs network access to Debian’s backports archive, and the package lists must resolve there rather than being copied from a newer Debian suite. A future build note should record the exact `hyprland` version selected from backports.

The current Cloud workspace is **not** a build host: it has no root, no live-build/debootstrap/xorriso toolchain, and no readable `/dev/kvm`. Staging and recipe tests run here; ISO building does not.

## Commands

```bash
cd linux

make check                 # recipe + staging tests, no root
make browser-test          # headless QAZ route, tab, and workflow check
make stage                 # stage all editions under build/
make stage-gnome
make stage-plasma
make stage-hyprland
make iso-check             # exit 0 only when root + tools are present; exit 2 otherwise
make iso-gnome             # build GNOME live/install ISO
make iso-plasma            # build Plasma live/install ISO
make iso-hyprland          # build Hyprland live/install ISO
make smoke-plan            # print the ISO smoke matrix; no ISO needed
make smoke                 # BIOS/UEFI boot -> offline Calamares -> first boot
make verify                # inspect dist images and .sha256 sidecars
```

`make smoke` exits 2 when an ISO, QEMU, or OVMF is missing. Use `make smoke-plan` to see the matrix without those inputs. The full evidence contract is in [`06_SMOKE_TEST.md`](06_SMOKE_TEST.md).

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

[`.github/workflows/linux.yml`](../../.github/workflows/linux.yml) runs `make browser-test` on relevant pushes and manual dispatches after installing `requirements-browser.txt` and Chromium with `--with-deps`.

[`.github/workflows/linux-pr.yml`](../../.github/workflows/linux-pr.yml) runs the full unprivileged Linux test suite, including the staged QAZ browser check, for pull requests that change the Linux recipe or migrated payload. It uses the pinned Playwright Python container, which already contains Chromium and its system libraries, and installs only the Python package. It therefore avoids privileged host package installation. Neither workflow has been observed running on GitHub from this workspace.

## What `make check` proves

- The Linux source tree exists and has a parseable version.
- `/etc/os-release` identity is StitchReaperOS, not Debian.
- Package lists are syntactically valid, non-empty, and free of obvious duplicates.
- Every migration source exists and every installed target is inside `/opt/stitchreaperos`.
- Every app launcher parses and has the required desktop-entry keys.
- Edition launchers use the correct file manager/editor/settings binary.
- Branding files, Calamares descriptor, Plymouth files, service unit, and wrappers exist.
- All three editions stage into separate temporary trees.
- The staged host runs its own `--check` from the staged layout and sees the catalog.
- The staged host serves `/api/state`, `/api/gem`, the reference shell, Gem, and QAZ Academy over HTTP; server paths outside the allowed roots return 404.
- When Playwright and Chromium are installed, headless Chromium loads `/qaz-academy` from a disposable stage and exercises all four navigation tabs, search, the lesson dialog, progress persistence across a reload, and art export. This is separate from ISO/session verification; see “Staged QAZ browser check” above.
- The staged StitchRIP and Vera modules both import and print usage from the installed payload layout.
- Shell hooks and wrappers pass `sh -n`; Python scripts compile.
- No staged path escapes the payload root.

`make check` does **not** prove that the ISO boots, that Calamares installs, that a display manager starts, that the kernel has drivers for a given machine, or that the apps render correctly in a real session. The smoke runner is the next step, but it is only evidence when it is actually run on a host with the image, QEMU, and OVMF.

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
- The ISO build is blocked by missing privileges and tools; `make iso-check` is expected to exit 2 here.
- No boot, installer, display-manager, or hardware test has been run.
- The images are unsigned and have no Secure Boot support yet.
