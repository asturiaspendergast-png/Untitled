# QAZ GEMSTONE — Changelog

## Phase 10.2 — Folder Theme Overrides, CI/Preflight Tooling, Build Playbook & Software Release Gates (`versionCode = 16`, `versionName = "16.0"`)
- **Per-Folder Icon Family & Ambient Tint (`QazModels`, `QazPreferencesRepository`, `QazVitaFolderBubble`, `QazDesktopRoot`, `QazDesktopViewModel`)**: Added `QazFolderThemeRegistry` persisted in DataStore (preserving Room `SCHEMA_VERSION = 2`) with per-folder `Auto` / `Holo Coin` / `Classic Tile` icon family overrides (`087`) and a subtle derived radial ambient tint + toggle (`088`) inside `QazFolderExpandedOverlay`.
- **Reproducible CI, Preflight Validation & Asset Contact Sheet (`.github/workflows/ci.yml`, `scripts/release_preflight.sh`, `scripts/generate_asset_contact_sheet.py`, `docs/BUILD_AND_CI_GUIDE.md`)**: Added dual-lane CI workflow (`kotlin_fallback_and_policy` + `native_pty_ndk_lane`), secret/Termux/manifest/archive preflight script, asset contact sheet generator (`docs/ASSET_CONTACT_SHEET.html` covering 43 assets), and canonical build/tag/evidence guide (`001`, `007`–`012`, `015`, `040`, `043`–`050`, `142`), while keeping physical Samsung Galaxy A53 5G, hardware ARM64 NDK PTY, and external release-signing gates honestly unflagged.
- **Automated Verification (`Phase81FolderThemesLifecycleAndReleaseGatesTest.kt` + Full Suite)**: Added tests for folder icon family/ambient tint customization, disabled network parity, process/DB restoration with indexed model state, low-storage advisory handling, responsive compact/medium/expanded containers, and TalkBack semantics. Verified `compile_applet`, `bash scripts/release_preflight.sh`, and **213 / 213** unit & Robolectric tests passing across **35** suites (`0` failures, `0` errors, `0` skipped).

---

## Phase 10.1 — Hardened Offline Default, Authorized Wireless/Remote Debug Release & Crash-Detecting Bootloader Recovery Terminal (`versionCode = 16`, `versionName = "16.0"`)
- **Hardened Default & Session-Authorized Wireless/Remote Release (`QazPreferencesRepository`, `QazSecurityAndReleaseCenter`, `IsolationPolicyGuard`, `QazTerminalBuiltins`, `QazPhase10TrustPanels`, `QazDesktopViewModel`)**: Enabled Strict Offline-Only Mode by default (`offlineOnlyMode = true`) while keeping `127.0.0.1` loopback services active, workspace tier canonical/symlink checks enforced, and dynamic executable files (`.so`/`.dex`/`.jar`/`.apk`) blocked directly across `IsolationPolicyGuard.writeFileText`. Added an in-app explicitly authorized **Wireless, Bluetooth & Remote Debug Release** session toggle (`WirelessDebugAuthorization`, locked on every launch and revoked when Strict Offline-Only is re-enabled) with granular scopes for `qaz-wireless`, `qaz-bt-debug`, `qaz-remote`, and remote `qaz-curl`/`qaz-dns`/`qaz-tls`/`qaz-audit`/`qaz-ping`, plus zero-permission Android Wi-Fi, Bluetooth, and Wireless ADB settings launchers (maintaining 100% least-privilege manifest audit pass).
- **Crash-Detecting Bootloader Splash & Prioritized Recovery Terminal (`MainActivity`, `QazDiagnosticsAndRecovery`, `StitchReaperBootOverlay`, `QazDesktopViewModel`, `QazDesktopRoot`)**: Installed a chained uncaught exception handler (`QazBootRecoveryManager`) and startup error hook that writes a sanitized crash marker (`diagnostics/last_boot_crash.json`). On reload after a crash, `StitchReaperBootOverlay` forces display, pauses auto-entering Desktop, surfaces the crash banner, and prioritizes **Boot Recovery Terminal (Priority) ▸** first—preloading the crash report, 4-tier health status, and diagnostic/file-management commands (`qaz-crash-log`, `qaz-diag`, `ls`, `cd`, `cat`, `qaz-tier`), plus a normal-boot **Boot Terminal ▸** option and a safe **Test Bootloader Crash Recovery** drill in Settings.
- **Automated Verification (`Phase80WirelessReleaseAndBootRecoveryTest.kt` + Full Suite)**: Verified `compile_applet` and **210 / 210** unit & Robolectric tests passing across **34** suites (`0` failures, `0` errors, `0` skipped).

---

## Phase 10.0 — Phase 10: Security, Privacy, Verification, Release & Long-Term Maintenance (`451–500`, `versionCode = 16`, `versionName = "16.0"`)

### Tier Isolation Hardening, Untrusted Input Guards, Cryptography & Offline-Only Enforcement
- **`IsolationPolicyGuard`, `QazLocalInferenceRuntime`, `OfflineModelInspector` & `QazSecurityAndReleaseCenter`**: Added explicit app-level logical isolation disclosure (`APP_LEVEL_ISOLATION_DISCLOSURE`), blocked NUL/control characters, backslashes, percent-encoded traversal sequences (`%2e`/`%2f`/`%5c`/`%00`/`%25`), and POSIX symlink ancestor escapes even on non-existent child targets, and added fail-closed `evaluateCrossTierOperation` allowlist enforcement. Hardened `LoopbackEndpointValidator` against URL userinfo authority spoofing (`http://127.0.0.1@evil.com:8080`) and control characters. Added `QazUntrustedInputGuard` blocking dynamic `.so`/`.dex`/`.jar`/`.apk` files, enforcing iterative stack-safe JSON depth/size limits in `OfflineModelInspector` and ZIP-bundle parsing, and constant-time SHA-256 verification. Added `QazEncryptedBackupEngine` (`AES-256-GCM` + `PBKDF2WithHmacSHA256` 120k iterations, `QAZBK1` AAD envelope, passphrase never written to disk), bounded atomic `QazSecurityAuditLog` in Tier 1 `diagnostics/security_audit.json`, and `QazManifestSecurityAuditor` verifying least-privilege permissions and Play Creator Program compliance.
- **`QazPreferencesRepository`, `QazTerminalBuiltins`, `QazCommandRegistry`, `QazCompanionCoordinator`, `QazPersonaAndMemoryStore`, `QazDiagnosticsAndRecovery`, `QazPhase10TrustPanels`, `ShortcutsAndSettingsScreens`, `QazDesktopRoot` & `QazDesktopViewModel`**: Added persisted Strict Offline-Only Mode (`offlineOnlyMode`) that blocks non-loopback `qaz-curl`/`qaz-dns`/`qaz-tls`/`qaz-audit` while permitting `127.0.0.1` loopback and `qaz-trust`; confirmed **Delete Selected Model** and **Delete All Local AI Data** wipes; Pre-Export Privacy Notice before exporting redacted support bundles (explicitly setting `chatTranscriptsIncluded = false` and `modelWeightsIncluded = false`); encrypted `.qazbk1` workspace backup export; and the Settings Trust Center panels (**Privacy Inventory**, **Offline Capability Matrix**, **Security Audit Trail**, **Known Issues**, **Recovery & 5-Stage Model Guide**, and **Release & Native Library Audit**).

