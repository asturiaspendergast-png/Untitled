# QAZ GEMSTONE — Release Manifest (`Beta_Version 1.0` Active Baseline)

**Canonical Release Record (`/config/qaz-version.properties` & `app/build.gradle.kts` Truth — Roadmap `001`, `002`, `011`, `022`, `101`–`112`, `161`–`173`)**

| Field | Verified Value |
|---|---|
| Application ID (Play Package) | `com.aistudio.qazgemstone.kxmpzq` (immutable) |
| Android Namespace | `com.example` (immutable) |
| Current Baseline Version Name / Code | `Beta_Version 1.0` / canonical `31` (`beta.releaseOrdinal = 100`; Play Console monotonic baseline `versionName = "31.0"`, `versionCode = 31`, strictly `> 30`) |
| Android API Range | `minSdk = 26` (Android 8.0) .. `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)` |
| Room Database Schema | `qaz_gemstone_workspace.db`, `SCHEMA_VERSION = 2` (non-destructive `MIGRATION_1_2`) |
| Supported ABIs | Optional CMake PTY (`libqazpty.so`): `arm64-v8a`, `armeabi-v7a`, `x86_64` (Kotlin `/system/bin/sh` active when NDK absent); Embedded `llama.cpp` JNI (`libqazllama.so`): `arm64-v8a`, `x86_64` (`armeabi-v7a` omitted; requires `-DQAZ_ENABLE_LLAMA_JNI=ON` + pinned commit) |
| Source & Test Inventory | `654` files in `app/src` (`420` main `.kt`, `10` native C++/CMake files, `124` unit-test `.kt` files, `1` instrumented `.kt` file) |
| Signing Continuity | Debug: container-managed `debug.keystore`; Release: external `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` (`PENDING EXTERNAL SIGNING`) |

---

## 1. Permission & Play Policy Audit (Enforced)

- **Declared Android Install-Time Permissions (2 total):**
  - `android.permission.INTERNET` — user-authorized terminal/remote diagnostics (`Settings -> Security Controls`), local `127.0.0.1` loopback LLM bridge, and opt-in starter model downloads (`StarterModelDownloadCoordinator`).
  - `android.permission.ACCESS_NETWORK_STATE` — read-only connectivity diagnostics (`NetworkConnectivityProbe`).
