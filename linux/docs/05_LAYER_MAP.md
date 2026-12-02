# Linux hierarchy map

The old 20-layer `StitchReaperguildOS` scaffold is a Drive target, not a built tree. For Linux, use numbered **working** layers. A layer exists only when it has content and a test or exit condition.

| Layer | Folder | Purpose | Current state |
| --- | --- | --- | --- |
| `00_control` | `README.md`, `TODO.md`, `docs/` | scope, decisions, migration and acceptance tests | populated |
| `10_base` | `config/` | Debian live-build base, package policy, hooks | populated |
| `20_branding` | `branding/`, `overlay/` | identity, installer, boot, session defaults | populated |
| `30_apps` | `apps/`, `overlay/usr/share/applications` | app contracts, launchers, local host | first slice populated |
| `40_migration` | `migration/` | source-to-target mapping for existing code | populated |
| `50_tests` | `tests/` | unprivileged recipe/staging checks | populated |
| `60_build` | `build/`, `dist/` | generated live-build trees and images | ignored output |

## Rules

1. Do not create a layer for a concept with no files, no owner and no test.
2. The generated live-build tree is disposable; never hand-edit `build/`.
3. Branding assets are source; staging copies them. Do not make `/etc` edits directly in the live root.
4. Every migrated app has one source path and one installed target in `migration/manifest.json`.
5. A layer is not “done” because its folders exist. Use the exit tests in `TODO.md`.

## Mapping to the old 20-layer intent

| Old intent | Linux expression |
| --- | --- |
| control and identity | `README.md`, `docs/00_DISTRO_DECISION.md`, `/etc/os-release` |
| kernel and base | Debian 13.8 kernel, the numbered `config/common/package-lists/*.list.chroot` groups |
| desktop | GNOME/Plasma/Hyprland edition lists |
| branding | `branding/`, `overlay/` |
| apps | `apps/`, `overlay/usr/share/applications` |
| Vera / QAZ / Gem | `migration/manifest.json` and `/opt/stitchreaperos` |
| tests | `tests/` |
| legacy archive | the retired root kiosk/bookworm ISO has been removed; this is the only installer path |
