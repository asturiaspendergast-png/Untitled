# QAZ GEMSTONE — Known Issues, Recovery Playbooks & 7-Stage Model Troubleshooting Guide (`v17.0`)

**Canonical Operational Support Reference (`v17.0` Source Baseline — Roadmap `097`, `107`)**  
*(Historical `v16.0` record preserved in [`docs/old_version_records/v16.0_vc16/KNOWN_ISSUES_AND_RECOVERY_v16.0.md`](./old_version_records/v16.0_vc16/KNOWN_ISSUES_AND_RECOVERY_v16.0.md).)*

---

## 1. Known Issues — Source Presence vs Runtime Verification (`v17.0`)

| ID | Area | Source Implementation Status | Runtime Verification Status |
|---|---|---|---|
| `KI-01` | Physical Samsung Galaxy A53 5G Profiling, Acceptance & AI Benchmarks (`035–046`, `064`, `096`, `102–106`) | Adaptive rendering presets, thermal throttling, HUD diagnostics exporter, live `QazModelBenchmarkRunner`, and device checklist implemented and Robolectric-tested | **`NOT TESTED` on physical Galaxy A53 5G** (cloud container has no physical handset/ADB) |
| `KI-02` | Native ARM64 PTY (`libqazpty.so`, `028–029`, `041`) | C++20 PTY source (`app/src/main/cpp/qaz_pty_core.cpp`, `qaz_pty_jni.cpp`) and fail-closed CI NDK lane present | **`NOT TESTED` on ARM64 NDK in container** (NDK/CMake absent here; rootless Kotlin `/system/bin/sh` stream bridge is active and tested) |
| `KI-03` | Embedded Native GGUF Runtime Binary (`libqazllama.so`, `047–064`) | `qaz_llama_jni.cpp`, `llama_upstream_pin.cmake`, `NativeLlamaBridge`, `EmbeddedLlamaCppRuntime`, RAM/KV planner, and fail-closed CI lanes integrated | **`NOT COMPILED` in container APK** (requires Android NDK + `-DQAZ_ENABLE_LLAMA_JNI=ON` + pinned 40-char `llama.cpp` commit; runtime reports `UNAVAILABLE` honestly rather than silently substituting `127.0.0.1` or cloud) |
| `KI-04` | Starter Model Catalog Upstream Pins (`qaz_starter_model_catalog.json`, `065–085`) | `StarterModelCatalog`, `StarterModelStorage`, `StarterModelDownloadCoordinator`, `StarterModelInstaller`, and `QazModelFoundryPanel` implemented | **`PIN_REQUIRED*` fail-closed in draft catalog** (downloads remain disabled by design until live Hugging Face 40-char commit SHAs & 64-hex SHA-256 digests are pinned; manual SAF import works immediately) |
| `KI-05` | Release-Key Signed Distribution APK / AAB Inspection (`015`, `110`) | `app/build.gradle.kts` release `signingConfig` reads external `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` | **`PENDING EXTERNAL SIGNING`** |

---

## 2. Recovery Playbooks

### Playbook A: Failed PTY Initialization or Unresponsive Shell Tab
- **Recovery Steps:**
  1. Tap **Restart Tab** in the terminal header to dispose the current stream and spawn a fresh session.
  2. Run `qaz-probe` to confirm active shell bridge (`Kotlin /system/bin/sh` vs native PTY).
  3. Tap **CTRL+C** on the programmer bar or open a clean tab in Tier `L2`/`L3`.
  4. Run `qaz-rescue` to confirm all 4 logical workspace tiers (`L1`–`L4`) are intact and readable.

### Playbook B: Missing Native PTY (`libqazpty.so`) or Embedded Llama (`libqazllama.so`) Library
- **Recovery Steps:**
  1. **Terminal:** No crash occurs—QAZ automatically uses the rootless Kotlin `/system/bin/sh` stream bridge with `QazVtTerminalEmulator`.
  2. **Companion AI:** When `Embedded Native (JNI)` is selected on a build without `libqazllama.so`, QAZ displays `UNAVAILABLE` honestly and never silently contacts a loopback or remote server. Either compile with the pinned NDK lane (`docs/BUILD_AND_CI_GUIDE.md` Section 4) or explicitly switch the runtime selector to `127.0.0.1 Loopback` when running a local `llama-server` / `Ollama` daemon.
  3. Never copy external `.so`/`.dex`/`.jar` libraries into user storage; `QazUntrustedInputGuard` blocks dynamic code loading from user storage.

