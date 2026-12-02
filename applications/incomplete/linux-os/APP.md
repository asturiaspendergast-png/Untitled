# Linux OS image — incomplete

**Status:** incomplete · **Canonical:** [`linux/`](../../../linux) · **Version:** 0.1.0 · **Audited:** 2026-11-17 · **Status command:** 2026-11-18

## What exists

The Debian 13 live-build/Calamares track: package lists, edition overlays, app launchers, the preloaded app matrix, migration allow-list, a reference host stage and smoke-runner tests. `make linux-test` covers the recipes, staging and fake-QEMU paths.

The full Linux suite is 127 tests (24 at the 2026-11-17 audit), 2 skipped here because Playwright is not installed; the two staged-host QAZ browser tests passed previously with the workspace-local Chromium prefix (`.tools/chromium-libs`). This is still a reference-host check, not a Linux session.

`make -C linux status` proves the staged payload is internally healthy: OS/migration 0.1.0, the real host `--check`, catalog 4 tracks / 121 modules / 374 lessons, Vera 5.2.54, QAZ 5.4.93 and StitchRIP 0.4.0. Four tests cover the healthy path plus a missing Vera, a broken catalog and a migration-version mismatch. This is payload proof, not an installed-session launch.

`make package-check` reports the Linux tarball, portable zip and Debian package targets as **READY**. The Android APK target is blocked on a JDK, which belongs to the Android entry.

## Why it is not approved

- **No ISO was built or booted.** `linux/build/` has no image artifact; the recipe is not a clean-machine proof.
- The app matrix still says `staged`, not `wired`: the staged-host QAZ browser route passed previously, and the current suite is 127 tests with 2 skipped here, but no app has been launched from a Linux session.
- The design goal is “one command starts the system on a clean Linux machine, or the failure is a named, documented prerequisite.” Neither side is proven here.

## Exit criteria

1. Build the ISO on a host with the Debian live-build toolchain and sufficient privileges.
2. Boot it under QEMU (BIOS and UEFI) to the live desktop.
3. Run the installer once and reach first boot on the installed system.
4. Launch StitchRIP, Gem, QAZ Academy, Vera, and the shell from the menu; record offline behaviour.
5. Confirm no launcher binds beyond loopback and no orphan process remains after exit.
6. Record the build note that moves each app from `staged` to `wired`.

Until then, the image is a staged recipe, not the OS armor. The approved apps inside it are independently approved; that does not make the image complete.
