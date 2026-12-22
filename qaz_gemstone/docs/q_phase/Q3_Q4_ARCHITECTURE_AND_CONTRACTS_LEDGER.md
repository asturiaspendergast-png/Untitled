# QAZ GEMSTONE — Q3 & Q4 Repository Architecture, Modularization & Shared Contracts Ledger

**Canonical Execution Evidence (`Q3.001`–`Q3.016`, `Q4.001`–`Q4.015`)**

---

## 1. Q3.001 Measured Source Inventory (25 Largest Files & All Production Files Over 800 Lines)

Measured directly from `app/src/main/java` (`152` pre-Q3 production Kotlin files, `92,681` lines):

| Rank | Source Path | Lines | Bytes | Primary Responsibilities & Q3 Collaborator Target |
|---:|---|---:|---:|---|
| 1 | `app/src/main/java/com/example/qaz/viewmodel/QazDesktopViewModel.kt` | 6,805 | 304,866 | Facade retained (`Q3.003`); navigation, terminal lifecycle, and plugin transition rules extracted to `QazViewModelCollaborators` |
| 2 | `app/src/main/java/com/example/qaz/viewmodel/QazTerminalBuiltins.kt` | 2,541 | 133,461 | Facade retained (`Q3.004`); command group taxonomy & platform capability descriptors extracted to `QazTerminalCommandGroups` |
| 3 | `app/src/main/java/com/example/qaz/viewmodel/QazCompanionCoordinator.kt` | 2,179 | 105,711 | Facade retained (`Q3.005`); session spec builder & persona/security boundary guard extracted to `QazCompanionServiceCollaborators` |
| 4 | `app/src/main/java/com/example/qaz/engines/PythonContainerEngine.kt` | 2,062 | 93,001 | Facade retained (`Q3.006`); grammar/builtin manifest & execution budget validator extracted to `QazPythonSubsetCollaborator` |
| 5 | `app/src/main/java/com/example/qaz/ui/TerminalWorkspaceScreen.kt` | 2,059 | 105,351 | Terminal UI (`Q3.007`); terminal session contract separated in `QazTerminalSessionContract` |
| 6 | `app/src/main/java/com/example/qaz/companion/QazBetaPhase9Suite.kt` | 1,866 | 75,558 | Phase 9 suite (`Q3.008`); pure 5-hit invasion & rescue domain rules isolated in `HiddenGemsRuleCollaborator` |
| 7 | `app/src/main/java/com/example/qaz/ui/ShortcutsAndSettingsScreens.kt` | 1,768 | 97,795 | Settings & shortcut editor screens; delegates to `QazMultiPlatformSupportPanel` & `QazBetaPhase9Panels` |
| 8 | `app/src/main/java/com/example/qaz/ui/QazBetaPhase9Panels.kt` | 1,578 | 83,459 | Phase 9 Settings cards & previews; standalone Ocarina Studio extracted to `QazBubbleOcarinaScreen.kt` |
| 9 | `app/src/main/java/com/example/qaz/companion/OfflineModelInspector.kt` | 1,563 | 68,542 | GGUF inspector (`Q3.009`); pure byte-header & template family collaborator extracted to `GgufHeaderAndTemplateCollaborator` |
| 10 | `app/src/main/java/com/example/qaz/ui/DualFilesScreen.kt` | 1,475 | 73,862 | Dual-pane file manager (`Q3.010`); read-only preview vs explicit Python run gate verified in `DualFilesPreviewPolicyCollaborator` |
| 11 | `app/src/main/java/com/example/qaz/ui/QazCompanionOverlay.kt` | 1,405 | 76,843 | Companion overlay UI shell |
| 12 | `app/src/main/java/com/example/qaz/ui/DesktopShellScreen.kt` | 1,383 | 70,837 | Desktop shell (`Q3.011`); Mobile vs Desktop icon drag boundary verified in `MobileDesktopBoundaryEvaluator` |
| 13 | `app/src/main/java/com/example/qaz/ui/LinuxAppsSuiteScreen.kt` | 1,326 | 71,768 | Rootless Linux utility workbench |
| 14 | `app/src/main/java/com/example/qaz/ui/MediaPlayerScreen.kt` | 1,311 | 71,625 | QAZ Media Studio / SkullGems UI |
| 15 | `app/src/main/java/com/example/qaz/engines/QazMediaEngine.kt` | 1,278 | 50,407 | Audio synthesis & media playback engine |
| 16 | `app/src/main/java/com/example/qaz/core/QazFileOperationsEngine.kt` | 1,274 | 52,959 | Safe file coordinator with canonical path & symlink checks |
| 17 | `app/src/main/java/com/example/qaz/ui/QazDesktopRoot.kt` | 1,265 | 68,892 | Root route graph & overlay host (`Q3.011`) |
| 18 | `app/src/main/java/com/example/qaz/companion/LocalLlmBridge.kt` | 1,199 | 56,928 | Local 127.0.0.1 loopback & GGUF profile bridge |
| 19 | `app/src/main/java/com/example/qaz/ui/QazEmoticonPack.kt` | 1,172 | 57,950 | Vector emoticon & mood expression renderer |
| 20 | `app/src/main/java/com/example/qaz/ui/QazCompanionPhase6Panels.kt` | 1,134 | 60,732 | Benchmark, troubleshooting & runtime selector panels |
| 21 | `app/src/main/java/com/example/qaz/ui/QazBubbleOcarinaScreen.kt` | 1,097 | 54,917 | Dedicated full-screen QAZ Bubble Ocarina Studio |
| 22 | `app/src/main/java/com/example/qaz/companion/QazLocalInferenceRuntime.kt` | 1,075 | 48,989 | Embedded vs Loopback runtime contracts & memory/thermal planner |
| 23 | `app/src/main/java/com/example/qaz/ui/QazHiddenGemsLiveOverlay.kt` | 1,064 | 52,005 | Isolated Hidden GEMS Shuttle Arcade overlay |
| 24 | `app/src/main/java/com/example/qaz/ui/QazAiTaskerPanel.kt` | 1,041 | 49,782 | Local rule & workflow automation UI |
| 25 | `app/src/main/java/com/example/qaz/engines/CppSandboxEngine.kt` | 1,033 | 44,005 | C++ inspection & sandbox helper engine |
| 26 | `app/src/main/java/com/example/qaz/data/QazRoomGeneratedImpl.kt` | 1,002 | 45,760 | Deterministic Room v2 implementation for headless build stability |
| 27 | `app/src/main/java/com/example/qaz/ui/QazVitaFolderBubble.kt` | 967 | 48,322 | QAZ Folder Orb & medallion renderer |
| 28 | `app/src/main/java/com/example/qaz/messenger/QazStickerPackEngine.kt` | 965 | 40,032 | Enamel pin & sticker pack registry |

