# QAZ GEMSTONE v17.0 — Samsung Galaxy A53 5G Acceptance Checklist (Phases 03 & 07)

**Target Device:** Samsung Galaxy A53 5G (`SM-A536*`, `arm64-v8a`)  
**Software Baseline:** `v17.0` / `versionCode 17` (`com.aistudio.qazgemstone.kxmpzq`, Room `SCHEMA_VERSION = 2`)  
**Scope Rule (Roadmap `008`, `035–046`, `102–106`):** Every check below is scored as `PASS`, `FAIL`, or `NOT TESTED`—no blank status is allowed. Cloud-container SDK 36 Robolectric/JVM runs verify software contracts, fail-closed guards, and UI/telemetry wiring only; physical handset checks remain `NOT TESTED` until executed on an actual Samsung Galaxy A53 5G.

---

## 1. How to Capture the Device Profile from QAZ HUD (`035`)

1. Install the same-signature Debug APK (`app-debug.apk`) over the prior build using `adb install -r` (do **not** uninstall first).
2. Open QAZ and tap the top-right **QAZ System HUD** pill to expand `DeviceHudExpandedPanel`.
3. Tap **Refresh** (`hud_refresh_btn`) to capture fresh platform metrics (`AndroidDeviceProbe`, `BatteryProbe`, `MemoryStorageProbe`, `DisplayProbe`, `NetworkConnectivityProbe`, `QazEnvironmentProbe`).
4. Tap **Export** (`hud_export_report_btn`) in the HUD header.
   - Output file: Tier 3 `diagnostics/qaz_diagnostics_<epoch_sec>.json`
   - Confirmed in HUD banner: `Saved report to Tier 3/diagnostics/qaz_diagnostics_<epoch_sec>.json`
   - Verified privacy exclusions: `chatTranscriptsIncluded = false`, `modelWeightsIncluded = false`, secrets/emails/user paths redacted.
   - Captured sections: `device` (manufacturer, model, `androidRelease`, `sdkInt`, `securityPatch`, `primaryAbi`, `supportedAbis`, `cpuCores`, `ramTotal`, `ramFree`, `ramTotalBytes`, `ramFreeBytes`, `isLowMemory`, `appPssKb`), `storage` (`internalVolumeTotal`, `internalVolumeAvailable`, `qazHomeBytes`, `safMountCount`, `safActiveGrantCount`), `display` (`widthPx`, `heightPx`, `densityDpi`, `refreshRateHz`, `orientation`, `externalDisplayCount`), `power` (`batteryPercent`, `chargingState`, `powerSource`, `batteryHealth`, `temperatureTenthsC`, `batterySaverEnabled`, `thermalState`, `thermalSeverityRank`), `health` (`nativePtyLoaded`, `ptyBackend`, `roomDbHealthy`, `workspaceDirsIntact`, `x11ServerRunning`), `workspace`, `permissions`, `sbom`.

---

## 2. Phase 03 Core Device Acceptance Matrix (`035–046`)

| ID | Priority | Gate | Software / Robolectric SDK 36 Status | Physical Galaxy A53 5G Status | Reproduction / Verification Notes |
|---|---|---|---|---|---|
| `035` | P0 | Capture actual device profile & HUD exportable diagnostics report | `PASS` (`Phase03DeviceAcceptanceReadinessTest`) | `NOT TESTED` | Export via QAZ System HUD -> **Export** button and attach `qaz_diagnostics_*.json`. |
| `036` | P0 | In-place installation & data continuity (Room, prefs, Tier 1–4, backups) | `PASS` (`QazWorkspaceSnapshotAndMirrorEngine` synced to `17.0` / Room schema `v2`) | `NOT TESTED` | Create Workspace Snapshot (`v17.0`) before update; verify `adb install -r` preserves Room & SAF records. |
| `037` | P0 | Cold and warm startup (`StitchReaperBootOverlay` non-looping, crash detection) | `PASS` (`QazBootRecoveryManager` + boot smoke tests pass) | `NOT TESTED` | Measure 5 cold/warm starts on A53; confirm no blank screen or boot overlay loop. |
| `038` | P0 | Desktop and folder persistence across restart | `PASS` (`QazDatabase` apps/folders round-trip verified) | `NOT TESTED` | Move icons, create/edit folder bubble, force-stop and relaunch on A53. |
| `039` | P1 | Screen rotation, portrait/landscape, compact/expanded, IME keyboard | `PASS` (`DisplayMetricsSnapshot` orientation & WindowSizeClass coverage) | `NOT TESTED` | Rotate A53 between portrait & landscape with HUD, terminal, and IME open. |
| `040` | P0 | SAF & model storage grant/revocation resilience | `PASS` (`OfflineModelInspector` reports `SAF_EXPIRED` recoverably) | `NOT TESTED` | Revoke SAF folder permission in Android Settings; confirm recoverable prompt & zero deletion. |
| `041` | P0 | Terminal and PTY/shell session lifecycle (`create`, `resize`, `scroll`, `stop`, `reopen`) | `PASS` (Kotlin `/system/bin/sh` & VT100 emulator tests pass) | `NOT TESTED` | Verify on A53 with native ARM64 NDK `libqazpty.so` and force-stop recovery. |
| `042` | P1 | Power profiles, reduced effects & battery HUD updates | `PASS` (`PowerThermalMetrics` & policy tests pass) | `NOT TESTED` | Compare idle & active drain on A53 between Balanced and Battery Saver profiles. |
| `043` | P0 | Thermal response (`PowerManager` status throttling) | `PASS` (`QazThermalBatteryThrottle` verified for `SEVERE`/`CRITICAL` + override) | `NOT TESTED` | Verify live thermal callback transitions on A53 during sustained load and inference. |
| `044` | P1 | Audio cues, mute, haptics & SkullGems media focus | `PASS` (`QazAudioEngine` & `QazHapticsEngine` mute/gain tests pass) | `NOT TESTED` | Test independent UI mute vs background audio focus on A53 speakers/Bluetooth. |
| `045` | P1 | TalkBack & large system font accessibility | `PASS` (`48.dp` min targets, content descriptions, `QazAccessibilityAuditor` checks) | `NOT TESTED` | Enable TalkBack & Largest Font on A53 across desktop, folders, HUD, Terminal, Settings. |
| `046` | P0 | Strict Offline-Only behavior (Airplane Mode + loopback preservation) | `PASS` (`QazWirelessDebugPolicy` blocks outbound, allows `127.0.0.1`) | `NOT TESTED` | Enable Airplane Mode on A53; verify desktop, terminal, files, and local loops work with zero outbound attempts. |

