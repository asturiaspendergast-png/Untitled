# Migration into the Linux image

The Linux image does not import the whole repository. It stages the runtime surfaces that make StitchReaperOS usable, plus the data they read. Source code stays owned by the existing packages; the Linux tree owns installation and launch contracts.

## Source → target

| Source | Installed target | Why |
| --- | --- | --- |
| `desktop/` | `/opt/stitchreaperos/desktop/` | reference shell, Gem, host |
| `art/stitchreaperos/` | `/opt/stitchreaperos/art/stitchreaperos/` | concept board, art direction, boot concepts |
| `math_engine/` | `/opt/stitchreaperos/math_engine/` | Gem workbook bridge and generator page |
| `qaz_academy/` | `/opt/stitchreaperos/qaz_academy/` | catalog, site, Python package and version; the host serves `site/index.html` at `/qaz-academy` |
| `vera_bishop/` | `/opt/stitchreaperos/vera_bishop/` | Vera package, terminal surface and version |
| `stitchreaperos/` | `/opt/stitchreaperos/stitchreaperos/` | terminal, boot frames and shell |

The exact mapping is in [`../migration/manifest.json`](../migration/manifest.json). The stage script follows that manifest; adding an app means adding a source, a target, and a launcher.

## What is not migrated

- `v0.4.0/`, `v5.2.0/`, `artifacts/`, `.archive-staging/` and other snapshots. They are archival.
- `android_host/` and Android build files. Different track.
- Windows packaging scripts and `.exe` work. Different track.
- The old `iso/` kiosk recipe, which has been removed. No live link claims it is the installer; this track is the only installer path.
- Tests, caches, generated build output, `.git`, and unrelated documentation. The payload is the runtime surface, not a repository copy.
- Godot editor project assets are staged only through `vera_bishop/` as part of the existing package; the Linux image does not ship the Godot editor.

## Staging rules

1. Copy by allow-list, never by “copy the repository”.
2. Exclude `__pycache__`, `*.pyc`, `.pytest_cache`, `build/`, `dist/`, `.git/`, `node_modules/`, and app test directories.
3. Preserve executable modes for wrappers and service files where needed.
4. Run the staged host’s own `--check` after copying. A copy that cannot read its catalog is a failed stage.
5. Do not modify the source packages during staging. The Linux layer adds launchers and configuration; it does not fork behaviour.

## Installed payload contract

```text
/opt/stitchreaperos/
├── desktop/              host, reference shell, Gem
├── art/stitchreaperos/   art references and concept board
├── math_engine/          workbook generator and catalog bridge
├── qaz_academy/          catalog, Python package, offline site
├── vera_bishop/          Vera Python package
└── stitchreaperos/       StitchRIP terminal package
```

The host exposes `desktop/`, `art/stitchreaperos/`, and `math_engine/` as static roots, plus the explicit `/qaz-academy` route and the two JSON endpoints. The QAZ page is served from its installed academy path rather than duplicated into `desktop/`. The Python packages are not exposed over HTTP.

## State

The payload is read-only. User state remains in the user’s home and the existing app-specific stores:

- QAZ learner state: existing `qaz_academy`/session storage, not a Linux-specific ledger.
- Vera: existing `VERA_HOME` location.
- Desktop/QAZ browser progress: browser `localStorage` for the offline explorer; it is not a system database.
- No new “OS memory” store is introduced by the image.

## Rollback

The first rollback is the live image itself: boot the ISO, recover files, and reinstall. A proper installed-system rollback is a P3 task. The build recipe never modifies a running system.