---

## 2. Q3.002 Decomposition Trigger & Q3.014 Dependency Direction Rules

1. **Decomposition Trigger (`Q3.002`):** Files exceeding `800–1,000` lines are candidates for collaborator extraction when they mix multiple responsibilities (e.g., UI rendering + domain rules + persistence). Cohesive files under `800` lines are never split arbitrarily. Public facade classes remain intact so existing UI routes and tests never break.
2. **Dependency Direction Rules (`Q3.014`):**
   - `com.example.qaz.contracts` (Pure Domain & Shared Contracts): **Zero** imports from `android.*`, `androidx.compose.*`, `androidx.activity.*`, `androidx.documentfile.*`, or `com.example.qaz.ui.*`. Verified automatically by `Phase10QPhase3And4ArchitectureContractsTest`.
   - `com.example.qaz.modular` (Extracted Domain Collaborators): Pure Kotlin domain collaborators testable on the JVM without launching an Android `Activity` or Compose tree.
   - `com.example.qaz.platform.android` (Android Platform Adapters): Bridges `com.example.qaz.contracts` to Android `Context`, `QazTerminalHome`, `QazDatabase` (Room schema v2), `NativePty`, and `QazAudioEngine`/`QazHapticEngine`.
3. **Script Modularization (`Q3.012`):** `scripts/handoff_doc_builder.py` (previously 404 lines) is decomposed into `scripts/docs/source_inventory.py`, `scripts/docs/formatters.py`, and `scripts/docs/dossier_content.py`, with `scripts/handoff_doc_builder.py` preserved as the thin CLI entrypoint.