### Release Documentation, Archive Mapping & Automated Verification
- **Published Canonical Docs**: Added [`docs/RELEASE_MANIFEST.md`](./RELEASE_MANIFEST.md), [`docs/MIGRATION_GUIDE.md`](./MIGRATION_GUIDE.md), [`docs/HISTORICAL_BACKLOG_MAPPING.md`](./HISTORICAL_BACKLOG_MAPPING.md), and [`docs/KNOWN_ISSUES_AND_RECOVERY.md`](./KNOWN_ISSUES_AND_RECOVERY.md); froze the 500-item owner/dependency/status ledger in [`docs/QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md`](./QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md) while keeping physical Galaxy A53 5G (`489`, `402`, `303`, `257`, `263`) and external release-key signing (`490`) gates honestly `[ ]`.
- **Automated Verification (`Phase79Phase10SecurityPrivacyAndReleaseTest.kt` + Full Suite)**: Verified `compile_applet` and **204 / 204** unit & Robolectric tests passing across **33** suites (`0` failures, `0` errors, `0` skipped), covering path-traversal/symlink fuzzing, manifest least-privilege auditing, Strict Offline-Only blocking, parser fuzzing & DCL rejection, AES-256-GCM backup tamper tests, AI data deletion/wipe, end-to-end `127.0.0.1` SSE streaming & negative `INDEXED` runtime state, cross-phase regressions, and Compose Trust Center UI flows.

---

## Phase 9.0 — Phase 09: Performance, Power, Telemetry, Accessibility & Device Adaptation (`401–450`, `versionCode = 16`, `versionName = "16.0"`)

### Adaptive Performance, Memory Budgets, Thermal Policy & Frame Telemetry
- **`QazAdaptivePerformanceEngine`, `QazFrameTelemetryAndA11y`, `DeviceTelemetryRepository`, `QazThemePackageManager` & `QazDesktopViewModel`**: Added device capability detection (`AdaptiveRenderPreset`: `AUTO` / `QUALITY` / `BALANCED` / `BATTERY_SAVER`), `DisplaySizeClass` (`COMPACT` / `MEDIUM` / `EXPANDED`), dynamic blur-vs-gradient fallback (`reduceTransparency`, API < 31, low RAM, thermal pressure), 60 Hz vs high-refresh frame-pacing targets, API 29+ `PowerManager.OnThermalStatusChangedListener` with periodic-poll fallback (`isThermalCallbackActive`), idle telemetry backoff, optional background terminal polling reduction, thermal scaling for audio visualizer, bubble motion, and offline AI generation, dynamic `QazBubbleAssetCache` memory-budget resizing + off-page bitmap pruning (`retainVisibleKeys`), pre-load RAM/storage/low-battery advisories before model loads, archive extractions, and snapshot restores, live active workload summary, and bounded per-surface frame-timing telemetry (`DESKTOP`, `FOLDER`, `TERMINAL`, `EDITOR`, `MESSENGER`, `COMPANION`, `MEDIA`).
- **Redacted Local Diagnostics & Honest Disclosures**: Added one-tap privacy-redacted local status summary (excluding private paths, tokens, and chat text), Samsung One UI / Galaxy A53 5G vs emulator verification matrix, and per-feature Android OS limitation disclosures (storage boundaries, network, battery/thermal, terminal `/system/bin/sh`, offline AI).

### Accessibility, Responsive Adaptation & Terminal Ergonomics
- **`QazPhase9AdaptationPanels`, `PowerManagerScreen`, `DeviceHudExpandedPanel`, `DeviceHudCards`, `ShortcutsAndSettingsScreens`, `TerminalWorkspaceScreen`, `QazPreferencesRepository` & `QazDesktopRoot`**: Added adaptive render presets, live workload & memory-budget cards, per-feature disclosure cards, and redacted status copy in Power Manager; capability & frame telemetry cards in System HUD (`DEVICE`/`HEALTH`); persisted `reduceTransparency`, `oneHandedMode`, `colorBlindSafeBadges` (`AccessibleStatusLevel` shape+text badges), `terminalLineSpacingExtraSp`, `terminalHighContrast`, `reduceBackgroundTerminalPolling`, explicit no-haptics default (`hapticsEnabled = false`), keyboard focus rings (`Modifier.qazKeyboardFocusRing`), and `QazAccessibilityAuditor` (`1.0x`–`1.5x` font-scale and 48 dp touch-target checks) in Settings; and responsive one-handed/compact-height layout + high-contrast line-spacing rendering in `TerminalWorkspaceScreen`.
- **Automated Verification (`Phase78Phase9PerformancePowerAndA11yTest.kt` + Full Suite)**: Verified `compile_applet` and **197 / 197** unit & Robolectric tests passing across **32** suites (`0` failures, `0` errors, `0` skipped). Physical Samsung Galaxy A53 5G hardware profiling item `402` remains honestly `[ ]` (`NOT TESTED` on physical hardware).

---

## Phase 8.0 — Phase 08: Files, App Library, SAF, Project Mirror & Extension Boundaries (`351–400`, `versionCode = 16`, `versionName = "16.0"`)

### Files, SAF Boundaries, Batch Operations, Trash, Archives & Portable Workspace Snapshots
- **`QazFileOperationsEngine`, `QazFilesPhase8Dialogs`, `DualFilesScreen` & `QazDesktopViewModel`**: Added active storage-boundary indicators across App Sandbox L1–L4 and Android SAF mounts, SAF mount health inspection (`HEALTHY`, `NO_MOUNT`, `REVOKED_OR_EXPIRED`) with one-tap re-grant recovery, conflict policies (`Keep Both`, `Overwrite`, `Skip`), cancellable/retryable transfer queue, 32 KB streaming SHA-256 checksums, persisted operation history, 14-day soft-delete Trash with restore/empty, multi-select batch Copy/Move/Rename/Zip/Trash with Undo, hardened ZIP create/preflight/extract (blocking path traversal, canonical duplicate paths, zip-bomb ratios, entry/size limits, and manifest count mismatches), safe previews (bounded log tail, structured JSON/XML/YAML/Markdown/code preview, media metadata guard, read-only Hex/ASCII inspector, 512 KB truncation guard), persisted bookmarks, type & hidden-file filters, landscape dual-pane cross-volume transfer dock, Open Terminal Here, cancellable folder-size calculation, and Tier 1–4 soft quota diagnostics.
- **`QazWorkspaceSnapshotAndMirrorEngine` & `QazPreferencesRepository`**: Implemented portable `qaz-workspace-snapshot-v1` `.zip` backup, dry-run preflight preview, and restore covering Room tables (`desktop_apps`, `desktop_folders`, `plugin_states`, `volume_mounts`), preferences, and Tier 2/3/4 workspace files with SHA-256 verification, Room schema-version gating, and no silent local file overwrite.

### Project Mirror, App Library, Shortcut Validation & Plugin Governance
- **`QazWorkspaceSnapshotAndMirrorEngine` & `QazWorkbenchDialogs`**: Expanded the Project Mirror source tree (`settings.gradle.kts`, `docs/README_MIRROR.md`, `app/src/main/cpp/qaz_runtime_bridge.cpp`), added mirror path + content search, Edit/Diff/Preview/Integrity modes, SHA-256 project integrity reports, full/subfolder ZIP export, staged `.qazpatch.json` bundles with author notes and target version, and explicit APK immutability enforcement (`modifiesInstalledApk = false`, `externalBuildRequired = true`).
- **`QazPluginGovernanceEngine`, `QazAppLibraryOverlay`, `AndroidAppsPlacePanel`, `PackagesAndPluginsScreens` & `QazDesktopRoot`**: Added `All`/`Installed`/`Available`/`Pinned`/`Hidden` state filters, Hide/Unhide persistence, and capability badges (`QAZ Core Module`, `Android Intent`) in App Library; inline URI scheme validation (`http`/`https`/`geo`/`tel`/`mailto` only; blocking `javascript:`, `file:`, `content:`, `intent:`) for custom shortcuts; App Launch Recovery modal returning safely to Desktop; Package Provenance dialog (`zeroDynamicCodeLoading`, SHA-256 manifest digest); and declarative QAZ-owned Plugin Governance manifests with SHA-256 verification, pre-enable capability review confirmation, Reset Defaults, Rollback, and persisted plugin audit log.
- **Automated Verification (`Phase77Phase8FilesMirrorAndExtensionsTest.kt` + Full Suite)**: Verified `compile_applet` and **188 / 188** unit & Robolectric tests passing across **31** suites (`0` failures, `0` errors, `0` skipped), including SAF revocation tests, archive/preview hardening tests, clean-install snapshot recovery drill, and Compose UI verification across DualFiles, App Library, Plugin Manager, Package Provenance, and Project Mirror.

