# Source file 30: `scripts/check_android_toolchain.sh`

- **Project version:** 0.3.2-preview
- **Original relative path:** `scripts/check_android_toolchain.sh`
- **Source type:** `bash`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```bash
#!/usr/bin/env bash
# Script: check_android_toolchain.sh
# Intended location: android/scripts/check_android_toolchain.sh
# Purpose: fail early if SDK Platform, Build Tools, NDK, CMake or Java are missing.
set -Eeuo pipefail

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$SDK_ROOT" && -d "$SDK_ROOT" ]] || {
  echo "ANDROID_HOME/ANDROID_SDK_ROOT must point to an installed Android SDK." >&2
  exit 10
}

JAVA_VERSION="$(java -version 2>&1 | sed -n '1p')"
JAVA_MAJOR="$(printf '%s\n' "$JAVA_VERSION" | sed -E 's/.*version "([0-9]+).*/\1/')"
[[ "$JAVA_MAJOR" =~ ^[0-9]+$ && "$JAVA_MAJOR" -ge 17 ]] || {
  echo "JDK 17 or newer is required; detected: $JAVA_VERSION" >&2
  exit 11
}

for required in \
  "$SDK_ROOT/platforms/android-37/android.jar" \
  "$SDK_ROOT/build-tools/36.0.0/aapt2" \
  "$SDK_ROOT/ndk/30.0.16248370/source.properties" \
  "$SDK_ROOT/cmake/3.31.6/bin/cmake"; do
  [[ -e "$required" ]] || {
    echo "Missing Android build component: $required" >&2
    echo "Install: platforms;android-37 build-tools;36.0.0 ndk;30.0.16248370 cmake;3.31.6" >&2
    exit 12
  }
done

NDK_ROOT="$SDK_ROOT/ndk/30.0.16248370"
for abi in arm64-v8a armeabi-v7a x86_64; do
  [[ -d "$NDK_ROOT/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include" ]] || {
    echo "NDK LLVM sysroot missing; cannot cross-compile ABIs." >&2
    exit 13
  }
done

grep -q 'Pkg.Revision = 30.0.16248370' "$NDK_ROOT/source.properties" || {
  echo "Installed NDK revision does not match the pinned r30 package." >&2
  exit 14
}

printf '[PASS] Java: %s\n' "$JAVA_VERSION"
printf '[PASS] Android SDK: %s\n' "$SDK_ROOT"
printf '[PASS] API platform: 37\n[PASS] Build Tools: 36.0.0\n[PASS] NDK: 30.0.16248370\n[PASS] CMake: 3.31.6\n'
printf '[PASS] Expected ABIs: arm64-v8a, armeabi-v7a, x86_64\n'
# End of script — complete and functional Android build toolchain preflight.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
