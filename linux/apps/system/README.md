# Native app layer

These are upstream Debian applications with branded launchers, not forks:

| Surface | GNOME | Plasma | Hyprland |
| --- | --- | --- | --- |
| Reaper Files | `nautilus` | `dolphin` | `thunar` |
| Reaper Notes | `gnome-text-editor` | `kate` | `mousepad` |
| Reaper Settings | `gnome-control-center` | `systemsettings` | `gnome-control-center` |
| Reaper Browser | `chromium` | `chromium` | `chromium` |

The launchers are edition-specific and live under `config/editions/<edition>/overlay/usr/share/applications/`. The binary stays in `Exec=` so failures are diagnosable.

The base image intentionally omits office suites, games, mail, calendar, contacts, weather, maps, stores, and a second browser. Reducing the default surface is the point; hiding installed upstream entries is not worth maintaining full replacement desktop files.