---

## Phase 7.6 — Phases 01–07 Hardening, Bug Fixes & Targeted Upgrades (`versionCode = 16`, `versionName = "16.0"`)

### Core Stability, Security & Diagnostics Hardening
- **`QazDiagnosticsAndRecovery`, `SettingsScreen` & `QazTerminalBuiltins`**: Added `QazCorruptJsonRecovery.quarantineIfCorrupt` across `LocalLlmBridge`, `OfflineModelInspector`, `QazMessengerStore`, `QazStickerPackEngine`, `VimRecoveryManager`, and error logs so corrupted JSON files quarantine safely instead of crashing or silently losing recovery evidence. Added consent-gated `QazCrashAndErrorRecorder` (redacting secrets, emails, and private paths), `QazComplianceAndSbomCatalog` (`INTERNET` & `ACCESS_NETWORK_STATE` audit + 10-entry SBOM), `QazDiagnosticsBundleExporter` (excluding Messenger/AI chat logs by default), Settings Diagnostics/SBOM panel, and `qaz-diag` / `qaz-sbom` CLI commands.
- **Engine & Concurrency Fixes**: Blocked loopback HTTP redirects and bounded stream reads in `LocalLlmBridge` and `OfflineModelInspector` (plus `BoundedReader` integer-overflow fix and GGUF KV/tensor caps); added `DECSC`/`DECRC` (`ESC 7/8`), `CSI s/u`, `ICH`/`DCH` (`CSI @`/`P`), and wide CJK/combining display-column mapping in `QazVtTerminalEmulator`; added closed-state guards, transactional `mv`, and `chmod` in `QazHybridStorageEngine`; upgraded `QazLanguageAndWorkbenchEngine.computeUnifiedDiff` to LCS hunk diffing; fixed Vim `:w`/`:q!`/`:s` buffer sync, package `upgradeAll` rollback snapshots, reverse-history chip cursor insertion, `QazBubbleAssetCache` `inSampleSize` downsampling, and physics lifecycle cleanup in `QazScreensaverOverlay` / `QazInteractiveBubbleArena`.

### Targeted Phase 02 & Phase 03 Desktop/Window Upgrades
- **`QazVitaFolderBubble`, `DesktopShellScreen`, `QazWindowManagerHelper`, `FreeformWindowStage` & `QazThemeStudioOverlay`**: Added `Duplicate Quick Tile` folder menu action, adjustable 48/60/72 dp bubble scale preserving folder preview geometry, wide-screen Edit Mode snap-to-grid alignment guides with persisted `gridX`/`gridY` positioning, window grouping (`Workspace` / `Dev` / `Media`) + recent-windows tray with group minimize/restore and minimized-window restore chips, and an interactive **All 6 Materials Side-by-Side Comparison Strip** inside `QazThemeStudioOverlay`.
- **Automated Verification (`Phase76Phases1To7HardeningAndUpgradesTest.kt` + Full Suite)**: Verified `compile_applet` and **181 / 181** unit & Robolectric tests passing across **30** suites (`0` failures, `0` errors, `0` skipped). Physical Samsung Galaxy A53 5G and NDK/CMake hardware acceptance gates remain `NOT TESTED`.

---

## Phase 7.0 — Phase 07: Terminal, Language Framework, Editor & Development Workbench (`301–350`, `versionCode = 16`, `versionName = "16.0"`)

### VT/ANSI Emulator, Secrets Redaction, Safety Guards & Ergonomic Shell UI
- **`QazVtTerminalEmulator`, `TerminalSecretsRedactor`, `TerminalSafetyInspector`, `TerminalWorkspaceScreen` & `QazWorkbenchDialogs`**: Added dual primary/alternate screen buffers (`CSI ?1049h/l`, `?47h/l`), cursor positioning (`H/f/A/B/C/D/E/F/G`), cursor visibility (`?25h/l`), scroll regions (`CSI top;bot r`), erase-line/display (`K/J`), configurable scrollback cap, resize clamping, and wide Unicode / combining mark / emoji width helpers. Added secrets-safe transcript export preview (masking Bearer tokens, API keys, PEM private keys, credential assignments, and sandbox paths), multiline paste guard dialog, destructive command confirmation preview (`rm`, `qaz-rescue --reset`, `chmod 777`, `pkg-remove`, `dd`), hardware keyboard shortcuts (`Ctrl+T/W/F/R/B`, `Up/Down`), customizable programmer symbol deck + horizontal trackpad cursor scrubber, closed-tab restore, honest `/system/bin/sh (Not GNU Bash)` banner chip, offline command reference + 5 runnable lessons, and `QazCommandRegistry` origin classification (`QAZ_BUILTIN` vs `ANDROID_SYSTEM_BIN_SH`).

### Language Adapters, Cancellable Python Boundaries, Multi-Buffer Vim IDE & Immutable APK Mirror
- **`QazLanguageAndWorkbenchEngine`, `PythonContainerEngine`, `VimEngine`, `VimEditorScreen`, `PackagesAndPluginsScreens` & `QazDesktopViewModel`**: Added the 6-language adapter registry (Python, C++20, Kotlin, Shell, JSON/YAML/XML Config, Markdown), live `qaz-probe` workbench capability audit, `qaz-py --caps` report, `qaz-lessons`, `qaz-docs`/`man`, `qaz-redact`, `qaz-mirror`, editable `ProjectTaskPreset` runner, Phone-vs-Host matrix, and Tier 3 `mirror_work` unified diff + `.qazpatch.json` exporter explicitly preserving APK immutability (`modifiesInstalledApk = false`). Upgraded `PythonContainerEngine` with honest `"QAZ Python-Compatible Subset (Not CPython)"` labeling, `AtomicBoolean` cooperative cancellation (`Stop` button), 3,000ms wall-clock timeout, and 64KB stdout cap. Upgraded `VimEngine`/`VimEditorScreen` with multi-file buffer tabs, `.qaz_vim_recovery.json` unsaved recovery banner, collapsible file tree & offline symbol search/completion, split reference view, per-language capability badges, and token-aware highlighting across JSON, YAML, XML, Markdown, Shell, Kotlin, Python, and C++. Added Package Manager SHA-256 transaction preview and rollback. Native ARM64 NDK PTY test item `303` remains honestly `[ ]` (`NOT TESTED` without NDK/hardware).
- **Automated Verification (`Phase75Phase7TerminalWorkbenchTest.kt`)**: Added comprehensive unit and Compose UI tests verifying VT/UTF-8 handling, redaction, safety modals, Python cancellation/limits, Vim recovery/symbols, mirror patch immutability, and terminal UI ergonomics.

---

## Phase 6.10 — Original Terminal Multiplexing, Linux App Suite & Bubble Slingshot Screensaver (`versionCode = 16`, `versionName = "16.0"`)

- **Original QAZ Terminal & Expanded Linux Suite (`TerminalWorkspaceScreen`, `LinuxAppsSuiteScreen`)**: Expanded terminal tabs/profiles, 6 color themes, 256/TrueColor ANSI parsing, single/horizontal/vertical/quad splits, broadcast mode, regex search, bookmarks, compact hacker deck, and additional native-style Linux utility tools inside the QAZ Linux Suite.
- **Interactive QAZ Companion Bubble Slingshot & `Screensaver Arcade` (`QazCompanionBubbleOverlay`, `QazScreensaverOverlay`, `SettingsScreen`)**: Made the floating QAZ bubble draggable with edge bounce physics when unlocked, added hold-and-pull slingshot launch with a `00–100` power meter, and added an unlockable Android Easter-egg style `Screensaver Arcade` accessible from About/Kernel/Build taps and Settings.