### Playbook C: Revoked or Expired SAF Storage Permissions
- **Recovery Steps:**
  1. Open **DualFiles**, review the active **SAF Mount Health** banner, and tap **Re-Grant Folder Access** via Android's system picker.
  2. For offline models stored on external SAF storage, re-select the file via **Import Model** or install into app-managed `getExternalFilesDir("models")` storage (`StarterModelStorage`).
  3. Open **Settings -> Trust Center -> Security Audit Trail** to inspect recent SAF and recovery events.

### Playbook D: On-Disk Model Drift, Tampered File, or Interrupted Download
- **Recovery Steps:**
  1. If a staged `.gguf` file's byte length or last-modified timestamp changes—or its `integrityStale` flag is set—`OfflineModelInspector.detectOnDiskDriftOrStale` blocks `openModel` until a fresh SHA-256 rescan passes.
  2. In **QAZ Companion -> Troubleshoot** (or **AI Model Foundry**), tap **Re-Verify SHA-256** or delete and re-import/re-download the model.
  3. Interrupted `DownloadManager` jobs reattach automatically on app restart; tapping **Cancel Download** removes the request and cleans up partial `.part` files.

---

## 3. Seven-Stage Offline Model Troubleshooting Guide (`QazRuntimeTroubleshooting` — Roadmap `097`)

QAZ strictly separates the 7 stages of the offline AI pipeline (`docs/AI_ARCHITECTURE_MAP.md`) so a catalog row, partial download, or header-inspected file is never mislabeled as `Runtime Ready`:

| Stage | Pipeline Stage (`ModelPipelineStage`) | What QAZ Checks | Actionable Fix (`RuntimeRecoveryAction`) |
|---|---|---|---|
| **1** | **Catalog / Source Selection** (`CATALOG_PIN`) | Verifies 40-char immutable commit SHA, 64-hex SHA-256, exact bytes, and HTTPS `huggingface.co` URL (`StarterModelCatalog`), or user SAF picker selection. | Keep `PIN_REQUIRED*` rows disabled until release pinning, or use **Manual SAF Import** for a local `.gguf` file. |
| **2** | **Storage & Consent Preflight** (`STORAGE_PREFLIGHT`) | Verifies per-model license acceptance, scoped one-time HTTPS consent, and `modelBytes + 256 MB` free storage in `getExternalFilesDir("models")`. | Accept license/consent or free at least `modelBytes + 256 MB` before starting download. |
| **3** | **Download Transfer** (`DOWNLOAD_TRANSFER`) | Tracks Android `DownloadManager` progress (Wi-Fi/unmetered + no roaming default) and persists request IDs across app restarts. | Retry transfer on Wi-Fi or opt in to metered data for that specific download; cancel to purge partial files. |
| **4** | **Byte & SHA-256 Verification** (`HASH_VERIFICATION`) | Checks exact byte count and constant-time SHA-256 digest (`QazUntrustedInputGuard.verifyCryptographicSha256`) before atomic rename; re-scans on mtime/size drift. | Quarantines/deletes mismatched downloads automatically; run **Re-Verify SHA-256** if an installed file drifted. |
| **5** | **Bounded GGUF Inspection** (`GGUF_INSPECTION`) | Validates `GGUF` magic, version, bounded KV metadata (`<= 12 MB`, `<= 512` keys), architecture (`llama` / `phi3`), quantization (`Q8_0` / `Q3_K_M` / `Q4_K_M`), and dynamic-code ban. Status becomes `Indexed` only. | Replace truncated, unsupported, or mismatched architecture/quantization files. |
| **6** | **Runtime Load & Memory Gate** (`RUNTIME_LOAD`) | Evaluates live free RAM (`ActivityManager.MemoryInfo`) against weights + KV cache + compute buffer + 512 MB safety reserve (`resolveDeviceBoundedContext` caps Phi-3 to `2048` on 4 GB RAM), unloads any prior resident handle, and loads via `EmbeddedLlamaCppRuntime` or `LoopbackLocalInferenceRuntime`. | Apply **Safe First-Run Preset** (`ctx=2048`, `maxTokens=256`, `T=0.7`), close background apps, or switch to a smaller starter model (`SmolLM2 360M Q8_0`). |
| **7** | **Template Formatting & Token Streaming** (`GENERATION_STREAM`) | Resolves exact `PromptTemplateFamily` (`CHATML`, `TINYLLAMA_ZEPHYR`, `PHI3`; fails closed on `UNRESOLVED`), strips stop sequences (`<|im_end|>`, `</s>`, `<|end|>`), streams incremental UTF-8 tokens, and enforces thermal/battery throttling + bounded cancel. | Select an explicit template family for custom models if metadata lacks a template hint, or let the device cool if `CRITICAL` thermal pause triggers. |
