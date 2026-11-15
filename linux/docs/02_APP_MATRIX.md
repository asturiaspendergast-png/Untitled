# Preloaded app matrix

The personality comes from **selection, naming, defaults and integration**, not from forking upstream applications. A thin branded layer is maintainable; a copied file manager or text editor is not.

## Included by default

| Menu name | Technical surface | GNOME package / launcher | Plasma package / launcher | Hyprland package / launcher | State |
| --- | --- | --- | --- | --- | --- |
| **StitchReaperOS** | reference HTML shell | `stitchreaperos-open shell` | same | same | staged |
| **StitchRIP** | real terminal | `stitchrip` | same | same | staged |
| **Gem** | calculator + topology | `stitchreaperos-open gem` | same | same | staged |
| **QAZ Academy** | offline explorer | `stitchreaperos-open academy` | same | same | staged |
| **Vera Bishop** | Python terminal surface | `vera-bishop` | same | same | staged |
| **Reaper Files** | files | `nautilus` | `dolphin` | `thunar` | staged |
| **Reaper Notes** | text | `gnome-text-editor` | `kate` | `mousepad` | staged |
| **Reaper Settings** | settings | `gnome-control-center` | `systemsettings` | `gnome-control-center` | staged |
| **Reaper Browser** | web | `chromium` | `chromium` | `chromium` | staged |

`staged` means the source, installed target, desktop entry, and launcher contract are present and covered by staging tests. It does **not** mean the application has been launched in a Linux session. None of these entries has Linux runtime proof yet.

`stitchreaperos-open` is the only shared app launcher. It starts or reuses the loopback host, then opens Chromium in app mode. Native apps are launched directly; there is no wrapper around Nautilus or Dolphin that could drift from the installed version.

## What is deliberately absent

- No LibreOffice, GIMP, games, mail client, calendar, contacts, weather, maps, or media-production suite in the base image.
- No GNOME Software / Discover store. The image is intentionally not a software marketplace; package installation is a separate decision.
- No second browser. Chromium is the single web runtime for the local shell and browsing.
- No custom file manager, terminal emulator, text editor, or settings application. StitchRIP is the exception because it is an existing product surface, not a replacement for the system terminal.

## Personality rules

1. **Straight to the point.** Launchers open a task, not a hub with three steps. The reference shell is one entry; individual apps remain reachable directly.
2. **No duplicate authority.** GNOME, Plasma, and Hyprland own the session; the upstream settings application owns system settings. StitchReaper owns its own apps and local payload.
3. **Offline first.** Gem, QAZ Academy, and the reference shell work from `127.0.0.1`; no account or network is required.
4. **Quiet branding.** Names and launcher descriptions carry the identity. Do not plaster the wallpaper over every app or replace system icons wholesale.
5. **Reduced surface, not reduced capability.** Files, notes, settings and browser are present; the reduction is in what is installed by default, not in hidden functionality.

## Launcher naming

The `.desktop` entries use `Name=Reaper Files`, `Name=Reaper Notes`, `Name=Reaper Settings`, and `Name=Reaper Browser`. The real binary stays visible in `Exec=` for debugging. The generic names and comments describe the task in plain language.

Upstream apps may still appear under their original names in advanced menus. Removing the original entries requires maintaining complete replacement copies and is deferred; it is not worth a broken menu just to hide a duplicate label.

## App acceptance

- Every launcher has a valid `Type=Application`, `Name`, `Exec`, and `Categories`.
- Every launcher is edition-appropriate: no `dolphin` on GNOME, no `nautilus` on Plasma, and no GNOME/Plasma file manager on Hyprland.
- Every StitchReaper launcher points at an executable installed in the image.
- No launcher starts a network service or binds beyond loopback.
- Opening Gem, QAZ Academy, and the shell with the network physically disconnected must still work.
- An app may move from `staged` to `wired` only after it has been launched from a Linux session and that run has been recorded in a build note.

The machine-readable contract is [`../apps/manifest.json`](../apps/manifest.json).
