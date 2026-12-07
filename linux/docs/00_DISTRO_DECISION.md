# Linux base decision

**Decision date:** 2026-11-14  
**Decision:** Build StitchReaperOS Linux on **Debian 13.8 “trixie”** (point pin advanced from 13.7 on 2026-11-26; the Debian 13 base is unchanged), with separate GNOME, KDE Plasma, and Hyprland editions. Use Debian’s **live-build** for the image and **Calamares** for installation. Do not build a combined desktop image.

The former root kiosk/bookworm ISO is retired. It was a Debian 12 cage/Chromium appliance, not the general desktop installer; this live-build/Calamares track is the only OS installer story.

## Why this is the first track

Windows and Android each need a different runtime, signing path, and test device. A hybrid image makes every failure ambiguous. Linux is the only track that can be exercised end to end in the current development environment once a root-capable build host exists: build an ISO, boot it in QEMU, install it to a virtual disk, and boot that disk.

## Candidate review

| Base | Desktop sessions | Installer / live path | Size / bloat risk | Verdict |
| --- | --- | --- | --- | --- |
| **Debian 13.8** | Yes: GNOME 48, Plasma 6.3.6, Hyprland via `trixie-backports` | Official live images already use Calamares; `live-build` is the Debian tool | Minimal package lists keep it controlled; three ISOs avoid carrying every session | **Chosen** |
| Fedora 43 | Yes, separate official editions | Anaconda / livemedia-creator; different toolchain, SELinux policy | Larger default editions; more divergence from this repo’s Debian packaging | Rejected for first track |
| Ubuntu 26.04 LTS | Yes, via flavors | Live installer / snap-centric desktop | Snap and flavor packaging complicate “reduced bloat”; larger base | Rejected |
| openSUSE Tumbleweed / Leap | Yes | Kiwi / Agama; strong but different build system | Heavier default patterns; more build-system work | Rejected |
| Alpine Linux | Not a supported first-class GNOME/Plasma/Hyprland desktop | musl, OpenRC, no Calamares path | Small base but high integration cost; contrary to “fully working” first | Rejected |
| Arch Linux | Yes | archiso; rolling | Fast-moving base and manual integration make repeatable releases harder | Rejected |
| NixOS | Yes | Declarative ISO | Excellent reproducibility, steep packaging work for the existing Python/HTML payload | Not first |

The point is not that Debian is the smallest possible distro. It is the smallest **credible complete desktop OS** for this team right now: all three requested sessions are supported, the installer path is already proven by Debian’s own live images, and the StitchReaper payload is Python/HTML with no native packaging requirements.

## Verified base facts

- Debian 13.8 was released on 2026-11-21 (13.7 was released 2026-09-12). Debian 13 was initially released 2025-08-09 and is supported through 2028-08-09, with LTS through 2030-06-30.  
  Source: <https://www.debian.org/releases/trixie>
- Debian 13 ships GNOME 48 and KDE Plasma 6.3.  
  Source: <https://www.debian.org/News/2025/20250809>
- Hyprland is not in Debian 13 main; Debian publishes it in `trixie-backports`, including its Wayland session and Hyprland portal packages.  
  Sources: <https://packages.debian.org/trixie-backports/hyprland>, <https://wiki.hypr.land/Getting-Started/Installation/>
- Debian’s live install images are available in GNOME and KDE flavors and use Calamares.  
  Source: <https://www.debian.org/CD/live/index>
- Debian 13 has `calamares` 3.3.14 and `calamares-settings-debian` 13.0.13. The settings package is explicitly intended as a base for derivatives.  
  Sources: <https://packages.debian.org/trixie/calamares>, <https://packages.debian.org/trixie/calamares-settings-debian>
- `live-build` supports `--bootloaders "grub-efi grub-pc"`, `--binary-images iso-hybrid`, `--debian-installer none`, package lists, `includes.chroot`, and hooks.  
  Source: <https://manpages.debian.org/trixie/live-build/lb_config.1.en.html>