---

## 3. Phase 07 Final Native AI & Starter Foundry Device Acceptance Matrix (`102–106`)

| ID | Priority | Gate | Software / Robolectric SDK 36 Status | Physical Galaxy A53 5G Status | Reproduction / Verification Notes |
|---|---|---|---|---|---|
| `102` | P0 | Complete Galaxy A53 end-to-end acceptance (update, data continuity, startup, terminal, model download, inference, thermal, offline) | `PASS` (`Phase03DeviceAcceptanceReadinessTest` + `Phase07ReleaseReadinessAndDocsTest`) | `NOT TESTED` | Execute full A53 checklist on NDK-built APK (`libqazpty.so` + `libqazllama.so`) with pinned catalog; record `PASS` or `FAIL` with logs. |
| `103` | P0 | First-run beginner SmolLM2 setup (`smollm2-360m-instruct-q8_0.gguf`: choose -> license -> download -> verify -> install -> load -> generate) | `PASS` (`Phase05StarterModelFoundryTest` + `Phase07ReleaseReadinessAndDocsTest` with fake `DownloadManager` & `LlamaEngineBackend`) | `NOT TESTED` | On clean A53 install with pinned catalog, install SmolLM2 via AI Model Foundry and generate reply without Terminal, Termux, tmux, or Ollama. |
| `104` | P0 | Phi-3 resource guard (`Phi-3-mini-4k-instruct-q4.gguf` with live RAM reporting & conservative `2048` context) | `PASS` (`Phase06CompatibilityTemplatesAndVeraTest` + `Phase07ReleaseReadinessAndDocsTest` verify low-RAM block & 4 GB `2048` clamp without crash) | `NOT TESTED` | Attempt Phi-3 on A53; confirm QAZ either loads safely at bounded `2048` context or blocks activation with a clear memory explanation and zero crash. |
| `105` | P1 | TinyLlama prompt correctness (`TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf` Zephyr `<\|system\|>`/`<\|user\|>`/`<\|assistant\|>`/`</s>` formatting & stop tokens) | `PASS` (`Phase06CompatibilityTemplatesAndVeraTest` + `Phase07ReleaseReadinessAndDocsTest` confirm zero leaked template tokens) | `NOT TESTED` | Install catalogued TinyLlama Q3_K_M on A53 and run multi-turn QAZ & Vera prompts; verify no raw `</s>` or `<\|user\|>` tokens leak into replies. |
| `106` | P0 | Strict offline generation in Airplane Mode after model installation | `PASS` (`Phase04EmbeddedLlamaRuntimeTest` + `Phase07ReleaseReadinessAndDocsTest` verify `0` HTTP requests during embedded generation) | `NOT TESTED` | Enable Airplane Mode on A53 after installing starter models; generate responses from each compatible model and confirm zero network traffic. |

---

## 4. Promotion Gate to `v17.1` / `versionCode = 18` (`109`)

- Do **not** bump `versionName = "17.1"` / `versionCode = 18` until every `P0` row in Sections 2 and 3 above records `PASS` on physical Samsung Galaxy A53 5G hardware, `QAZ_LLAMA_UPSTREAM_REV` and `qaz_starter_model_catalog.json` hashes are pinned, and the owner approves cutting `release/vc18-v17.1`.
