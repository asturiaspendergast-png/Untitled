# QAZ GEMSTONE — Predecessor Roadmap Carry-Forward Audit (`001–160` & `161–260`)

**Active Beta Baseline:** `Beta_Version 1.0` (`beta.releaseOrdinal = 100`, `android.versionCode = 21`)  
**Historical Archive Rule:** All files inside `docs/old_version_records/` are preserved 100% untouched for backtracking.

---

## 1. Evidence-Backed Predecessor Coverage Matrix (`001–160`)

| Task Range | Subject | Status | Exact Source / Test / Artifact Evidence | Gap / External Dependency | Action |
|---|---|---|---|---|---|
| `001–008` | Source baseline, architecture & evidence inventory | **PASS** (Source/Tests) / **NOT TESTED** (Physical A53) | `app/build.gradle.kts`, `docs/MASTER_PLAN.md`, `docs/AI_ARCHITECTURE_MAP.md`, `docs/ASSET_CONTACT_SHEET.html`, `Phase07ReleaseReadinessAndDocsTest` | Physical Samsung Galaxy A53 5G handset execution is outside cloud container | Closed in source; physical A53 execution tracked in `docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md` |
| `009–022` | Release/project consistency, canonical version policy, signing, backup, Room migrations, lint & provenance | **PASS** | `/config/qaz-version.properties`, `BetaVersionAuditLogger.kt`, `QazSecurityAndReleaseCenter.kt`, `QazDatabase.kt` (`SCHEMA_VERSION = 2`, `MIGRATION_1_2`), `scripts/validate_beta_release.py`, `scripts/release_preflight.sh` | Distribution upload keystore (`KEYSTORE_PATH`) is external at Play publish time | Active & enforced by `validate_beta_release.py` and `release_preflight.sh` |
| `023–034` | Reproducible build, CI, NDK, ABI & regression artifacts | **PASS** (Kotlin/CI/Preflight) / **NOT TESTED** (Container NDK binary) | `gradle/libs.versions.toml`, `gradlew`, `gradlew.bat`, `.github/workflows/ci.yml`, `scripts/test_release_preflight.sh` (8 fixtures) | Cloud container does not install NDK/CMake; CI workflow runs NDK lanes on GitHub runners | Closed in source & CI workflow |
| `035–046` | Samsung Galaxy A53 5G acceptance & telemetry export | **PARTIAL** (Software Ready / Hardware `NOT TESTED`) | `DeviceHudExpandedPanel.kt`, `QazDiagnosticsAndRecovery.kt`, `docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md`, `Phase03DeviceAcceptanceReadinessTest` | Requires physical Samsung Galaxy A53 5G hardware | Carry forward as explicit physical-device gate (`KI-01`) |
| `047–064` | Embedded native GGUF inference engine (`libqazllama.so`) | **PARTIAL** (JNI/Kotlin/Tests Integrated / ARM64 `.so` `NOT TESTED` in container) | `app/src/main/cpp/qaz_llama_jni.cpp`, `llama_upstream_pin.cmake`, `NativeLlamaBridge.kt`, `EmbeddedLlamaCppRuntime.kt`, `Phase04EmbeddedLlamaRuntimeTest` | Requires NDK + pinned `ggml-org/llama.cpp` checkout to compile `libqazllama.so` | Reports `UNAVAILABLE` honestly until compiled with NDK (`KI-03`) |
| `065–085` | Beginner Starter Model Installation Center / AI Model Foundry | **PASS** (Pipeline & Tests) / **PARTIAL** (`PIN_REQUIRED*` upstream hashes) | `StarterModelCatalog.kt`, `StarterModelStorage.kt`, `StarterModelDownloadCoordinator.kt`, `StarterModelInstaller.kt`, `QazModelFoundryPanel.kt`, `Phase05StarterModelFoundryTest` | Live Hugging Face commit SHAs & SHA-256 digests remain fail-closed (`PIN_REQUIRED*`) in offline container | Fail-closed by design until live upstream SHA pinning (`KI-04`) |
| `086–100` | Model compatibility, prompt templates (`CHATML`, `TINYLLAMA_ZEPHYR`, `PHI3`), QAZ/Vera integration & benchmarks | **PASS** | `QazLocalInferenceDriver.kt`, `QazPersonaAndMemoryStore.kt`, `QazModelBenchmarkAndTroubleshooting.kt`, `QazAiTaskerSuite.kt`, `Phase06CompatibilityTemplatesAndVeraTest`, `QazAiTaskerAndTerminalThemeModeTest` | Hardware benchmark numbers require physical A53 run | Verified in unit & Robolectric tests |
| `101–112` | Final release docs, artifacts, handoff bundle & version governance | **PASS** | `README.md`, `docs/RELEASE_MANIFEST.md`, `docs/CHANGELOG.md`, `docs/MIGRATION_GUIDE.md`, `docs/BUILD_AND_CI_GUIDE.md`, `scripts/create_handoff_bundle.sh`, `Phase07ReleaseReadinessAndDocsTest` | None | Synchronized to `Beta_Version 1.0` (`versionCode = 21`) |
| `113–144` | Phase 7 Desktop Mode, Workspace Bar, movable icons, presets, icon packs & QAZ bubble | **PASS** (Software & Tests) / **NOT TESTED** (Physical A53 `144`) | `QazPhase7DesktopModels.kt`, `QazPhase7DesktopComponents.kt`, `LinuxDesktopModeLayout.kt`, `AndroidPortraitModeLayout.kt`, `scripts/check_branding_assets.py`, `Phase07AddendumDesktopModeAndBrandingTest` | Task `144` physical handset smoke pass | Verified across Robolectric & branding linter |
| `145–160` | Phase 8 Container Explorer, Hybrid Storage, SAF Mount Health & Plugin Manager (`GemstonePlugin` / `PluginManager`) | **PASS** | `QazHybridStorageEngine.kt`, `QazFileOperationsEngine.kt`, `QazPluginGovernanceEngine.kt`, `GemstonePlugin.kt`, `PluginManager.kt`, `QazFilesPhase8Dialogs.kt`, `PackagesAndPluginsScreens.kt`, `GemstonePluginLifecycleTest` | None | Verified in unit & Robolectric suites |