---

## Phase 6.0 / 6.11 — Phase 06: Offline AI, GGUF Runtime Lifecycle & QAZ Companion (`251–300`, `versionCode = 16`, `versionName = "16.0"`)

- **`QazLocalInferenceRuntime`, `QazPersonaAndMemoryStore`, `QazCompanionPhase6Panels`, `QazCompanionCoordinator` & `LocalLlmBridge`**: Implemented `LocalInferenceRuntime` / `LoopbackLocalInferenceRuntime`, honest separation of `Indexed`, `Runtime Ready`, `Loading`, `Generating`, `Unavailable`, and `Error` lifecycle states, `QazRuntimeCapabilityMatrix`, RAM/file-size warnings, auto-unload + thermal/battery throttling, stop sequences/sampling parameters, passive chat-template validation, versioned Vera Bishop/QAZ personas, context budget & telemetry field toggles, opt-in encrypted local retention, local document citations, license acceptance & SHA-256 integrity rechecks, and strict offline-first zero silent cloud fallback. Hardware/linked-NDK items `257` & `263` remain unchecked.
- **Automated Verification (`Phase72OfflineAiRuntimeAndCompanionTest.kt`)**: Verified offline loopback streaming, cancellation, capability matrix, template validation, persona budget, and Compose Companion UI tests.

---

## Phase 6.9 — Phase 05: Animated Emoticons, Enamel Pin Stickers, Reactions & Companion Expression (`201–250`, `versionCode = 16`, `versionName = "16.0"`)

### End-to-End Sticker Engine, Studio & ViewModel Wiring
- **`QazStickerPackEngine`, `QazEmoticonPack`, `QazStickerStudioDialogs`, `QazMessengerStore`, `MessengerScreen`, `QazCompanionOverlay`, `QazDesktopViewModel` & `QazDesktopRoot`**: Completed and wired all 50 Phase 05 items (`201–250`) end-to-end across Portrait and Linux floating windows. Added atomic JSON persistence for `sticker_packs.json` and `channels.json`, loaded `stickerState` on bootstrap, wired per-channel animation toggles, quiet-safe sticker & reaction no-sound gating, Favorites/Recents tracking, persisted `stickerPackId`/`stickerPackVersion` + Markdown alt-text export, Creator category selection + `48dp` accessible Studio controls, generation-safe rapid-tap and `ON_PAUSE`/`ON_STOP` background cancellation in `QazAnimatedSticker`, single-play arrival tracking in Messenger/Companion feeds, distinct `REVEAL` vs `TAP` picker preview states, and telemetry-backed transparent `QazCompanionExpressionMapper` + optional milestone unlocks (`FIRST_DISPATCH`, `REACTION_SPARK`, `PACK_ARTISAN`, `COMPANION_SYNC`).
- **Automated Verification (`Phase71StickersReactionsAndExpressionTest.kt` + Full Suite)**: Expanded verification with end-to-end `QazDesktopViewModel` persistence/milestone/no-sound tests and `Lifecycle.Event.ON_PAUSE` cancellation tests; verified `compile_applet` and **139 / 139** unit & Robolectric tests passing across **25** suites (`0` failures, `0` skipped).

---

## Phase 6.8.1 — Bootloader Splash Remaster & Offline Phi-3 GGUF Bridge/Drivers (`versionCode = 16`, `versionName = "16.0"`)

### Startup / Bootloader Splash & Load Bar Fixes
- **`StitchReaperBootOverlay`, `QazDesktopRoot`, `DesktopShellScreen`, `QazDesktopViewModel` & `themes.xml`**: Eliminated splash/overlay stacking by setting `#000000` launch window bars, hiding `QazMotionInspectorOverlay` while booting, gating Stage A desktop load reveal on `!bootOverlayVisible`, and preventing async `bootstrapEnvironment()` from re-opening a dismissed boot screen (`bootDismissedThisSession`). Replaced the jagged crest cutout + duplicate octagon + oversized sweep box with clean `stitchreaper_os_logo` + soft radial edge feathering and a custom strictly-clipped Canvas load bar (`<= 28dp` glint). Removed Material 3 stop-indicator dots/gaps (`gapSize = 0.dp`, `drawStopIndicator = {}`) across boot, companion, system widget, and Linux suite progress bars.

### Offline AI LLM (`phi-3-mini-4k-instruct-q4_k_m.gguf`) Loopback Drivers & Diagnostics
- **`QazLocalInferenceDriver`, `LocalLlmBridge`, `OfflineModelInspector`, `QazCompanionCoordinator`, `QazCompanionDriverPanel` & `QazTerminalBuiltins`**: Fixed offline Phi-3 GGUF loopback inference by raising CPU read timeout from 8s to 90s (configurable 60s/90s/150s), adding `/v1/chat/completions`, `/completion` (with Phi-3 `<|system|>`/`<|user|>`/`<|assistant|>`/`<|end|>` formatting + stop sequences), `/api/chat`, and `/api/generate` drivers, multi-port loopback auto-scan (`:8080`, `:11434`, `:1234`, `:8000`), live bridge self-test with `tok/s` + latency telemetry, 12 MB / 512-key GGUF metadata scanning, honest driver diagnostics (Play-compliant zero-DCL disclosure), collapsible `"Drivers & Phi-3"` panel with copyable `llama-server` / USB `adb reverse` / `ollama` recipes, and terminal commands (`qaz-llm phi3`, `qaz-llm driver`, `qaz-llm scan-ports`, `qaz-llm selftest`).
- **Automated Verification (`Phase71BootSplashAndPhi3BridgeTest.kt` + Full Suite)**: Verified `compile_applet` and **137 / 137** unit & Robolectric tests passing across **25** suites (`0` failures, `0` skipped).

---

## Phase 6.8 — Phase 04: Two-Stage Bubble Motion, Semantic Audio, Haptics & Phase 02 Audit Closure (`versionCode = 16`, `versionName = "16.0"`)

### Two-Stage Bubble Motion Contract, Pointer/Keyboard Focus & Diagnostics
- **`QazMotionRegistry`, `QazNebulaSphereRenderer`, `QazVitaCoinIcons`, `QazVitaFolderBubble`, `DesktopShellScreen` & `QazMotionInspectorOverlay`**: Formalized Stage A (ready-gated one-shot Load Reveal with bounded stagger, broad diagonal specular sweep, brief rim-refraction shift, and static rest) and Stage B (tactile compression/rebound, 360° spin with readability perspective cap and reverse specular highlight, folder-orb expand/contract, drag lift + drop spring settle, and tablet pointer hover / keyboard focus rings closing Phase 02 item `098`). Added `Off` / `Reduced` / `Standard` / `Showcase` duration presets, Reduced Motion mode, Android `ANIMATOR_DURATION_SCALE` respect, low-resource/severe-thermal suppression, Replay Load Reveal action, TalkBack polite live-region announcements, and the live Developer Motion Inspector with dropped-frame recording.

