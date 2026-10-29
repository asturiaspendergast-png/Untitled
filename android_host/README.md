# android_host — the phone as a storage host, not a port

Volume 2 records the Android line as a **declared seam**: a 76-line capability
probe in `vera_bishop/limbs/android.py` and nothing else. This directory is the
first real piece of it, built on 2026-10-28 once a JDK and the Android SDK were
available.

## What this is

A host process that serves a **read-only view of one storage root** over a
line protocol on loopback. Kotlin on the phone, a Python client on the desktop
or in Termux, one wire format between them.

```
client ──"READ lessons/LANG-L0-01-01.md\n"──▶ host
client ◀──"OK size=1841;hex=2d2d2d..."───── host
```

The root is a **parameter**, never a constant. That is deliberate: A02/A07 (one
root or two stores) is still the owner's decision, and this code works either
way. It does not mount anything, and it never writes.

## What exists, and what proves it

| Piece | Path | Proof |
|---|---|---|
| Path rules (traversal, absolute, dot segments, length) | `src/main/kotlin/vera/host/Host.kt` | `cases.tsv` driven test, `HostTest.kt` |
| Service (`CAPS`/`PING`/`LIST`/`STAT`/`READ`) | same file | JVM test + probe |
| Loopback server | same file | `vera_bishop/tools/android_probe.py` talks to a real process |
| Android app | `src/android/kotlin/.../MainActivity.kt` | built and signed APK |
| APK pipeline | `build.sh` | `apksigner verify` exit 0 |
| Dex integrity | `vera_bishop/tools/android_probe.py` | dex header parsed: 1322 types, 303 external, 0 unresolved |
| Python client | `vera_bishop/limbs/android_host.py` | `vera_bishop/tests/test_android_host.py` |

## Build

```bash
# needs JAVA_HOME (17), the Android SDK (platform 34, build-tools 34.0.0) and kotlinc
bash android_host/build.sh
# → ../build/android/vera-host.apk   (signed, debug key generated per build)
```

The build is `aapt2 → kotlinc → d8 → zip → zipalign → apksigner` on purpose: no
Gradle, no network, no plugin repository, and every step is a command you can
read. Gradle can replace it later; it does not have to be trusted first.

## Verify

```bash
python -m vera_bishop.tools.android_probe           # contract, wire, APK, dex
python -m vera_bishop.tools.android_probe --build    # rebuilds the APK first
python -m vera_bishop.tools.android_probe --device   # install on a phone and speak to it
```

Both print `SKIP` with a reason when the toolchain is absent, because CI has no
JDK and pretending otherwise would be the exact failure this project keeps
writing volumes about.

## Protocol, in one table

| Line | Response |
|---|---|
| `PING` | `OK pong` |
| `CAPS` | `OK platform=…;read=true;write=false;sensors=none;root=app-private;protocol=vera-host/1` |
| `LIST <rel>` | `OK count=2|name.md:file:1841|dir:dir:0` |
| `STAT <rel>` | `OK type=file;size=1841` |
| `READ <rel>` | `OK size=1841;hex=2d2d2d…` (bounded to 64 KiB) |

Errors are `ERR <CODE> <detail>` with codes `E_EMPTY`, `E_BADPATH`, `E_NOENT`,
`E_NOTDIR`, `E_ISDIR`, `E_TOOBIG`, `E_UNSUPPORTED`. Full rules: `protocol/CONTRACT.md`.

## What this still does not do

- **No writes.** The storage contract is read-only until A02/A07 is decided.
- **No sensors.** `CAPS` says `sensors=none` because the APK has no bridge; the
  Python probe on Termux still reports what `termux-api` can do.
- **No device test yet.** `--device` installs the APK, reads the port the app
  logs, forwards it and runs the same wire checks against the real app, then
  saves a screencap. It has **not been run**: there is no phone here, and
  `/dev/kvm` is `root:kvm` with no sudo, so an emulator cannot boot either. With
  a handset attached it prints `PASS device wire` or the failure.
- **No /sdcard access.** The app reads its own private directory. Touching shared
  storage is exactly what the mount decision governs, so it is left alone.
