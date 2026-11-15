# StitchRIP

- **Source:** `stitchreaperos/`
- **Installed:** `/opt/stitchreaperos/stitchreaperos/`
- **Launcher:** `/usr/local/bin/stitchrip`
- **Desktop entry:** `stitchreaperos-terminal.desktop`
- **Runtime:** Python 3 standard library; no network, no extra packages.

The launcher sets `PYTHONPATH` to the installed payload and runs the real terminal package. It does not repackage or fork the terminal. `Terminal=true` is intentional: StitchRIP is a terminal application, not a fake window inside the shell.

Acceptance: launch from the menu and type `ver`, `status`, `qaz`, and `vera`; `exit` must leave no orphan process.
