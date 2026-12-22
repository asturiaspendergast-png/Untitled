# QAZ GEMSTONE — Build, CI, Archive Baseline & Evidence Guide (`Beta_Version 1.0` / `versionCode = 31`)

**Canonical Engineering Build & Release Playbook (Play Console Monotonic Baseline · Roadmap `009`, `011`, `014`, `021`–`034`, `101`, `109`–`111`, `161`–`173`, `Q0.001`–`Q0.019`)**

---

## 1. Archive Baseline & Branch / Tag Convention
- **Application ID (Immutable):** `com.aistudio.qazgemstone.kxmpzq`
- **Android Namespace (Immutable):** `com.example`
- **Current Development Baseline:** `CANONICAL_VERSION_NAME = "Beta_Version 1.0"`, `CANONICAL_VERSION_CODE = 31`, `beta.releaseOrdinal = 100` (`/config/qaz-version.properties`), synchronized with Play Console monotonic package `versionName = "31.0"` / `versionCode = 31` (`app/build.gradle.kts`, strictly `> 30`)
- **Proposed Next Sequential Release:** `Beta_Version 1.01` (`beta.releaseOrdinal = 101`, monotonic `versionCode = 32` > Play Console baseline `31`)
- **Room Database Schema:** `SCHEMA_VERSION = 2` (`MIGRATION_1_2` — increment only with tested forward-only migration)
- **Archive & Privacy Exclusion Rule (`018`, `110`, `111`):** `.env`, release keystores (`*.jks`, `*.keystore`), `.gguf`/`.ggml`/`.tflite`/`.onnx`/`.safetensors`/`.pte` model weights, and private user workspaces (`filesDir/qaz_home/`) must never be committed or shipped inside source archives or handoff bundles.

---

## 2. Pinned Toolchain & Plugin Versions (`023`)
| Component | Pinned Version | Source Location |
|---|---|---|
| Java / Gradle JVM | `JDK 21` required by Robolectric SDK 36 (`compileOptions` source/target `JavaVersion.VERSION_11`) | `.github/workflows/ci.yml` & `app/build.gradle.kts` |
| Gradle Wrapper | `gradle-9.3.1-bin.zip` (`gradlew` + `gradlew.bat`) | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin (`agp`) | `9.1.1` | `gradle/libs.versions.toml` |
| Kotlin / Compose Compiler Plugin | `2.4.21` | `gradle/libs.versions.toml` |
| KSP (`googleDevtoolsKsp`) | `2.3.5` | `gradle/libs.versions.toml` |
| Compose BOM (`composeBom`) | `2024.09.00` | `gradle/libs.versions.toml` |
| Room (`roomRuntime` / `roomKtx`) | `2.7.0` | `gradle/libs.versions.toml` |
| DataStore (`datastorePreferences`) | `1.1.7` | `gradle/libs.versions.toml` |
| Robolectric (`robolectric`) | `4.16.1` | `gradle/libs.versions.toml` |
| Secrets Gradle Plugin | `2.0.1` | `gradle/libs.versions.toml` |
| Compile / Target / Min SDK | `36` (`minorApiLevel = 1`) / `36` / `26` | `app/build.gradle.kts` |
| NDK / CMake (CI Native Lane) | `ndkVersion = 27.2.12479018`, CMake `>= 3.22.1` | `.github/workflows/ci.yml`, `app/src/main/cpp/CMakeLists.txt` |

---

## 3. Reproducible Single-Commit Build, Verification & Handoff Commands (`014`, `024`–`027`, `101`, `111`)

### Linux / macOS
```bash
bash scripts/release_preflight.sh
bash scripts/test_release_preflight.sh
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
bash scripts/create_handoff_bundle.sh
```
*(In cloud build containers where system `gradle` is pre-installed and offline Maven caching is used, invoke `JAVA_TOOL_OPTIONS="-Drobolectric.dependency.repo.url=file:///home/appuser/.m2/repository" gradle :app:testDebugUnitTest` and `gradle :app:lintDebug :app:assembleDebug`.)*

### Windows (PowerShell / CMD)
```powershell
.\gradlew.bat :app:testDebugUnitTest --no-daemon
.\gradlew.bat :app:lintDebug --no-daemon
.\gradlew.bat :app:assembleDebug --no-daemon
```

