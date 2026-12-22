# QAZ GEMSTONE — Current Status and Acceptance Gates

**Source baseline:** v0.3.2-preview (versionCode 4)  
**APK status:** Not confirmed / no APK in the supplied source archive  
**Physical device status:** Not tested in the recorded build report  

## Verified from supplied source snapshot

- Standalone Android project structure exists.
- `org.qaz.gemstone` application identity is configured.
- Kotlin/Compose application entry and page scaffolds exist.
- QAZ-owned JNI/PTTY source exists.
- Shell target is `/system/bin/sh`; child inherits normal QAZ app identity.
- Private `qaz-home` directories and `.qazrc` functions are created in source.
- SAF tree selection and top-level document listing source exists.
- UTF-8 and ANSI filter source and JVM test source exist.
- Host C++ PTY smoke test source exists.
- Static Android source validator source exists.
- CI workflow source exists and is manual-dispatch.
- 20 icon assets, two wallpaper resources, launcher artwork and mipmap/adaptive resources exist.

## Historical evidence from v0.3.2 build report

- Android source validator: 64 structural/platform checks were recorded as passing.
- Shared PTY C++ core: host Linux CMake Release build and CTest 1/1 were recorded as passing. This does not verify Android Bionic.
- Shell syntax and workflow static parsing checks were recorded as passing.
- Gradle bootstrap failed before Gradle started because DNS could not resolve `services.gradle.org`.
- Android SDK/NDK/Build Tools/emulator were not present in the build environment.

## Not yet accepted

- Android NDK/Bionic native compilation for `arm64-v8a`, `armeabi-v7a` and `x86_64`.
- Kotlin/Compose compilation and Gradle JVM test task execution for the Android project.
- `assembleDebug` and APK inspection.
- Emulator runtime and PTY creation.
- Physical handset PTY create/read/write/resize/stop behavior.
- OEM SELinux/PTTY compatibility.
- Session lifecycle and no-orphan-process validation on device.
- SAF provider behavior on actual user-selected folders.
- Full VT terminal renderer.
- Production signing, SBOM/dependency review and release certification.

## Acceptance sequence

1. `python3 scripts/validate_android_project.py`
2. Host CMake/CTest PTY smoke test.
3. `bash scripts/check_android_toolchain.sh`
4. `./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug`
5. Inspect APK package ID, permissions, ABI libraries, size and SHA-256.
6. Install on a physical ARM64 Android phone.
7. Run `qaz-help`, `qaz-info`, `pwd`, `ls`, `cd`, `mkdir`, `qaz-projects demo`, `qaz-storage`.
8. Test Ctrl+C, Ctrl+D, Tab, resize, UTF-8, restart, navigation, rotation, background/resume, force-stop and cleanup.
9. Test SAF selection/revocation and private home independence.
10. Record device details, logs, pass/fail results and build hash.

**Do not mark any gate passed unless its command/device test was actually executed and evidence captured.**
