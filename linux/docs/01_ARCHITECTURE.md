# Linux architecture

## Build layers

```text
linux/
├── config/common/          live-build base: packages, hooks, shared overlay
├── config/editions/        GNOME, Plasma, or Hyprland package list + edition overlay
├── branding/               identity, Calamares, Plymouth, images
├── overlay/                files copied into the live/installed root
├── migration/manifest.json source → /opt/stitchreaperos mapping
├── apps/manifest.json      app contracts and launcher ownership
└── scripts/                stage → build → verify
```

`stage.py` builds a disposable live-build tree per edition under `linux/build/<edition>/`:

```text
build/gnome/
├── auto/config                     generated from config/auto/config
└── config/
    ├── package-lists/              common + GNOME lists only
    ├── hooks/live/                 brand, app, session hooks
    └── includes.chroot/            overlay + branding + staged payload
        ├── etc/…
        ├── usr/…
        └── opt/stitchreaperos/…
```

The source tree stays small and reviewable; the generated tree is ignored.

## Boot and install path

```text
firmware (BIOS or UEFI)
  └─ GRUB (live-build hybrid image)
      └─ Linux kernel + live-boot initramfs
          └─ squashfs root + writable tmpfs overlay
              ├─ Plymouth branded boot
              └─ display manager
                  ├─ GNOME edition: GDM → GNOME Shell
                  ├─ Plasma edition: SDDM → Plasma
                  └─ Hyprland edition: SDDM → Hyprland
                      └─ Calamares available from the menu
                          └─ install to disk
                              └─ first boot of the installed system
```

The live user is `stitch` (set by the live boot parameters). The installed account is created by Calamares; the live account is not copied into the installed system. Live autologin is provided by `live-config`, not by a hardcoded installed-system autologin. Debian’s stock SDDM component only knows the Plasma and LXQt sessions, so the Hyprland edition adds a live-only `lib/live/config/0086-hyprland-sddm` component that selects `hyprland.desktop`. It runs only under `live-config`; the installed system gets no autologin from it. `make identity-boundary` enforces this source boundary: both live boot entries must name `stitch`, installed GDM/SDDM/LightDM/Calamares autologin declarations are rejected, and the live-only Hyprland component cannot be copied into an installed path. The disposable smoke account remains test-only.

## Session and app model

The desktop session is GNOME, Plasma, or Hyprland. GNOME and Plasma use their upstream shells; Hyprland uses the upstream tiling Wayland compositor. StitchReaperOS is a set of applications and a local host on top of that session, not a replacement compositor.

```text
GNOME / Plasma / Hyprland
  └─ StitchReaper launcher (stitchreaperos-open)
      ├─ local host on 127.0.0.1:8788
      │   ├─ reference shell (desktop/index.html)
      │   ├─ Gem (desktop/gem.html)
      │   ├─ QAZ Academy (/qaz-academy)
      │   └─ /api/state and /api/gem
      ├─ StitchRIP terminal (Python package)
      └─ Vera Bishop terminal surface (Python package)
```

The host is read-only. It serves only the staged payload, never arbitrary filesystem paths, and binds to loopback. A user systemd unit starts it at login; `stitchreaperos-open` also has a bounded fallback if the service is not up yet.

## Why the QAZ Academy page is served directly

`qaz_academy/site/index.html` is a 3.9 MB self-contained offline explorer: curriculum, search, lesson dialog, progress and art export are embedded. The host serves it at `/qaz-academy` from the staged academy tree; it is not duplicated into `desktop/`. The catalog and Python package are still staged for `/api/state`, the CLI and future integration.

## Identity and data locations

| Surface | Location | Installed by |
| --- | --- | --- |
| OS identity | `/etc/os-release`, `/etc/lsb-release`, `/etc/issue` | overlay |
| Brand images | `/usr/share/backgrounds/stitchreaperos/` | overlay |
| Installer branding | `/etc/calamares/branding/stitchreaperos/` | overlay |
| Plymouth | `/usr/share/plymouth/themes/stitchreaperos/` | overlay |
| StitchReaper payload | `/opt/stitchreaperos/` | migration stage |
| Local host | `/usr/lib/systemd/user/stitchreaperos-host.service` | overlay |
| App launchers | `/usr/share/applications/stitchreaperos-*.desktop` | overlay |
| Session defaults | `/etc/skel/`, `/etc/dconf/`, GDM greeter config, Hyprland/Waybar config | overlay |
| Build products | `linux/build/`, `linux/dist/` | scripts, ignored |

## Authority boundaries

- Debian owns the kernel, package versions, display manager implementation and security updates.
- The StitchReaper layer owns branding, package selection, app launchers, the local host and the migrated payload.
- The installer is Calamares; StitchReaperOS does not fork its module sequence. It does ship a narrow offline-safe `calamares-bootloader-config` helper so the preinstalled GRUB module packages can be used without the conflicting metapackages.
- The reference HTML shell is an app. It does not own the login session, networking, or package management.
- Vera and QAZ keep their existing state boundaries. The Linux image does not add a second memory store.

## Failure policy

- If the host fails, desktop apps that use it show a connection failure; the terminal and native apps still run.
- If the local host is already running, the launcher reuses it; it does not start a second port.
- If a display-manager theme is not proven, use the upstream theme with branded wallpaper/logo. Do not ship a login screen that can lock the user out.
- If Calamares cannot install, the live session remains usable; the failure must be recorded rather than hidden.
