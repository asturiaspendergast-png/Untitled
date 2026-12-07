# Native app layer

These are upstream Debian applications with branded launchers, not forks:

| Surface | GNOME |
| --- | --- |
| Reaper Files | `nautilus` |
| Reaper Notes | `gnome-text-editor` |
| Reaper Settings | `gnome-control-center` |
| Reaper Browser | `chromium` |

The launchers live under `config/editions/gnome/overlay/usr/share/applications/`. The binary stays in `Exec=` so failures are diagnosable.

The base image intentionally omits office suites, games, mail, calendar, contacts, weather, maps, stores, and a second browser. Reducing the default surface is the point; hiding installed upstream entries is not worth maintaining full replacement desktop files.