---

## 3. Q3.015 Code Ownership & Module Contract Index

| Package / Module | Purpose | Public API Entry Points | Allowed Dependencies | Persistent Data Owned | Verification Suite |
|---|---|---|---|---|---|
| `com.example.qaz.contracts` | Platform-neutral domain models, capability negotiation & service interfaces (`Q4.002`–`Q4.004`) | `QazAppIdentityContract`, `QazCapabilityNegotiator`, `QazFilesystemGatewayContract`, `QazTerminalSessionGatewayContract`, `QazPermissionGatewayContract` | Kotlin stdlib only (zero `android.*` / `androidx.compose.*`) | None (pure contracts) | `Phase10QPhase3And4ArchitectureContractsTest` |
| `com.example.qaz.modular` | Extracted Q3 collaborators for ViewModel, Terminal builtins, Companion, Python subset, GGUF header & UI/game rules (`Q3.003`–`Q3.011`) | `DesktopNavigationReducer`, `PluginLifecycleCollaborator`, `QazTerminalCommandGroups`, `GgufHeaderAndTemplateCollaborator`, `QazPythonSubsetCollaborator`, `MobileDesktopBoundaryEvaluator`, `HiddenGemsRuleCollaborator` | `contracts`, `model`, `companion` data types | None (pure state reducers & validators) | `Phase10QPhase3And4ArchitectureContractsTest` |
| `com.example.qaz.platform.android` | Android adapters implementing Q4 contracts over SAF, Room v2, `/system/bin/sh` + JNI PTY, and audio/haptics (`Q4.005`, `Q4.008`) | `AndroidFilesystemGatewayAdapter`, `AndroidTerminalSessionGatewayAdapter`, `AndroidPermissionGatewayAdapter`, `AndroidAudioHapticsGatewayAdapter` | `contracts`, `core`, `data`, `terminal`, Android SDK | Delegates to `qaz_gemstone_workspace.db` (v2) & `filesDir/qaz_home` | `Phase10QPhase3And4ArchitectureContractsTest` |
| `scripts/docs/*` + `scripts/handoff_doc_builder.py` | Modular Python 3 stdlib handoff audit, OOXML `.docx`, and PDF 1.4 builders (`Q3.012`) | `collect_source_audit`, `write_minimal_docx`, `write_minimal_pdf`, `main` | Python 3 standard library only | `build/handoff/*` | `scripts/create_handoff_bundle.sh` & `Phase10QPhase3And4ArchitectureContractsTest` |

---

## 4. Q4 Cross-Platform Toolchain Lock, Shared-vs-Adapter Matrix & Reversible Migration Plan (`Q4.001`–`Q4.015`)

- **Android Entry Point Preserved (`Q4.001`, `Q4.008`):** `:app` remains the production `com.android.application` module (`applicationId = "com.aistudio.qazgemstone.kxmpzq"`, `namespace = "com.example"`, Room `SCHEMA_VERSION = 2` with `MIGRATION_1_2` untouched).
- **Semantic Contract Version (`Q4.011`):** `QazPlatformNeutralContracts.CONTRACT_API_VERSION = "1.0.0"` (decoupled from marketing `Beta_Version 1.0` and Android `versionCode = 24`).
- **Explicit Capability Negotiation (`Q4.012`):** `QazCapabilityNegotiator` evaluates `NATIVE_POSIX_PTY`, `EMBEDDED_GGUF_JNI`, `SCOPED_DOCUMENT_GRANTS`, `LOCAL_LOOPBACK_AI`, `TOUCH_AND_BREATH_OCARINA`, and `DESKTOP_WINDOW_SNAP` per target platform and CPU ABI (e.g., marking `EMBEDDED_GGUF_JNI` unavailable on 32-bit `armeabi-v7a` and `WEB_PWA` with safe fallback explanations).
- **Reversible Migration Plan (`Q4.015`):** Because `com.example.qaz.contracts` and `com.example.qaz.modular` are additive and wrapped by `com.example.qaz.platform.android` without altering Room tables or DataStore keys, any extraction step can be rolled back without losing Android user data.