### Post-Build APK Identity & Library Verification (`027`, `110`)
```bash
APK_PATH=$(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
sha256sum "$APK_PATH"
"$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -n 1)/aapt2" dump badging "$APK_PATH" | head -n 40
unzip -l "$APK_PATH" | grep -E "AndroidManifest\.xml|lib/.*\.so" || true
```

---

## 4. Fail-Closed CI Lanes (`.github/workflows/ci.yml`, `028`–`033`, `047`–`053`, `101`)
- **Lane 1 (`kotlin_fallback_and_policy`):** Runs without NDK/CMake to verify the Kotlin `/system/bin/sh` fallback, executes `scripts/release_preflight.sh` and `scripts/test_release_preflight.sh` (all 7 fixtures), runs `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug`, inspects `aapt2` badging metadata (verifying package ID & versionCode/versionName from Gradle), checks `.so` inventory, and uploads test/lint/APK artifacts (`qaz-ci-debug-evidence`).
- **Lane 2 (`native_pty_ndk_lane`):** Installs Android NDK `27.2.12479018` and CMake, configures `$ANDROID_SDK_ROOT/ndk` & `$ANDROID_SDK_ROOT/cmake` deterministically matching `app/build.gradle.kts`, compiles `:app:assembleDebug` **fail-closed** (no `|| echo` suppression), and verifies `lib/arm64-v8a/libqazpty.so` and `lib/x86_64/libqazpty.so` are packaged inside the built APK (`qaz-ci-ndk-evidence`).
- **Lane 3 (`native_cpp_host_and_llama_lane`):** Compiles C++20 host CMake smoke targets (`qaz_pty_smoke` and `llama_jni_smoke`) via CTest, verifies `llama_upstream_pin.cmake` rejects unpinned branch names (`main`, `master`, `HEAD`), and checks `THIRD_PARTY_NOTICES.md` attribution.
- **Lane 4 (`native_llama_arm64_lane` — conditional on `vars.QAZ_LLAMA_UPSTREAM_REV` 40-char SHA):** Checks out the exact immutable `ggml-org/llama.cpp` commit, builds `libqazllama.so` + `libqazpty.so` for `arm64-v8a` & `x86_64` (never `armeabi-v7a`) using `-DQAZ_ENABLE_LLAMA_JNI=ON -DQAZ_LLAMA_CPP_DIR=...`, and asserts packaging via `unzip -l`.

### Building Embedded `libqazllama.so` Locally with NDK (`048`–`053`)
```bash
git clone --filter=blob:none https://github.com/ggml-org/llama.cpp.git third_party_llama_cpp
git -C third_party_llama_cpp checkout --detach <40-char-immutable-sha>
./gradlew :app:assembleDebug --no-daemon \
  -Pandroid.injected.cmake.args="-DQAZ_ENABLE_LLAMA_JNI=ON -DQAZ_LLAMA_CPP_DIR=$(pwd)/third_party_llama_cpp"
```

---

## 5. Release Version Promotion & Safe Signing Procedure (`109`, `110`)
1. **Keep `17.0` / `vc17` During Development:** Do not bump `versionName` or `versionCode` while any P0 gate (`035–046`, `102–106`, NDK ARM64 build, or catalog SHA pinning) is `NOT TESTED` or `OPEN`.
2. **Promote Only on `release/vc18-v17.1`:** Once all P0 gates pass and the owner approves release:
   - Checkout branch `release/vc18-v17.1`.
   - Set `versionCode = 18` and `versionName = "17.1"` in `app/build.gradle.kts`.
   - Update `docs/RELEASE_MANIFEST.md` and `docs/BUILD_AND_CI_GUIDE.md` so `scripts/release_preflight.sh` confirms exact version sync.
3. **Owner-Controlled Signing Only (`110`):**
   - For device testing, use the consistent debug signature (`app-debug.apk`).
   - For release APK/AAB production, supply external environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) pointing to the owner's preserved upload keystore outside the repository tree. Never commit `*.jks`, `*.keystore`, or `.env` into Git or handoff ZIPs.