- **Auto-Merged AndroidX Internal Permission:**
  - `com.aistudio.qazgemstone.kxmpzq.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
- **Zero Prohibited / Broad Permissions (`QazManifestSecurityAuditor` & `scripts/release_preflight.sh`):**
  - Zero `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` / `READ_MEDIA_*`
  - Zero `QUERY_ALL_PACKAGES` / `SYSTEM_ALERT_WINDOW` / `REQUEST_INSTALL_PACKAGES` / `BIND_ACCESSIBILITY_SERVICE` / SMS / Call Log permissions
  - Zero dynamic `.so` / `.dex` / `.jar` loading from user storage

---

## 2. Hard Architectural & Network Boundaries

- **No Termux / No tmux:** Strictly enforced across source code, dependencies, manifests, and runtime commands.
- **Rootless Only:** Zero `su`, Magisk, or root-privilege requirements.
- **Offline-First & Download Boundary (`019`, `075`):** Core app workspaces, terminal, and file manager run offline with Strict Offline-Only Mode enabled by default. Starter model downloads are explicit user-initiated HTTPS transfers via Android `DownloadManager` to app-private storage (`getExternalFilesDir("models")`), while inference after download runs locally without cloud calls.
- **No Bundled Model Weights (`018`, `110`, `111`):** Zero `.gguf`, `.ggml`, `.tflite`, `.onnx`, or keystore secrets in APK, source archives, or handoff bundles (`scripts/create_handoff_bundle.sh`).

---

## 3. Native Library & Third-Party Inventory

| Component | ABI Coverage | License | Current Baseline Status |
|---|---|---|---|
| `libqazpty.so` (`qaz_pty_core.cpp`, `qaz_pty_jni.cpp`) | Optional `arm64-v8a`, `armeabi-v7a`, `x86_64` | QAZ Original C++20 | Source present; NDK/CMake absent in cloud container (Kotlin `/system/bin/sh` bridge active) |
| `libqazllama.so` (`qaz_llama_jni.cpp`, `llama_upstream_pin.cmake`, `NativeLlamaBridge.kt`, `EmbeddedLlamaCppRuntime.kt`) | `arm64-v8a`, `x86_64` (`armeabi-v7a` omitted) | MIT (`ggml-org/llama.cpp` + `ggml`) & QAZ C++20 | Phase 04 JNI/CMake/Kotlin source integrated (`THIRD_PARTY_NOTICES.md`); requires NDK + `-DQAZ_ENABLE_LLAMA_JNI=ON` for APK binary packaging |
| Jetpack Compose / Room / DataStore / Navigation / Core | Standard AndroidX AARs | Apache-2.0 | Audited via `QazComplianceAndSbomCatalog`; zero ad SDKs |

---

## 4. Verification & Pending External Provenance (`008`, `022`, `101`–`144`)

| Gate | Status | Evidence / Notes |
|---|---|---|
| Clean Debug Compilation (`:app:assembleDebug`) | **Verified (`BUILD SUCCESSFUL`)** | `app-debug.apk` built (51,994,509 bytes; `com.aistudio.qazgemstone.kxmpzq`, `versionCode = 31`, `versionName = 31.0`, `targetSdk = 36`). NDK/CMake are absent here, so `libqazpty.so` and `libqazllama.so` are not packaged; the APK contains only AndroidX `libandroidx.graphics.path.so` and `libdatastore_shared_counter.so` |
| Unit & Robolectric Tests (`:app:testDebugUnitTest`) | **Verified (`666 / 666` tests across `124` suites)** | `0` failures, `0` errors, `0` skipped on JDK 21 (Robolectric 4.16.1, serial worker, `forkEvery = 6`). Physical Galaxy A53 5G and instrumented `androidTest` runs remain `NOT TESTED` |
| Android Lint (`:app:lintDebug`) | **Ran (`480` errors, `140` warnings, `1` hint — non-blocking)** | `abortOnError = false`; all `480` errors are `RestrictedApi` in Room-generated `QazRoomGeneratedImpl.kt`. Warnings are mostly `UseKtx` (62), dependency/version notices and icon hints. This is not a clean-lint claim |
| `scripts/release_preflight.sh` + 10-fixture test + `check_branding_assets.py` | **Verified (`ALL 10 FIXTURES PASSED`)** | Parses `app/build.gradle.kts` (`Beta_Version 1.0` / `vc31`) dynamically; verifies catalog parity, required docs, asset provenance, and zero third-party brand leaks |
| Handoff Bundle (`scripts/create_handoff_bundle.sh`) | **Verified (`0` weights / `0` private keys)** | Generates Markdown docs, `QAZ_TERMINOLOGY_REGISTRY.md`, `ASSET_PROVENANCE_REGISTER.md`, `SOURCE_AUDIT.csv`/`SOURCE_AUDIT.md`, `BUILD_VERIFICATION_EVIDENCE.md`, `IMPLEMENTATION_PROMPT_HANDOFF.md`, `qaz_starter_model_catalog.json`, OOXML `.docx`, and PDF 1.4 `.pdf` dossiers (`111`) |
| Physical Samsung Galaxy A53 5G Acceptance (`035–046`, `102–106`, `144`) | **`NOT TESTED` on physical handset** | Software hooks, HUD profile export, and checklist ready (`docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md`); cloud container has no physical handset or ADB |
| ARM64 NDK Native `libqazpty.so` & `libqazllama.so` Build (`028–029`, `048–052`, `101`) | **`NOT TESTED` here** | CI NDK lanes hardened fail-closed; NDK/CMake absent in cloud container (`libqazllama.so` verified via Robolectric/JVM backend contracts + C++ smoke source) |
| Starter AI Model Foundry (`065–085`, `103`) | **Implemented (Fail-Closed Draft Pins)** | Catalog, storage/RAM checks, `DownloadManager` reattachment/cancel, byte+SHA256+GGUF verification, atomic install, SAF fallback & export implemented; bundled catalog keeps `PIN_REQUIRED*` disabled until upstream SHA/hashes are pinned |
| Model Compatibility, Templates, QAZ/Vera, Benchmark & Troubleshoot (`086–100`, `104–106`) | **Implemented (Unit/Robolectric Verified)** | ChatML/Zephyr/Phi-3/`UNRESOLVED` fail-closed templates, safe first-run preset, QAZ & Vera persona separation, live benchmark tab, 7-stage troubleshooting & SHA-256 drift rescan verified on JVM/Robolectric; physical A53 measurements pending |
| Addendum Phase 7 Desktop Mode, Icon Packs & Mascot Physics (`113–143`) | **Implemented (Unit/Robolectric Verified)** | Terminology & asset provenance registers, automated branding linter, Mobile vs QAZ Desktop Mode boundary, 3 layout presets (`NEON_CANVAS`, `GLASS_MEDALLION`, `RESCUE_STATUS`), 4 independent icon packs, left rail, right status panel, bottom workspace bar, and damped mascot physics verified; physical A53 gate `144` pending |
| External Release-Key Signed APK / AAB Inspection (`110`) | **`PENDING EXTERNAL SIGNING`** | Must use preserved upload/release signing key; never rotate shortcut keys |

*(Historical `v16.0` release manifest preserved in [`docs/old_version_records/v16.0_vc16/RELEASE_MANIFEST_v16.0.md`](./old_version_records/v16.0_vc16/RELEASE_MANIFEST_v16.0.md).)*
