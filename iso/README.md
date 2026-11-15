# Kiosk ISO recipe

Everything the image needs that is not generated: systemd units, the auto-login
PAM service, image branding and the GRUB menu. The builder is
`scripts/build_iso.py`; the decision and full design are in
`docs/STITCHREAPEROS_ISO.md`.

```
iso/
  grub.cfg                      menu: kiosk, debug console, rescue shell
  overlay/                      copied into the live root filesystem
    etc/os-release              StitchReaperOS 0.1.0 (ID_LIKE=debian)
    etc/hostname, etc/hosts, etc/issue
    etc/pam.d/cage              auto-login, no password
    etc/systemd/system/stitchreaperos-host.service    loopback host, 127.0.0.1:8788
    etc/systemd/system/stitchreaperos-kiosk.service   cage + Chromium on tty1
  tests/test_iso_recipe.py      units, payload, installed server, preflight
  tests/test_smoke_iso.py       PPM/PNG conversion, palette, fake-QEMU boot
```

## Commands

```bash
python3 scripts/build_iso.py check      # prerequisites, exits 2 when blocked
python3 scripts/build_iso.py payload    # stage build/iso/payload, no root needed
python3 scripts/build_iso.py iso        # debootstrap + squashfs + grub-mkrescue
python3 scripts/build_iso.py verify     # inspect an existing dist/*.iso
python3 scripts/smoke_iso.py           # headless QEMU boot + screenshot

make iso-check iso-payload iso-test iso iso-smoke
```

`payload` is the part that runs anywhere: it copies the reference desktop, the
Drive art, the catalogue and VERA version files into an installed layout, then
runs that installed host's own `--check`. `iso` is the root-only part.

`smoke_iso.py` boots a built image with `-display none`, talks to the QEMU
monitor over QMP, and saves `build/smoke/desktop.png` once the frame contains the
StitchReaperOS palette. It needs `qemu-system-x86_64`; KVM is used when readable.

CI: `.github/workflows/kiosk-iso.yml` builds, verifies and smoke-tests on
`workflow_dispatch` or matching pushes, and uploads the screenshot as an
artifact. It never runs on `pull_request`, because it executes repo scripts as
root. The recipe tests also run unprivileged via `make iso-test` in
`.github/workflows/iso-tests.yml`, which is pull-request-only and path-filtered
to the image inputs.

## Build host

Debian or Ubuntu with root and:

```bash
sudo apt-get install -y debootstrap debian-archive-keyring squashfs-tools \
    xorriso grub-pc-bin grub-efi-amd64-bin mtools
```

The image itself is Debian 12 (bookworm) amd64, booted with `live-boot` from a
read-only squashfs. Nothing here was built into an ISO on the chat machine:
it has no root and none of those tools.