### Semantic Audio Registry, Independent Channels, Quiet Mode & Capability-Aware Haptics
- **`QazAudioEngine`, `QazHapticsController`, `QazPreferencesRepository`, `ShortcutsAndSettingsScreens` & `QazDesktopViewModel`**: Upgraded `QazAudioEngine` with 19 semantic `QazSoundEffect` IDs (`DESKTOP_REVEAL`, `COIN_TAP`, `DOUBLE_TAP_FLOAT`, `FOLDER_OPEN`, `FOLDER_CLOSE`, `DRAG_DROP`, `TERMINAL_FOCUS`, `FILE_SAVE`, `MODEL_READY`, `POWER_PROFILE_CHANGE`, `ERROR_BLIP`, etc.), 6 sound pack themes (retaining `CYBERDECK_COIN`, `CRYSTAL_GLASS`, `RETRO_8BIT` and adding `CYBER_SYNTH`, `RETRO_CHIME`, `STEALTH_LOW`), RMS loudness normalization, 55 ms cooldown debounce, transient `AudioFocus`, independent Startup / Companion / UI controls, per-event enable toggles, Quiet Mode & real Mute that leave `SkullGems` (`QazMediaEngine`) untouched, Silent Boot + sequenced first-run Sound Preference prompt, Sound Preview with Stop button, and vibrator-capability-gated optional Compose haptics without adding manifest permissions.
- **Automated Verification (`Phase70MotionAudioHapticsTest.kt`, `Phase68DesktopFoldersAndAuditTest.kt` + Full Regression Suite)**: Added Phase 02 item `100` multi-layout test (empty, default, populated, folder-rich), aligned legacy SDK 34 Robolectric annotations to SDK 36, and verified `compile_applet` plus **125 / 125** unit & Robolectric tests passing across **23** suites (`0` failures, `0` skipped). Galaxy A53 5G hardware frame-budget item `174` remains honestly unchecked (`NOT TESTED` on physical device).

---

## Phase 6.7 — Phase 03: QAZ Nebula Glass Material, Theme Package System & Crop Studio (`versionCode = 11`, `versionName = "11.0"`)

### Unified Optical Sphere Architecture & Semantic Palette
- **`QazNebulaGlassSpec`, `QazNebulaSphereRenderer`, `QazVitaCoinIcons` & `QazVitaFolderBubble`**: Established the unified `Qaz Nebula Glass / Vita Holo Bubble Deck` spherical clear-glass shell (`drawNebulaGlassBackLayers`, `QazLayeredInnerMedallion`, `drawNebulaGlassFrontSpecularLayers`) featuring a deep indigo/navy inner lens, localized cyan/teal/violet/magenta Fresnel dispersion, upper-left softbox arc, lower-right specular dot, 6 selectable material presets (`CLEAR_LENS`, `HOLO_PRISM`, `PEARL_FROST`, `CARBON_STARFIELD`, `FLUID_NEBULA`, `AMBER_SIGNAL`), 4 accessibility contrast treatments (`STANDARD`, `HIGH_CONTRAST_LOW_GLOW`, `REDUCED_DETAIL`, `MONOCHROME`), and strict semantic palette discipline reserving amber/gold for `diagnostics`, `rescue`, `updates`, and `power`. Zero continuous idle animations at rest.

### Theme Package Manager, Crop Engine & Nebula Glass Studio
- **`QazThemePackageManager`, `QazAssetAudit` & `QazWallpaperCropEngine`**: Built `QazThemeManifest` schema, 6 built-in themes (`core_glass_gemstone` fallback, `neon_district`, `midnight_signal`, `emerald_workshop`, `amber_rescue`, `flat_glyph_companion`), 8 MB `LruCache` (`QazBubbleAssetCache`) with background `predecodeVisiblePageIcons`, package archive validator (path-traversal rejection, duplicate ID rejection, SHA-256 & license/provenance fields, 16 MB package / 24 MB decoded bitmap / 2048 px limits), atomic archive staging, Play-compliant `PickVisualMedia` SAF icon import, isolated ZIP export, aspect-aware focal wallpaper cropping (`PORTRAIT_PHONE`, `LANDSCAPE_16_9`, `TABLET_16_10`, `EXPANDED_4_3`) with honest Full HD (`1920×1080`) vs. HD (`1279×720`) labeling, and WCAG 2.1 contrast auditing.
- **`QazThemeStudioOverlay`, `SettingsScreen` & `QazDesktopRoot`**: Added interactive `Qaz Nebula Glass Studio` with live Dark / Bright Daylight / High-Contrast backdrop previews, preset/contrast/theme selectors, Package Inspector, portrait/landscape crop previews, and SAF custom icon / theme `.zip` import & export.
- **Automated Verification (`Phase69NebulaGlassAndThemeSystemTest.kt` + Full Regression Suite)**: Verified `compile_applet` and **115 / 115** unit + Robolectric tests passing across **22** suites (`0` failures, `0` skipped). Physical Samsung Galaxy A53 5G density/handset acceptance gates remain `NOT TESTED`.

---

## Phase 6.6 — Baseline Reconciliation & PS Vita Folder-Bubble Desktop (`versionCode = 11`, `versionName = "11.0"`)

### Phase 01 — Baseline Truth, Policy Guardrails & Schema Integrity
- **`docs/MASTER_PLAN.md` & `docs/QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md`**: Reconciled canonical build records (`versionCode = 11`, `versionName = "11.0"`, `applicationId = "com.aistudio.qazgemstone.kxmpzq"`, `namespace = "com.example"`), separated implemented vs. partial vs. unverified items, and explicitly marked Galaxy A53 5G physical-device acceptance gates as `NOT TESTED`.
- **`QazDatabase.kt` (`version = 2`) & `Phase68DesktopFoldersAndAuditTest.kt`**: Added explicit non-destructive `MIGRATION_1_2`, automated policy checks enforcing zero Termux/tmux bindings or dependencies, least-privilege Play-compliant manifest verification, and DataStore preference persistence tests.

### Phase 02 — PS Vita Translucent Folder-Bubble Desktop & Navigation
- **`DesktopFolderEntity`, `QazDesktopEntities` & `QazPreferencesRepository`**: Added persisted folder bubbles (`Workbench`, `System`, `Media`, `Learning`, `Companion`), named desktop pages (`Home`, `Tools`, `Extras`), dock pinning (`isDockPinned`), favorites (`isFavorite`), density presets (`COMPACT`/`BALANCED`/`SPACIOUS`), Clean Desktop Mode, Hide Subtitles toggle, recently used app IDs, and first-run guide dismissal.
- **`QazVitaFolderBubble`, `QazFolderOverlays`, `DesktopShellScreen` & `QazDesktopRoot`**: Implemented translucent Fresnel blue folder spheres with miniature 4-coin clusters and `+N` overflow badge, animated expand/collapse folder overlay (`BackHandler`-integrated), categorized `QazAppLibraryOverlay`, live desktop search, Edit Mode with drag-to-folder / drag-to-group + undo/reset-layout, customizable 5-slot dock, collapsed Android Apps coin tray, Settings desktop controls, and Package Manager folder assignment.
- **Automated Verification (`Phase68DesktopFoldersAndAuditTest.kt` + Full Regression Suite)**: Verified `compile_applet` build success and **107 / 107** unit + Robolectric tests passing across **21** suites (`0` failures, `0` skipped). Galaxy A53 5G hardware tests remain `NOT TESTED`.

---

## Phase 6.5 — Developer, Debugging & Defensive SecOps Workbench (`versionCode = 10`, `versionName = "10.0"`)

### Play-Compliant Defensive SecDev Workbench & Terminal Builtins
- **`QazSecDevWorkbench` & `QazTerminalBuiltins`**: Added `qaz-jwt` (Base64URL JWT header/payload decoder with `alg=none`, empty signature, and `exp`/`nbf` security advisories), `qaz-b64` (`enc`/`dec`/`urlenc`/`urldec`), `qaz-hmac` (`HmacSHA256`/`HmacSHA512`), `qaz-hash` (`SHA-256`/`SHA-512`/`SHA-1`/`MD5`), `qaz-tls` (X.509 certificate, SAN, SHA-256 fingerprint, cipher & protocol audit), `qaz-audit` (OWASP HTTP response security header grading), `qaz-proc` (`/proc/self/status`, `maps`, `meminfo`, `cpuinfo`, SELinux state with sandbox disclosure), `qaz-lint` (static secret, delimiter, indent, and unsafe eval/shell pipe analyzer), `qaz-diff` (LCS unified container diff), and `qaz-env` (persistent Tier 2 `qaz_env.json` environment manager surfaced in `env`).

