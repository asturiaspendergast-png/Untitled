# 10 — Minimal variant proposal (OS-T-027)

**Status:** proposal only. No image, session, installer, or hardware measurement
exists for this variant. The three current editions and their package lists are
unchanged.

## Target

| Property | Proposal | Status |
|---|---|---|
| Edition | GNOME only | design |
| RAM | 2 GB | **untested target** |
| Disk | 8 GB | design |
| Firmware | BIOS and UEFI | design |
| Architecture | amd64 | inherited |

The 2 GB figure is deliberately a target, not a claim. The existing 4 GB VM
checks in the backlog remain the first measurement point; if the desktop is not
usable there, the variant does not get a lower number.

## Package selection

The proposal starts from the same 96-package ledger and removes six optional
packages. It adds nothing.

| Removed | Why |
|---|---|
| `gnome-backgrounds` | The StitchReaper wallpaper is packaged separately; upstream backgrounds are not needed. |
| `gnome-disk-utility` | Disk formatting and benchmarking are not required for the desktop or the nine surfaces. |
| `gnome-system-monitor` | `stitchreaperos status` and `doctor` are the supported diagnostics. |
| `loupe` | Image viewing is not a primary surface; the browser can open local images. |
| `plymouth-themes` | The StitchReaper Plymouth theme is in the overlay; only generic themes are dropped. |
| `sddm` | GNOME uses GDM; SDDM belongs to the Plasma and Hyprland editions. |

Every protected capability is retained: `python3`, `chromium`, `xdg-utils`,
`systemd`, `locales`, `calamares`, `calamares-settings-debian`, `grub-pc-bin`
and `grub-efi-amd64-bin`. The nine primary surfaces, the offline help pages and
the offline documentation bundle are unchanged.

## What this is not

- Not a fourth edition or a new image recipe.
- Not a custom kernel, compositor, package manager, browser, store or fork.
- Not a removal of the installer, firmware, recovery path or offline docs.
- Not proof that GNOME runs in 2 GB; no VM or hardware was measured.

## Gate before any build

1. Build the normal GNOME ISO first; this proposal does not bypass G-L1.
2. Measure idle and working-set memory on 4 GB, then 2 GB, and record the
   numbers in a dated build note.
3. Confirm all nine surfaces and the docs bundle open offline.
4. Confirm the installer still completes on blank BIOS and UEFI disks.
5. Only then apply the six removals to a test branch; do not edit the current
   package lists from this proposal.

## Check

`make minimal-variant` validates `config/minimal-variant.json` against the
package ledger and the protected-capability record. It reports 96 base
packages, 6 removed, 90 remaining, 9 protected capabilities retained, 0 added
and no image.
