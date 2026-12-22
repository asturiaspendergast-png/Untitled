# Source file 29: `scripts/build_debug_apk.sh`

- **Project version:** 0.3.2-preview
- **Original relative path:** `scripts/build_debug_apk.sh`
- **Source type:** `bash`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```bash
#!/usr/bin/env bash
# Script: build_debug_apk.sh
# Intended location: android/scripts/build_debug_apk.sh
# Builds QAZ GEMSTONE debug APK after verifying the pinned Android toolchain.
set -Eeuo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$ROOT"
bash scripts/check_android_toolchain.sh
./gradlew --no-daemon --stacktrace :app:testDebugUnitTest :app:assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
sha256sum "$APK" > "$APK.sha256"
printf 'Debug APK: %s\n' "$APK"
printf 'SHA-256: '; cut -d ' ' -f1 "$APK.sha256"
# End of script — complete guarded Android debug APK builder; requires SDK downloads on first run.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
