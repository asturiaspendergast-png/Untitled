# QAZ GEMSTONE — Build, CI, Archive Baseline & Evidence Guide (`v16.0` / `versionCode = 16`)

**Canonical Engineering Build & Release Playbook (Roadmap `001`, `007`, `008`, `009`, `015`, `044`, `045`, `046`, `047`, `050`)**

---

## 1. Archive Baseline & Branch / Tag Convention (`001`, `007`)
- **Application ID (Immutable):** `com.aistudio.qazgemstone.kxmpzq`
- **Android Namespace (Immutable):** `com.example`
- **Current Version:** `versionName = "16.0"`, `versionCode = 16`
- **Room Database Schema:** `SCHEMA_VERSION = 2` (`MIGRATION_1_2`)
- **Release Branch Convention:** `release/vc<versionCode>-v<versionName>` (e.g., `release/vc16-v16.0`)
- **Release Git Tag Convention:** `qaz-v<versionName>-vc<versionCode>` (e.g., `qaz-v16.0-vc16`)
- **Archive & Privacy Exclusion Rule (`044`):** `.env`, distribution release keystores (`*.jks`, `*.keystore`, except container-managed `debug.keystore`), local `.gguf`/`.tflite`/`.onnx` model weights, and private user workspaces (`filesDir/qaz_home/`) must never be committed or shipped inside source archives.

---

## 2. Pinned Toolchain & Plugin Versions (`008`)
| Component | Pinned Version | Source Location |
|---|---|---|
| Gradle Wrapper | `gradle-9.3.1-bin.zip` | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin (`agp`) | `9.1.1` | `gradle/libs.versions.toml` |
| Kotlin / Compose Compiler Plugin | `2.4.21` | `gradle/libs.versions.toml` |
| KSP (`googleDevtoolsKsp`) | `2.3.5` | `gradle/libs.versions.toml` |
| Compose BOM (`composeBom`) | `2024.09.00` | `gradle/libs.versions.toml` |
| Room (`roomRuntime` / `roomKtx`) | `2.7.0` | `gradle/libs.versions.toml` |
| DataStore (`datastorePreferences`) | `1.1.7` | `gradle/libs.versions.toml` |
| Robolectric (`robolectric`) | `4.16.1` | `gradle/libs.versions.toml` |
| Secrets Gradle Plugin | `2.0.1` | `gradle/libs.versions.toml` |
| Compile / Target / Min SDK | `36` (`minorApiLevel = 1`) / `36` / `26` | `app/build.gradle.kts` |

*(Inspect local wrapper checksum at build time with `sha256sum gradle/wrapper/gradle-wrapper.jar` or record alongside release tag artifacts.)*

---

## 3. Reproducible Clean-Build & Verification Commands (`009`, `015`)
### Linux / macOS
```bash
bash scripts/release_preflight.sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon
```
*(In AI Studio cloud containers where `gradlew` is omitted in favor of system Gradle, use `gradle :app:testDebugUnitTest :app:assembleDebug`.)*

### Windows (PowerShell / CMD)
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon
```

### Android Studio
1. Open the repository root in Android Studio (JDK 17 configured as Gradle JVM).
2. Wait for Gradle sync against `gradle/libs.versions.toml`.
3. Select **Build -> Make Project** or **Run `app`**, or execute the Gradle panel task `:app:testDebugUnitTest`.

### Post-Build APK Metadata Inspection (`015`)
```bash
APK_PATH=$(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
sha256sum "$APK_PATH"
"$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -n 1)/aapt2" dump badging "$APK_PATH"
unzip -l "$APK_PATH" | grep -E "AndroidManifest\.xml|lib/.*\.so" || true
```

---

## 4. CI Lanes & Release Artifact Policy (`.github/workflows/ci.yml`, `010`, `011`, `012`, `040`, `045`, `046`)
- **Lane 1 (`kotlin_fallback_and_policy`):** Runs without NDK/CMake to verify the Kotlin `/system/bin/sh` fallback, executes `scripts/release_preflight.sh`, runs `:app:testDebugUnitTest` + `:app:lintDebug` + `:app:assembleDebug`, dumps `aapt2` metadata, and archives test reports/lint results/APK hashes.
- **Lane 2 (`native_pty_ndk_lane`):** Installs Android NDK/CMake (`QAZ_ENABLE_NDK=true`) to exercise compiling `libqazpty.so` (`arm64-v8a` primary physical ABI).
- **Release Notes Discipline (`045`):** Release notes in `docs/CHANGELOG.md` and `docs/RELEASE_MANIFEST.md` are strictly limited to features with verified source code and recorded test/tool evidence; unexecuted physical hardware gates (`Samsung Galaxy A53 5G`, ARM64 NDK PTY smoke test, external release-key signed APK hash) remain explicitly flagged `NOT TESTED` / `PENDING EXTERNAL SIGNING`.

---

## 5. Regression Evidence Register (`047`)
| Suite / Gate | Target Snapshot | Environment | Latest Verified Result |
|---|---|---|---|
| `compile_applet` (Debug APK compilation) | `v16.0` (`vc16`) | Cloud Android Container (SDK 36, No-NDK Kotlin Fallback) | **PASS** |
| Offline JVM & Robolectric Suite (`35` suites) | `v16.0` (`vc16`) | SDK 36 Robolectric (`forkEvery = 15`) | Updated on current run (see `CHANGELOG.md`) |
| `scripts/release_preflight.sh` | `v16.0` (`vc16`) | Linux bash | Executed before completion |
| `scripts/generate_asset_contact_sheet.py` | `v16.0` (`vc16`) | Python 3.12 | Generates `docs/ASSET_CONTACT_SHEET.html` |
| Physical Samsung Galaxy A53 5G Acceptance Pass | `v16.0` (`vc16`) | Physical Handset (External) | **NOT TESTED** (No physical device/ADB in container) |

---

## 6. Clean Handoff Bundle Inventory (`050`)
- **Canonical Master Plan:** [`docs/MASTER_PLAN.md`](./MASTER_PLAN.md) & [`docs/QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md`](./QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md)
- **Canonical Build/Release Docs:** [`docs/BUILD_AND_CI_GUIDE.md`](./BUILD_AND_CI_GUIDE.md), [`docs/RELEASE_MANIFEST.md`](./RELEASE_MANIFEST.md), [`docs/MIGRATION_GUIDE.md`](./MIGRATION_GUIDE.md), [`docs/KNOWN_ISSUES_AND_RECOVERY.md`](./KNOWN_ISSUES_AND_RECOVERY.md), [`docs/CHANGELOG.md`](./CHANGELOG.md), [`docs/HISTORICAL_BACKLOG_MAPPING.md`](./HISTORICAL_BACKLOG_MAPPING.md)
- **Automated Verification & Tooling:** `.github/workflows/ci.yml`, `scripts/release_preflight.sh`, `scripts/generate_asset_contact_sheet.py`, `scripts/generate_qaz_coin_icon.py`
