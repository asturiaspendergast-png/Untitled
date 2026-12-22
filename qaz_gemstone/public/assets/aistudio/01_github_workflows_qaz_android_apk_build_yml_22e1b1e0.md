# Source file 01: `.github/workflows/qaz-android-apk-build.yml`

- **Project version:** 0.3.2-preview
- **Original relative path:** `.github/workflows/qaz-android-apk-build.yml`
- **Source type:** `yaml`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```yaml
name: QAZ GEMSTONE Android APK build (standalone project)

on:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  android-debug-apk:
    name: Build QAZ Android debug APK
    runs-on: ubuntu-24.04
    timeout-minutes: 45
    steps:
      - name: Checkout reviewed source
        uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1

      - name: Verify Java and Android SDK availability
        shell: bash
        run: |
          set -Eeuo pipefail
          java -version
          SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
          test -n "$SDK_ROOT"
          SDKMANAGER="$(find "$SDK_ROOT/cmdline-tools" -type f -name sdkmanager -print -quit 2>/dev/null || true)"
          if [[ -z "$SDKMANAGER" ]]; then SDKMANAGER="$(command -v sdkmanager || true)"; fi
          test -n "$SDKMANAGER"
          yes | "$SDKMANAGER" --licenses >/dev/null || true
          "$SDKMANAGER" --install "platforms;android-37" "build-tools;36.0.0" "platform-tools" \
            "ndk;30.0.16248370" "cmake;3.31.6"
          echo "ANDROID_HOME=$SDK_ROOT" >> "$GITHUB_ENV"

      - name: Build and run the QAZ host PTY core smoke test
        shell: bash
        run: |
          set -Eeuo pipefail
          cmake -S ./app/src/main/cpp -B "$RUNNER_TEMP/qaz-pty-host" -DCMAKE_BUILD_TYPE=Release
          cmake --build "$RUNNER_TEMP/qaz-pty-host" --parallel 2
          ctest --test-dir "$RUNNER_TEMP/qaz-pty-host" --output-on-failure

      - name: Validate Android SDK, NDK and CMake installations
        run: bash scripts/check_android_toolchain.sh

      - name: Validate Android source project
        run: python3 scripts/validate_android_project.py

      - name: Run Android unit tests and assemble debug APK
        run: ./gradlew --no-daemon --stacktrace :app:testDebugUnitTest :app:assembleDebug

      - name: Record APK checksum
        shell: bash
        run: |
          set -Eeuo pipefail
          APK="app/build/outputs/apk/debug/app-debug.apk"
          test -s "$APK"
          sha256sum "$APK" > "$APK.sha256"
          cp app/build/outputs/apk/debug/output-metadata.json app/build/outputs/apk/debug/QAZ_ANDROID_BUILD_METADATA.json
          java -version 2> app/build/outputs/apk/debug/JAVA_VERSION.txt

      - name: Upload debug APK and build metadata
        uses: actions/upload-artifact@cf430e030ddbb5b0abf93d22962f4752f3646cd9 # v7.0.2
        with:
          name: qaz-gemstone-android-debug-apk
          path: |
            app/build/outputs/apk/debug/app-debug.apk
            app/build/outputs/apk/debug/app-debug.apk.sha256
            app/build/outputs/apk/debug/QAZ_ANDROID_BUILD_METADATA.json
            app/build/outputs/apk/debug/JAVA_VERSION.txt
          if-no-files-found: error
          retention-days: 14
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
