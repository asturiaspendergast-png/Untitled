# Android read-only host — incomplete

**Status:** incomplete · **Canonical:** [`android_host/`](../../../android_host) · **Audited:** 2026-11-17

## What exists

A Kotlin host that serves a read-only view of one parameterized storage root over a loopback line protocol, with `CAPS`/`PING`/`LIST`/`STAT`/`READ`, a Python client in `vera_bishop/limbs/android_host.py`, path-rule tests, an Android app entry point and a build script that runs `aapt2 → kotlinc → d8 → zip → zipalign → apksigner` without Gradle.

The contract is deliberately narrow: no writes, no sensors, no `/sdcard` access until A02/A07 is decided.

## Why it is not approved

- `python3 -m vera_bishop.tools.android_probe` reports **failed=0, skipped=3**: `JAVA_HOME`/`java` absent, live wire skipped, no APK at `build/android/vera-host.apk`.
- `make package-check` reports the APK target **BLOCKED** on `JAVA_HOME with bin/keytool (JDK 17)`.
- No handset or emulator test has run; `/dev/kvm` is unavailable.

The code and contract are not the problem. The executable artifact and device proof are missing.

## Exit criteria

1. Build and sign `vera-host.apk` on a host with JDK 17, Android SDK platform 34, build-tools 34.0.0 and kotlinc.
2. Run `android_probe --build` and confirm the dex integrity checks pass.
3. Install on a real handset, forward the host port and run the full `--device` wire check.
4. Confirm read-only refusal, traversal refusal and the 64 KiB read bound against the real app.
5. Keep A02/A07 unresolved until the owner records the mount decision; do not expand to shared storage in the meantime.

Until then it remains a declared seam with a tested contract, not a complete Android product.