### Python Tier 4 Debugger & Bitwise Extensions
- **`PythonContainerEngine` & `PythonStdlibModules`**: Added line-numbered `Traceback (line N): ...` error reporting, `print(..., sep=..., end=...)` keyword argument parsing, bitwise operators (`|`, `^`, `&`, `<<`, `>>`), `0x`/`0b` numeric literals, `hex()`, `bin()`, `ord()`, `chr()` builtins, and `csv` (`parse`, `dict_parse`, `stringify`) standard library support.

### Linux Suite SecDev Lab, HexEdit & Terminal Layout Polish
- **`LinuxAppsSuiteScreen`**: Added the interactive 4-tab `SecDev Lab` (`JWT/Crypto`, `TLS/Audit`, `Proc/SELinux`, `Lint/Diff`) alongside all 10 core Linux tools, plus `L1..L4` tier switcher chips and hex/ASCII line filtering in `hexedit`.
- **`TerminalWorkspaceScreen`, `TerminalPaletteOverlay` & `LocalLlmBridge`**: Split the terminal tab strip and utility toolbar into two rows so tabs and rename buttons remain accessible on compact phones; added the `"SecDev & Debug"` Command Palette category; and added `/secdev` guidance to `QazCompanionResponder`.

## Phase 6.4 — Comprehensive Todo Upgrade: Python Tier 4, Vim IDE, Terminal, Messenger, Power HUD, DualFiles & AI Polish (`versionCode = 8`, `versionName = "8.0"`)

### Python Tier 4 & Vim IDE Upgrades
- **`PythonContainerEngine` & `PythonStdlibModules`**: Raised execution budget to 50,000 steps with recursion depth cap (`64`), added `try/except [as err]/finally`, `pass`, `assert`, `+=`/`-=`/`*=`/`/=`, list comprehensions, slice notation (`[::-1]`), `for k, v in ...` tuple unpacking, `and`/`or`/`not`/`in`, `enumerate`/`zip`/`any`/`all`/`bool`/`list`, `"sep".join()`, `str.replace`, `list.extend`, `list.pop`, `dict.items`, and pure-Kotlin `random`, `datetime`, `hashlib`, `statistics`, and `re` modules.
- **`VimEngine` & `VimEditorScreen`**: Added 4 syntax highlight themes (`Gemstone`, `Dracula`, `Monokai`, `Solarized`), `redoStack` (`Ctrl+R`), configurable Tab width (`2` vs `4`), auto-indent on newline, L1 Read-Only safety badge, and inline `:%s/old/new/gi` Find & Replace.

### Terminal ANSI Parser, Builtins & Workspace UX
- **`AnsiTextParser`, `TerminalWorkspaceScreen` & `TerminalPaletteOverlay`**: Added 256-color (`38;5;N`) and 24-bit TrueColor (`38;2;R;G;B`) SGR parsing, inline highlighting for URLs / `127.0.0.1` / `[L1..L4]` badges, `Ctrl+R` reverse history search, Command Palette modal, and per-tab rename dialog.
- **`QazTerminalBuiltins`**: Added `qaz-jq`, `qaz-csv`, `qaz-dns`, `which`, `uptime`, `date [-u]`, `qaz-amp`/`skullgems` playback/EQ CLI control, `qaz-llm ask <prompt>`, and custom port `qaz-llm probe <port>`.

### Messenger, 24-Sticker Emoticon Pack & Portrait Glass Quick Shade
- **`QazEmoticonPack`, `QazMessengerStore` & `MessengerScreen`**: Expanded sticker pack to 24 categorized stickers (`All`, `Mood`, `Dev`, `Media`, `System`), seeded `#dev-builds` and `#skullgems-nowplaying` channels, added persisted message reaction pills (`👍`, `🔥`, `💎`, `🤖`), channel message search, Markdown export to Tier 3 `chats/`, and async offline JSON/loopback Companion dispatch in `#qaz-companion`.
- **`QazGlassQuickShade` & `AndroidPortraitModeLayout`**: Added Close button, Thermal Alert pill (`MODERATE+`), Terminal quick tile, and compact Mini SkullGems v1.0 transport controls inside the translucent quick shade.

### Power Manager HUD, DualFiles & Offline AI Companion
- **`PowerHistoryTracker` & `PowerManagerScreen`**: Added bounded 60-sample telemetry ring buffer with Compose `Canvas` sparkline, collapsible 4-profile policy comparison matrix, `Trim Idle Caches`, and diagnostic JSON export to Tier 4 `volumes/diagnostics/`.
- **`DualFilesExtras`, `QazFilesCoordinator` & `DualFilesScreen`**: Added VFS & SAF search filters, `Name`/`Size`/`Date` sort toggle, writable container file duplication, read-only ZIP archive entry inspection, and sanitized SAF export filenames.
- **`LocalLlmBridge` & `QazCompanionOverlay`**: Added context token interpolation (`{tier}`, `{track}`, `{pty_count}`, `{model}`), JSON `greeting` persona field parsing, chat transcript search & Markdown export, and Model Manifest Inspector dialog.

---

## Phase 6.3 — Terminal Color Themes, GUI Remaster, QAZ AI Rule Builder & SkullGems DSP (`versionCode = 8`, `versionName = "8.0"`)

### Terminal Color Themes & Workspace Shell Enhancements
- **`TerminalColorTheme`, `QazPreferencesRepository` & `AnsiTextParser`**: Added 6 selectable terminal palettes (`NEON_DISTRICT`, `MATRIX_PHOSPHOR`, `AMBER_VT100`, `DRACULA_VIOLET`, `SOLARIZED_ABYSS`, `MONOKAI_CRIMSON`), persisted across sessions and rendered cleanly in both ANSI transcripts and Settings swatches.
- **`QazTerminalBuiltins` & `TerminalWorkspaceScreen`**: Added `pwd`, `ls [-a|-l]`, `cd`, `cat`, `touch`, `mkdir`, `rm`, `find`, `tree`, `echo [>|>>]`, `alias`, `qaz-theme`, `qaz-help`, `;`/`&&` command chaining, inline `A-`/`A+` font size buttons, smart `TAB` completion, and live `cwd` display.

### QAZ Offline Companion AI LLM Bridge & Custom Persona Builder
- **`LocalLlmBridge`, `QazCompanionCoordinator` & `QazCompanionOverlay`**: Added custom System Prompt & JSON rule builder UI (`appendCustomRule`), slash commands (`/help`, `/status`, `/net`, `/tiers`, `/music`, `/term`, `/clear`), editable loopback `127.0.0.1` endpoint URL input, and Clear Chat transcript persistence.

### SkullGems QAZ Music Player v1.0 DSP & Controls
- **`QazSynthTrackRenderer`, `QazMediaEngine` & `MediaPlayerScreen`**: Added Bass Boost sub-harmonic & circular-buffer Reverb DSP effects, A-B loop playback points, Sleep Timer countdown, queue filter & track reordering, BPM-synced gemstone emblem, and `NEON_MATRIX` visualizer.

### Neon District GUI Remaster, System Widget & Trash Bin
- **`NeonSystemWidgets`, `QazChrome`, `QazVitaCoinIcons`, `AndroidPortraitModeLayout` & `LinuxDesktopModeLayout`**: Added frosted cyan-to-magenta gradient hairline dividers, live clock pill, `SystemStatusAndToolsCard` real-telemetry sidebar widget, desktop coin reordering (`Move Earlier`/`Move Later`), and `QazTrashManagerDialog` recycle bin with Restore & Purge actions.

---

## Phase 6.1 — Structural Hardening & Concurrency/Security Refinement

