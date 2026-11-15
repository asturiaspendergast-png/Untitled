# ISO smoke test

`linux/scripts/smoke_iso.py` is the repeatable QEMU matrix for a built Linux ISO. It is an implementation of the P0 exit tests in [`../TODO.md`](../TODO.md); it is not a replacement for hardware testing.

## Matrix

Every requested combination runs three phases in order:

```text
edition: gnome | plasma | hyprland
firmware: bios | uefi

live ISO boot
  → live.png + Linux live-boot serial log
offline Calamares install
  → install-ok serial marker + smoke-install.log in the guest
installed disk boot
  → firstboot-ok serial marker + firstboot.png
```

A cell is `ok` only when all three phases pass. A missing image, QEMU, or OVMF pair is `BLOCKED` and exits 2; it is not reported as a pass.

## Commands

```bash
cd linux

make smoke-plan                 # print the 3 × 2 matrix; needs no ISO
make smoke                      # run all editions and both firmwares
python3 scripts/smoke_iso.py --edition gnome --firmware bios
python3 scripts/smoke_iso.py --edition plasma --firmware uefi --no-kvm
python3 scripts/smoke_iso.py --edition hyprland --firmware bios
```

Useful options:

- `--iso-dir DIR` — where the built `stitchreaperos-linux-<edition>-<version>-amd64.iso` files live (default `dist/`).
- `--out DIR` — evidence directory (default `build/smoke/`).
- `--qemu PATH`, `--ovmf-code PATH`, `--ovmf-vars PATH` — explicit host binaries and firmware; useful on non-Debian hosts.
- `--timeout`, `--install-timeout`, `--firstboot-timeout` — phase boundaries; TCG boots need more time than KVM.
- `--dry-run` — validate the image/firmware inputs and print every QEMU command without booting.
- `--plan` — print the matrix without validating images or tools.
- `--no-kvm` — force TCG even when `/dev/kvm` is readable.

The runner uses KVM only when `/dev/kvm` is readable and writable; otherwise it uses TCG. No network device is attached (`-nic none`), so the install phase is offline by construction.

## Why the guest has a smoke hook

The live/installed image carries a small QEMU-only hook. The runner sets an fw_cfg item only in QEMU; on real hardware and on a normal installed boot the item is absent.

- `stitchreaperos-smoke.service` has `ConditionPathExists=/sys/firmware/qemu_fw_cfg/by_name/opt/stitchreaperos/smoke/raw`; for an install it writes a user-readable `/run/stitchreaperos-smoke/mode` request. For a first boot it waits for a `stitchsmoke` logind session, then emits `firstboot-ok`.
- `/etc/xdg/autostart/stitchreaperos-smoke.desktop` starts `smoke-install-ui` in the live desktop only when the install request exists.
- `smoke-install-ui` runs `/usr/local/lib/stitchreaperos/smoke-install` through passwordless `sudo` (falling back to `pkexec`) so Calamares inherits the live display and keyboard focus.
- `smoke-install` copies the Debian Calamares configuration to `/run`, applies the test-only partition/user presets, runs Calamares with the Debian install sequence, verifies the target contains `ID=stitchreaperos`, emits `install-ok`, and powers off.

```ini
# installed-system service
ConditionPathExists=/sys/firmware/qemu_fw_cfg/by_name/opt/stitchreaperos/smoke/raw
ExecStart=/usr/local/lib/stitchreaperos/smoke-install --service
```

The test configuration is deliberately narrow: one blank virtio disk, erase-disk GPT/msdos selected by Calamares from the booted firmware, no swap, no LUKS/LVM, and a disposable `stitchsmoke` account with an empty password (explicitly allowed in the test preset) and autologin. It is not a production install policy.

For the Hyprland cell, the live image also carries `lib/live/config/0086-hyprland-sddm`; Debian’s stock SDDM live-config component has no Hyprland mapping. The component writes `Session=hyprland.desktop` for the live `stitch` account only and is inert on the installed disk.

Debian 13 ships Calamares 3.3.14. The runner sends `Return` to the live-session Calamares window every few seconds; the preseeded pages are already valid, so this advances the normal Debian sequence without choosing anything destructive. The test config deliberately keeps Debian's module sequence rather than adding version-specific unattended keys.

## Evidence and triage

Each cell writes:

```text
build/smoke/<edition>/<firmware>/
├── disk.raw
├── ovmf-vars.fd              # UEFI only
├── live/
│   ├── live.png
│   ├── qemu.log
│   └── serial.log
├── install/
│   ├── qemu.log
│   └── serial.log
└── firstboot/
    ├── firstboot.png
    ├── qemu.log
    └── serial.log
build/smoke/smoke.json
```

If a phase fails, the serial log and QEMU log are kept. Start with:

```bash
tail -n 80 build/smoke/<edition>/<firmware>/install/serial.log
tail -n 80 build/smoke/<edition>/<firmware>/install/qemu.log
```

A timeout before `install-start` usually means the fw_cfg service or the live autostart did not run; a failure after `install-start` is Calamares and should be diagnosed from the guest's `/var/log/stitchreaperos-smoke.log` (captured inside `disk.raw`). A `firstboot-fail no-session` marker means the installed desktop never logged in; a missing first-boot marker can mean the installed GRUB entry did not boot or the test service was not installed in the target.

## What this proves — and does not

It proves, when actually run on a capable host:

- the ISO boots through GRUB on BIOS and UEFI QEMU;
- the live session paints the StitchReaperOS desktop;
- Calamares completes an install with networking unavailable;
- the installed disk boots and the first-boot hook runs;
- the installed desktop paints a branded frame.

It does **not** prove physical hardware compatibility, Secure Boot, audio, Wi-Fi, suspend/resume, installer keyboard accessibility, or app launch behaviour beyond the desktop frame. Those remain in the hardware and P1/P3 queues.

## Current status

The runner, fw_cfg hook, test presets, fake-QEMU coverage, and plan are prepared in this tree. **No real ISO has been built, booted, installed, or first-booted in this Cloud workspace**: the image and QEMU/OVMF prerequisites are not present here. Do not mark the TODO smoke items complete until a real run produces `smoke.json` with `"status": "ok"` and the screenshots/logs are reviewable.
