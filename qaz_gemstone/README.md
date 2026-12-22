# QAZ GEMSTONE (`Beta_Version 1.0` / `versionCode = 31`)

**Standalone Rootless Android Cyberdeck Workspace, Terminal Shell & Offline-First Local AI Platform**

- **Application ID (Immutable):** `com.aistudio.qazgemstone.kxmpzq`
- **Android Namespace (Immutable):** `com.example`
- **Current Active Beta Baseline (`/config/qaz-version.properties` & `app/build.gradle.kts`):** `Beta_Version 1.0` (`beta.releaseOrdinal = 100`, `versionCode = 31`, `versionName = "31.0"` — reconciled Play Console monotonic baseline `> 30`), `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)`
- **Next Sequential Beta Promotion Target:** `Beta_Version 1.01` (`beta.releaseOrdinal = 101`, `versionCode = 32`) — integer ordinal progression (`100 -> 101 -> 102 ... 199 -> 200`), monotonic forward from Play Console baseline `31`.
- **Target Device:** Samsung Galaxy A53 5G (ARM64-first; physical hardware gates remain `NOT TESTED` until executed on device)
- **Standalone Rule:** Zero Termux or tmux bindings, dependencies, daemons, or fallbacks. Zero root / `su` / Magisk requirements.
- **Remaster v2.0 Baseline Audit (Phase 0):** [`docs/remaster_v2/PHASE_00_BASELINE_AUDIT_REPORT.md`](./docs/remaster_v2/PHASE_00_BASELINE_AUDIT_REPORT.md) (Spec: [`public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md`](./public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md))

---

## Offline-First Architecture & Network Boundaries

Core QAZ GEMSTONE features—including desktop shell & folder orbs, rootless 4-tier logical workspaces (`L1`–`L4`), VT/ANSI terminal over Kotlin `/system/bin/sh` (with optional C++20 `libqazpty.so`), multi-buffer Vim editor, Python-compatible subset engine, DualFiles + SAF browser, SkullGems audio player, Messenger/Stickers, Power/Telemetry HUD, QAZ & Vera Bishop personas, and local GGUF model inspection/inference—work completely offline with **Strict Offline-Only Mode** enabled by default.

- **No Compulsory Cloud AI / Gemini Key:** Core features require **no** `GEMINI_API_KEY` or cloud account. Any pre-existing `.env.example` placeholder is unused when commented out.
- **Explicit Network Boundaries:** `android.permission.INTERNET` and `ACCESS_NETWORK_STATE` exist strictly for:
  1. Optional user-authorized terminal/remote diagnostics (`Settings -> Security Controls`),
  2. Local `127.0.0.1` loopback inference bridges (`llama-server` / `Ollama`), and
  3. Opt-in user-authorized starter GGUF model downloads via Android `DownloadManager` in **QAZ AI Model Foundry** (once upstream 40-char commit SHAs and 64-hex SHA-256 digests are pinned), after which local inference operates in airplane mode.

---

## Android Studio & Local Build Setup

1. Open the repository root in Android Studio using **JDK 21** (`Gradle JDK`). Robolectric 4.16.1 requires Java 21 for Android SDK 36.
2. Allow Gradle sync using `gradle/libs.versions.toml` (AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.5`, Compose BOM `2024.09.00`, Room `2.7.0`).
3. Verify release gates, run builds, and package the handoff bundle locally:

### Linux / macOS
```bash
bash scripts/release_preflight.sh
bash scripts/test_release_preflight.sh
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
bash scripts/create_handoff_bundle.sh
```

### Windows (PowerShell / CMD)
```powershell
.\gradlew.bat :app:testDebugUnitTest --no-daemon
.\gradlew.bat :app:lintDebug --no-daemon
.\gradlew.bat :app:assembleDebug --no-daemon
```

*(Native C++ targets in `app/src/main/cpp/CMakeLists.txt` activate automatically when Android NDK and CMake are installed under `$ANDROID_SDK_ROOT`; pass `-Pandroid.injected.cmake.args="-DQAZ_ENABLE_LLAMA_JNI=ON -DQAZ_LLAMA_CPP_DIR=<pinned-checkout>"` to compile `libqazllama.so`.)*

---

## Key Documentation & Historical Mapping

- **Active Stabilization & Native AI Roadmap (`v17.0` -> `v17.1`):** [`docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md`](./docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md)
- **Master Architecture & Audit Baseline:** [`docs/MASTER_PLAN.md`](./docs/MASTER_PLAN.md)
- **Module-Level AI & Runtime Architecture Map:** [`docs/AI_ARCHITECTURE_MAP.md`](./docs/AI_ARCHITECTURE_MAP.md)
- **Source & Asset Contact Sheet:** [`docs/ASSET_CONTACT_SHEET.html`](./docs/ASSET_CONTACT_SHEET.html)
- **Samsung Galaxy A53 5G Acceptance Checklist (`035–046`, `102–106`):** [`docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md`](./docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md)
- **Starter Model Catalog (Reviewed Schema):** [`docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json`](./docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json) (mirrored in `app/src/main/assets/qaz_starter_model_catalog.json`)
- **Build, CI & Evidence Guide:** [`docs/BUILD_AND_CI_GUIDE.md`](./docs/BUILD_AND_CI_GUIDE.md)
- **Release Manifest:** [`docs/RELEASE_MANIFEST.md`](./docs/RELEASE_MANIFEST.md)
- **Upgrade & Schema Migration Guide:** [`docs/MIGRATION_GUIDE.md`](./docs/MIGRATION_GUIDE.md)
- **Known Issues & Recovery Playbooks:** [`docs/KNOWN_ISSUES_AND_RECOVERY.md`](./docs/KNOWN_ISSUES_AND_RECOVERY.md)
- **Third-Party Software & Native License Notices:** [`THIRD_PARTY_NOTICES.md`](./THIRD_PARTY_NOTICES.md)
- **Changelog:** [`docs/CHANGELOG.md`](./docs/CHANGELOG.md)
- **Historical Backlog Mapping & Old Version Records (`v7.0`, `v16.0`):** [`docs/HISTORICAL_BACKLOG_MAPPING.md`](./docs/HISTORICAL_BACKLOG_MAPPING.md) & [`docs/old_version_records/README.md`](./docs/old_version_records/README.md)