### Security, Lifecycle & Persistence Hardening
- **`QazShortcutCatalog.kt` & `QazDesktopViewModel.kt`**: Added `sanitizeExternalHttpUrl` and strict `allowedIntentSchemes` (`http`, `https`, `geo`, `tel`, `mailto`) to reject unsafe `javascript:`, `file://`, `content://`, or `intent://` shortcut targets with clean user feedback.
- **`QazCompanionCoordinator.kt` & `QazDesktopViewModel.kt`**: Extracted offline SAF model import, loopback probe, and prompt evaluation into `QazCompanionCoordinator`; replaced mutable shared maps (`liveSessions`, `streamFilters`, `pendingPersistJobs`) with `ConcurrentHashMap`; and wrapped bootstrap recovery and `onCleared()` session persistence in `runCatching` + `NonCancellable`.
- **`LocalLlmBridge.kt`**: Switched manifest, chat history, and JSON rules cache writes to atomic temp-file staging (`atomicWriteText`), raised JSON inspect capacity to 512 KB, bounded HTTP response reads to 256 KB, and added OpenAI-compatible `/v1/chat/completions` fallback alongside Ollama `/api/generate` on loopback endpoints.
- **`QazPtySession.kt`, `QazAudioEngine.kt`, `QazMediaEngine.kt`, `X11DisplayServer.kt` & `AndroidPortraitModeLayout.kt`**: Added bounded drop-oldest audio queue + PCM waveform cache + `AudioTrack.STATE_INITIALIZED` check, synchronized PTY/media/X11 socket shutdown locks, SAF playlist deduplication + 150-track cap, benign quick-tile `<queries>` in `AndroidManifest.xml`, and `BackHandler` collapse for the Portrait Glass Quick Shade.
- **Automated Verification (`HardeningAndRefinementTest.kt`)**: Added 7 new unit and Robolectric tests covering URL sanitization, atomic manifest/chat persistence, loopback rejection, PTY/audio shutdown safety, quick-tile inspection, and portrait quick-shade toggle/collapse (**65 / 65 tests passing**, `assembleDebug` passing, zero Termux/tmux bindings).

---

## Phase 6.0 — Glass Portrait Mode, SkullGems v1.0, Auto Coin Icons & Offline LLM Bridge Fix (`versionCode = 7`, `versionName = "7.0"`)

### Android Portrait Mode & Glassmorphism Pull-Down Quick Shade
- **`QazGlassQuickShade.kt` & `AndroidQuickTilesProbe.kt`**: Added frosted translucent glass pull-down shade triggered via swipe-down gesture or drag handle on the portrait status bar, featuring live Android quick-tile inspection (Wi-Fi/Cellular/Offline, Hotspot, Bluetooth, Display, Cast, Battery % & Saver), audio volume slider, operator profile switcher (`OPERATOR`, `DEV_ROOTLESS`, `MEDIA_DJ`, `AUDIT_SEC`), Power Profile pills, tier mode switches, and embedded `AndroidAppsPlacePanel`.
- **`QazShortcutCatalog.kt` & `AndroidManifest.xml`**: Expanded zero-permission Android bridge adapters from 10 to **22** system/utility templates without adding prohibited Play Creator Program permissions.

### Optical Boot Remaster, On-Interaction Vita Coin Icons & Auto Icon Generator
- **`StitchReaperBootOverlay.kt` & `stitchreaper_os_crest.webp`**: Remastered StitchReaper OS boot crest with genuine RGBA transparency over rotating faceted gemstone + coupled opposite-angle caustic light sweep (no black rounded-rectangle backdrop).
- **`QazVitaCoinIcons.kt`, `QazDynamicCoinIconGenerator.kt` & `scripts/generate_qaz_coin_icon.py`**: Removed idle continuous icon animations (`rememberInfiniteTransition`) so PS Vita metallic coins stay crisp and lightweight at rest, animating spin/sheen strictly on click, double-tap (open floating window), and long-press (App Options menu: Open, Open Floating, Remaster Coin Style, Pin/Unpin, Move to Trash). Added procedural `dyn:` coin generator and standalone Python 3 CLI asset script.

### Non-Blocking Offline AI LLM Import Bridge & 127.0.0.1 Loopback Daemon Probe
- **`LocalLlmBridge.kt`, `QazCompanionModels.kt` & `QazCompanionOverlay.kt`**: Eliminated UI/thread hangs on multi-GB `.gguf` SAF imports via `OpenableColumns.SIZE` lookup, bounded 64 KB header + KV metadata extraction (`general.architecture`, `general.name`, `context_length`), and fast sampled fingerprinting (`1 MB head + size + 256 KB tail`) above 4 MB. Added importing progress bar, clear error feedback banner, JSON offline rule/persona evaluation, and strict loopback-only `127.0.0.1` HTTP daemon probe/query support.

### SkullGems QAZ Music Player v1.0 & Expanded 16-Item Emoticon Pack
- **Brand Upgrade (`MediaPlayerScreen.kt`, `QazDatabase.kt`, `QazMediaEngine.kt`, `QazTerminalBuiltins.kt`)**: Rebranded the hybrid DSP player to **`SkullGems QAZ Music Player`** v**`1.0`** (`sys_media` Room row upgraded cleanly in-place while preserving Room `version = 1`), keeping `qaz-amp`/`winamp`/`vlc`/`skullgems` terminal aliases.
- **`QazEmoticonPack.kt` & `MessengerScreen.kt`**: Expanded QAZ Emoticon Pack to **16** custom vector stickers (fixing missing `emo_alert` and adding `emo_heart_gem`, `emo_coffee_code`, `emo_terminal_skull`, `emo_audio_wave`, `emo_sleep_z`), surfaced by default in Messenger and toggleable in QAZ Companion.

### Real Non-Spoofed Linux Telemetry, Builtins, Upgraded Python & Backlog
- **`LinuxToolkitEngine.kt`, `QazTerminalBuiltins.kt`, `PythonContainerEngine.kt`**: Replaced static process percentages/IDs with real `Process.myPid()`, `/proc/self/status` `VmRSS`, JVM thread count, and `skullgems-dsp` state; added real `uname`, `id`, `env`, `df`, `free`, `ps`, `sha256sum`, `qaz-rescue`, `qaz-icongen`, and `skullgems` builtins; upgraded `PythonContainerEngine` with dicts, subscript assignment, f-strings, `math`/`json` modules, and `min`/`max`/`sorted`/`abs`/`round`/`float`/`dict`/`type`.
- **`docs/FUTURE_UPGRADES_500.md`**: Documented 520 categorized future upgrade tasks.

---

## Phase 5.2 — Visual & Functional Remaster (`versionCode = 5`, `versionName = "5.0"`)

### Visual Remaster, Optical Boot & PS Vita Coin Iconography
- **`StitchReaperBootOverlay.kt`**: Added dual-layer optical refraction & dispersion boot overlay using `qaz_boot_gemstone` and `qaz_boot_wordmark` drawables, configurable via Settings (`bootSplashEnabled`) and manual replay (`settings_replay_boot_btn`).
- **`QazVitaCoinIcons.kt`**: Implemented borderless metallic holographic coin icons (`IconPackStyle.VITA_HOLO` default, `CLASSIC` fallback) with 360-degree Y-axis spin animation and SFX triggers.
- **`DesktopShellScreen.kt` & `AndroidAppCoinTrayOverlay.kt`**: Reworked desktop shell so `WorkspaceManager` remains collapsed behind `desktop_workspace_toggle_pill` and zero-permission Android app shortcuts live in the tap-to-open `AndroidAppCoinTrayOverlay`.
- **`QazChrome.kt` & `ShortcutsAndSettingsScreens.kt`**: Added 4 selectable desktop wallpapers (`midnight`, `classic`, `neon_fuji`, `neon_cat`) plus Settings selectors for Icon Pack, Audio Theme, SFX previews, and Optical Boot.