- Calamares separates distribution configuration from the installer and expects branding in `/etc/calamares/branding/<name>`.  
  Source: <https://calamares.euroquis.nl/docs/deploy-configuration>

## Edition shape

```text
Debian 13.8 base
├── GNOME edition: GDM + GNOME Shell 48 + minimal GNOME apps
├── Plasma edition: SDDM + Plasma 6.3 + kde-plasma-desktop
└── Hyprland edition: SDDM + Hyprland + Waybar/Wofi/Kitty from trixie-backports
        shared: StitchReaper payload, branding, installer, network, audio
```

There is no combined image. A user who wants more than one session can install the extra packages later, but each shipped image stays focused and testable. This is the reduced-bloat rule applied at the edition level, not just the package level.

The Hyprland edition is the only one that enables Debian backports. `config/auto/config` adds `--backports true` only when `config/edition` is `hyprland`, so the GNOME and Plasma builds keep their stable-only package sources.

## “Small” policy

Small means **small package lists and no duplicate stacks**, not a micro-distro:

- GNOME edition uses explicit core packages, not `gnome` or `task-gnome-desktop`, so Maps, Weather, Contacts, Calendar, games, and the full app set are not pulled in by default.
- Plasma edition uses `kde-plasma-desktop` (the minimal Plasma desktop metapackage), not `kde-standard`, `kde-full`, or `task-kde-desktop`. LibreOffice, GIMP, and the KDE application bundle are not default installs. Debian 13 has no separate `plasma-workspace-wayland` package; Plasma 6.3’s Wayland session is provided by `plasma-workspace`.
- Hyprland edition uses `hyprland`, `hyprpolkitagent` and `xdg-desktop-portal-hyprland` from `trixie-backports`, plus a stable Wayland shell (`waybar`, `wofi`, `kitty`, `swaybg`, `mako-notifier`) from trixie; it does not pull a second full desktop.
- One browser: Chromium. No Firefox/Chromium duplication, no Snap, no Flatpak store.
- `git` is a deliberate base exception: QAZ Programming L3 (`PROG-L3-03`, Git and Collaboration) requires commit, branch, merge, and `git log` exercises, and StitchRIP documents `git` as a host-shell command. Removing it would leave shipped lessons and terminal documentation with a command that does not exist.
- No office suite, games, media-production suite, or cloud account in the base.
- The StitchReaper payload is one local read-only tree at `/opt/stitchreaperos`; it is not a second package manager.

## Installer decision

Use **Calamares**, not Debian Installer, for the live install:

- Debian’s own live images already use Calamares, so the path is supported.
- `calamares-settings-debian` provides the Debian-specific install sequence and EFI support.
- StitchReaperOS overrides only the branding component and leaves the Debian module sequence intact. This avoids a hand-maintained installer sequence that would drift from Debian.
- The live-build configuration uses `--debian-installer none`; Calamares is installed as a package, not as a second installer image.

The installer is not claimed to work until it has been run on a blank virtual disk and the installed system has booted.

## Explicit limits

- This workspace cannot run `lb build`: it has no root and no `live-build`/`debootstrap` toolchain. The Hyprland squashfs was built in a Debian 13.8 KVM guest and the ISO was reassembled here with a host-side `xorriso` from `.tools/iso-root`; QEMU 8.2.2 and OVMF from `.tools/qemu-root` booted it under BIOS. No install, session or hardware result is claimed, and the recipe is stageable and testable.
- No Secure Boot signing, no release signing key or published signed repository, no automatic updates, and no hardware certification yet. A local test-key repository exists and is checked by `make apt-repo` (OS-T-017); it is not a release archive.
- GNOME, Plasma, and Hyprland theming is intentionally light-touch. A broken custom login theme is worse than a clean upstream theme with a StitchReaper background and logo; custom greeter work is a P1 task with its own exit test.