---

## 2. Phase 8 Tasks `145–160` Detailed Evidence Table

| Task ID | Description | Status | Source & Test Evidence |
|---|---|---|---|
| `145` | DualFiles Container Explorer & L1–L4 tier quota / path-traversal guard | **PASS** | `IsolationPolicyGuard.kt`, `QazHybridStorageEngine.kt`, `DualFilesScreen.kt` |
| `146` | SAF external mount health inspection & revoked-grant recovery banner | **PASS** | `SafWorkspaceRepository.kt`, `DualFilesScreen.kt`, `QazFilesPhase8Dialogs.kt` |
| `147` | Atomic copy/move/rename/trash with conflict resolution policy | **PASS** | `QazFileOperationsEngine.kt`, `QazFilesCoordinator.kt` |
| `148` | Bounded ZIP archive inspect/extract with zip-slip & bomb protection | **PASS** | `QazFileOperationsEngine.kt`, `QazUntrustedInputGuard.kt` |
| `149` | Pre-export boundary disclosure & AES-256-GCM (`QAZBK1`) encrypted backup | **PASS** | `QazEncryptedBackupEngine` in `QazSecurityAndReleaseCenter.kt`, `QazPhase10TrustPanels.kt` |
| `150` | `GemstonePlugin` standard lifecycle interface (`onLoad`, `onUnload`, `onExecute`) | **PASS** | `app/src/main/java/com/example/qaz/core/GemstonePlugin.kt`, `GemstonePluginLifecycleTest.kt` |
| `151` | `PluginManager` dynamic in-process registration & lifecycle state machine | **PASS** | `app/src/main/java/com/example/qaz/core/PluginManager.kt`, `GemstonePluginLifecycleTest.kt` |
| `152` | Zero dynamic `.dex`/`.jar`/`.so` loading enforcement in `PluginManager` & `QazPluginGovernanceEngine` | **PASS** | `PluginManager.kt`, `QazPluginGovernanceEngine.kt`, `QazUntrustedInputGuard.kt` |
| `153–160` | Plugin permission scopes, fault isolation, audit logging, and Package/Plugin UI | **PASS** | `QazPluginGovernanceEngine.kt`, `PackagesAndPluginsScreens.kt`, `QazSecurityAuditLog` |