### Procedural Audio Pack & Upgraded WinampVLC Media Studio
- **`QazAudioEngine.kt`**: Added synthesized PCM sound effects (`COIN_TAP`, `FOLDER_PAGE_FLIP`, `COMPANION_CHIRP`, `MESSAGE_CHIME`) across 3 themes (`CYBER_SYNTH`, `RETRO_CHIME`, `STEALTH_LOW`).
- **`QazSynthTrackRenderer.kt` & `QazMediaCodecProbe.kt`**: Replaced single-base pitched samples with 6 procedural synthesis genres (`SYNTHWAVE_NEON`, `AMBIENT_DRIFT`, `CHIPTUNE_ARCADE`, `LOFI_STUDY`, `CYBER_BASS`, `DRUM_AND_CODE`) and real `MediaCodecList` audio decoder inspection (`WinampVLC Codec Codex`).
- **`QazMediaEngine.kt` & `MediaPlayerScreen.kt`**: Added multi-file audio import (`OpenMultipleDocuments`), SAF audio directory scan (`OpenDocumentTree`), and 8 live visualizer styles including `HOLOGRAPHIC_RIBBON` and `SPECTRAL_WATERFALL`.

### QAZ Companion, Offline LLM Bridge, Messenger & Emoticons
- **`QazCompanionModels.kt`, `LocalLlmBridge.kt`, `QazCompanionOverlay.kt`**: Added floating QAZ coin companion (`qaz_companion_avatar`) and QAZ Companion screen with an offline, key-free GGUF/TFLite/ONNX/JSON model metadata import bridge and local rule/bridge responder (no bundled cloud AI/LLM or Gemini API calls).
- **`QazMessengerStore.kt`, `MessengerScreen.kt`, `QazEmoticonPack.kt`**: Added persisted multi-channel messenger (`#general`, `#dev-tier3`, `#qaz-companion`) with companion quick-reply routing and custom canvas emoticon stickers.

### SAF Nested Browsing, Terminal Upgrades & Zero-Permission Android Tray
- **`WorkspaceStore.kt` (`SafWorkspaceRepository`) & `DualFilesScreen.kt`**: Added typed `SafResult` error reporting, nested breadcrumb navigation, rename/delete, and bidirectional container/SAF export.
- **`AnsiTextParser.kt` & `TerminalWorkspaceScreen.kt`**: Added ANSI color/style rendering, command autocomplete chips, transcript export, compact keyboard bar toggle, and built-ins `qaz-codec`, `qaz-audio`, `qaz-llm`/`qaz-companion`, `qaz-msg`/`messenger`, and `qaz-apps`.
- **`QazShortcutCatalog.kt` & `AndroidManifest.xml`**: Added zero-permission intent queries (`APP_EMAIL`, `APP_MESSAGING`, `IMAGE_CAPTURE`, `APP_GALLERY`, `APP_MAPS`, `SHOW_ALARMS`, `DIAL`) without adding any prohibited Play Creator Program permissions.

### Added — Automated Tests
- `Phase52RemasterAndExtensionsTest.kt` (13 unit & Robolectric Compose UI tests covering procedural synth genres, audio pack themes, ANSI parser, Offline LLM bridge, Messenger persistence, nested SAF error handling, Room seeding + codec probe, StitchReaper boot overlay, Vita coin spin/SFX, clutter-free desktop shell toggles, Companion bridge card, Android App Coin Tray, Messenger UI, and WinampVLC Codec Codex + Holographic Ribbon visualizer).
- Full test suite verified: **48 / 48 tests PASSED across 12 suites**.

---

## Phase 5.1 — Device HUD + Power Manager (`versionCode = 5`, `versionName = "5.0"`)

### Baseline Reconciliation & Guardrails
- Audited live workspace configuration (`com.aistudio.qazgemstone.kxmpzq`, `namespace = "com.example"`, `versionCode = 5`, `versionName = "5.0"`, Room `version = 1`, `minSdk = 26`, `targetSdk = 36`).
- Verified zero Termux or tmux bindings, dependencies, wrappers, or fallbacks.
- Preserved `applicationId`, `namespace`, signing configurations, SDK levels, dependency versions, and Room schema version.

### Added — Honest Telemetry Package (`com.example.qaz.telemetry`)
- `DeviceSnapshot.kt`: Immutable snapshots for Device Identity, Host OS/Runtime, Device & App Memory, Power & Thermal, App-Private Storage & SAF Grants, Display Targets, and QAZ Health, plus null-safe `TelemetryFormatters`.
- `AndroidDeviceProbe.kt`: Public `Build.*`, CPU core count, ABIs, `os.version`, JVM runtime, and app UID/PID (zero IMEI, serial, MAC, or Advertising ID).
- `BatteryProbe.kt`: Real `ACTION_BATTERY_CHANGED`, `BatteryManager`, `PowerManager.isPowerSaveMode`, `isIgnoringBatteryOptimizations`, and `PowerManager.currentThermalStatus` (API 29+, honest `UNSUPPORTED` below API 29) with pure mappers.
- `MemoryStorageProbe.kt`: `ActivityManager.MemoryInfo`, `Debug.MemoryInfo` (PSS / private dirty), JVM heap, `StatFs`, app-private directory sizing (`qaz-home`, `filesDir`, `cacheDir`), and active SAF mount grant count.
- `DisplayProbe.kt`: `DisplayManager` attached display enumeration, `WindowMetrics` / `Display.getRealMetrics`, refresh rate, DPI, orientation, and explicit casting-vs-display distinction.
- `QazEnvironmentProbe.kt`: Honest reporting of `NativePty.isNativeLoaded`, active shell backend (`QAZ Rootless SH Bridge` when `libqazpty.so` is absent), PTY count, Room DB health, 4-tier directories, root absence, X11 server status, and Tier 4 Python subset state.
- `DeviceTelemetryRepository.kt`: Lifecycle-gated foreground broadcast/display listener registration and power-policy-throttled refresh loop.

### Added — App-Local Power Policy & Manager (`com.example.qaz.power`)
- `PowerProfile.kt`: `BALANCED` (default), `EFFICIENCY`, `LOW_RESOURCE`, `PERFORMANCE_PREVIEW`.
- `PowerPolicy.kt`: Real policy knobs controlling telemetry interval, HUD decorative pulse motion, WinampVLC visualizer cadence/enablement, terminal scrollback cap, background refresh behavior, and explicit Android OS boundary disclosures.
- `PowerManagerState.kt`: `PowerActionId`, `PowerRecommendation`, and `PowerAdvisor` rule engine.

### Added / Updated — UI, Persistence, Media & ViewModel Integration
- Created `DeviceHudOverlay.kt` (`DeviceHudPill`), `DeviceHudExpandedPanel.kt` (7-tab diagnostic modal), `DeviceHudCards.kt` (7 diagnostic cards), and `PowerManagerScreen.kt` (adaptive profile selector, 6 live metric cards, app-local actions, recommendations, OS Battery Settings launcher, and OS-limits disclosure card).
- Updated `QazModels.kt` (`DesktopRoute.POWER_MANAGER`), `TierProtectionPolicy.kt`, `QazWindowManagerHelper.kt`, `QazDatabase.kt` (seeded `sys_power` with `R.drawable.qaz_icon_power`), `QazPreferencesRepository.kt` (persisted `powerProfile`), `QazMediaEngine.kt` (`configurePowerPolicy`), `QazUiStates.kt`, `QazTerminalBuiltins.kt` (`qaz-hud` / `qaz-power`), `QazDesktopViewModel.kt`, `AndroidPortraitModeLayout.kt`, `LinuxDesktopModeLayout.kt`, and `QazDesktopRoot.kt` (`ON_START`/`ON_STOP` lifecycle hook + `BackHandler`).

### Added — Automated Tests
- `BatteryStateMapperTest.kt` (5 unit tests)
- `ThermalStateMapperTest.kt` (2 unit tests)
- `DeviceSnapshotFormattingTest.kt` (3 unit tests)
- `PowerPolicyTest.kt` (3 unit tests)
- `Phase51HudAndPowerRobolectricTest.kt` (5 Robolectric/Compose UI tests covering Room seeding, DataStore profile persistence, `qaz-power` routing, 7-tab HUD expansion with honest unavailable states, and Power Manager profile switching + OS-limit disclosures)
