# QAZ GEMSTONE — AI & Runtime Architecture Map (`v17.0` / `versionCode = 17`)

**Canonical Source-Verified Module Diagram & Implementation Boundary Reference (Roadmap `108`)**

Every box below maps directly to existing source files in `app/src/main/`. Hardware/external gates that are not yet verified in this cloud container (`libqazllama.so` NDK compilation, upstream Hugging Face commit/SHA-256 pinning, and physical Samsung Galaxy A53 5G acceptance) are explicitly separated and **never** depicted as runtime-verified on hardware.

---

## 1. Module-Level Architecture Diagram

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose / Material 3)"]
        Overlay["QazCompanionOverlay.kt\nQazCompanionPhase6Panels.kt"]
        DriverPanel["QazCompanionDriverPanel.kt\n(Embedded vs 127.0.0.1 Selector, Safe Preset)"]
        Foundry["QazModelFoundryPanel.kt\n(3 Starter Cards, License, Consent, Export/Remove)"]
        TrustHUD["DeviceHudExpandedPanel.kt\nQazPhase10TrustPanels.kt"]
    end

    subgraph VM["ViewModel & Session Orchestration"]
        DesktopVM["QazDesktopViewModel.kt\n(Runtime Mode, Strict Offline Toggle, Telemetry)"]
        Coord["QazCompanionCoordinator.kt\n(7-Stage Lifecycle, Single-Resident Unload,\nQAZ/Vera Routing, Non-Substituting Fallback)"]
    end

    subgraph FoundryLayer["Starter Model Foundry & Storage (Fail-Closed)"]
        Catalog["StarterModelCatalog.kt\n+ assets/qaz_starter_model_catalog.json\n(40-char Commit SHA + 64-hex SHA-256 Required)"]
        Storage["StarterModelStorage.kt\n(getExternalFilesDir('models'), 256 MB Reserve,\nNo Broad Storage Permissions)"]
        DL["StarterModelDownloadCoordinator.kt\n(Android DownloadManager, Unmetered Default,\nProcess-Restart Reattach, Partial Cleanup)"]
        Installer["StarterModelInstaller.kt\n(Byte Count -> Constant-Time SHA-256 ->\nBounded GGUF Inspect -> Atomic Rename)"]
        Inspector["OfflineModelInspector.kt\n(Header Inspect, SAF Import, Drift Rescan)"]
    end

    subgraph Inference["Local Inference, Templates, Personas & Diagnostics"]
        Contract["QazLocalInferenceRuntime.kt\n(State Machine, Capability Matrix, Thermal Throttle)"]
        Embedded["EmbeddedLlamaCppRuntime.kt\n+ NativeLlamaBridge.kt\n(Canonical Non-Symlink GGUF, RAM/KV Planner,\nUTF-8 Incremental Stream, Cancel)"]
        Loopback["LoopbackLocalInferenceRuntime.kt\n+ LocalLlmBridge.kt\n(Strict 127.0.0.1 HTTP/SSE Only)"]
        Templates["QazLocalInferenceDriver.kt\n(CHATML / TINYLLAMA_ZEPHYR / PHI3 / UNRESOLVED)"]
        Bench["QazModelBenchmarkAndTroubleshooting.kt\n(Live Timer Benchmark + 7-Stage Diagnosis)"]
        Personas["QazPersonaAndMemoryStore.kt\n(QAZ & Vera Bishop Separation,\nRedacted Prompt Logs by Default)"]
    end

    subgraph Native["Native C++20 / CMake Layer (app/src/main/cpp)"]
        CMake["CMakeLists.txt + llama_upstream_pin.cmake\n(40-char Immutable SHA Guard)"]
        LlamaJNI["qaz_llama_jni.cpp + llama_jni_smoke.cpp\n[NDK ARM64/x86_64 Compile: PENDING NDK/SHA]"]
        PtyJNI["qaz_pty_core.cpp + qaz_pty_jni.cpp\n(Optional libqazpty.so; Kotlin /system/bin/sh fallback active)"]
    end

    UI --> VM
    Overlay --> Foundry
    Overlay --> DriverPanel
    Coord --> Installer
    Coord --> Inspector
    Coord --> Embedded
    Coord --> Loopback
    Coord --> Templates
    Coord --> Bench
    Coord --> Personas
    Installer --> Catalog
    Installer --> Storage
    Installer --> DL
    Installer --> Inspector
    Embedded --> Contract
    Loopback --> Contract
    Embedded -->|"JNI (when libqazllama.so packaged)"| LlamaJNI
    CMake --> LlamaJNI
    CMake --> PtyJNI
```

---

## 2. Source-to-Module Matrix (Verified on Disk)

| Layer | File Path (`app/src/main/...`) | Responsibility | Container Verification State |
|---|---|---|---|
| UI Shell | `java/com/example/qaz/ui/QazCompanionOverlay.kt` | Companion chat drawer, persona quick-switch (`QAZ` / `Vera Bishop`), privacy redaction toggle | Robolectric Compose UI tested |
| UI Drivers | `java/com/example/qaz/ui/QazCompanionDriverPanel.kt` | Embedded vs `127.0.0.1` loopback mode picker, copyable host commands, prompt diagnostics | Robolectric Compose UI tested |
| UI Phase 6 | `java/com/example/qaz/ui/QazCompanionPhase6Panels.kt` | Runtime state badges, memory fit meter, **Safe First-Run Preset** (`T=0.7`, `256` tokens, `2048` ctx), **Benchmark** & **Troubleshoot** tabs | Robolectric Compose UI tested |
| UI Foundry | `java/com/example/qaz/ui/QazModelFoundryPanel.kt` | Three starter model cards, license & metered consent dialogs, progress, SAF fallback, export & isolated removal | Robolectric Compose UI tested |
| Coordinator | `java/com/example/qaz/viewmodel/QazCompanionCoordinator.kt` | Strict non-substituting runtime dispatch (`Embedded` unavailable ≠ loopback/cloud fallback), previous-handle unload on switch, pipeline orchestration | Unit & Robolectric tested |
| Models | `java/com/example/qaz/companion/QazCompanionModels.kt` | `OfflineLlmManifest`, `ModelIntegrityState`, drift/stale metadata (`lastVerifiedAtMs`, `fileLastModifiedMs`), runtime states | Unit tested |
| Runtime Contract | `java/com/example/qaz/companion/QazLocalInferenceRuntime.kt` | `ModelRuntimeState`, `QazRuntimeCapabilityMatrix`, RAM/KV estimation (`recommendedMaxCtx`), thermal throttling | Unit tested |
| Embedded Runtime | `java/com/example/qaz/companion/EmbeddedLlamaCppRuntime.kt` | Canonical non-symlink GGUF checks, `.so/.dex/.jar` DCL blocks, KV/compute fit gates, thermal thread clamping, split multi-byte UTF-8 streaming, cancel | Unit tested with fake `LlamaEngineBackend` |
| Native Bridge | `java/com/example/qaz/companion/NativeLlamaBridge.kt` | Typed JNI boundary calling `libqazllama.so`; catches `UnsatisfiedLinkError` cleanly into `UNAVAILABLE` | Unit tested for unavailable NDK state |
| Loopback Bridge | `java/com/example/qaz/companion/LoopbackLocalInferenceRuntime.kt`, `LocalLlmBridge.kt` | Strict `127.0.0.1` / `localhost` HTTP & SSE client (no remote hosts, redirect blocks, authority spoofing defense) | Unit tested with local `ServerSocket` / loopback |
| Prompt Templates | `java/com/example/qaz/companion/QazLocalInferenceDriver.kt` | `CHATML`, `TINYLLAMA_ZEPHYR`, `PHI3`, and fail-closed `UNRESOLVED` template formatter (never guesses Phi-3 for unknown GGUF) | Unit tested |
| Model Inspector | `java/com/example/qaz/companion/OfflineModelInspector.kt` | Bounded GGUF/TFLite/ONNX/JSON parsing (`<= 12 MB`, `<= 512` KV keys), SAF health checks, `detectOnDiskDriftOrStale` SHA-256 rescan | Unit tested |
| Catalog | `java/com/example/qaz/companion/StarterModelCatalog.kt`, `assets/qaz_starter_model_catalog.json` | Parses 3 reviewed starter models; rejects `PIN_REQUIRED*`, branch names (`main`), malformed SHAs, and non-HTTPS URLs | Unit tested (positive & negative pin checks) |
| Storage | `java/com/example/qaz/companion/StarterModelStorage.kt` | Canonical app-specific `getExternalFilesDir("models")` paths, 256 MB storage safety reserve, atomic move, uninstall warning | Unit & Robolectric tested |
| Download Manager | `java/com/example/qaz/companion/StarterModelDownloadCoordinator.kt` | Platform `DownloadManager` requests (Wi-Fi/unmetered + no roaming default), request persistence for restart recovery, clean cancellation | Robolectric tested |
| Installer | `java/com/example/qaz/companion/StarterModelInstaller.kt` | Orchestrates license consent -> storage check -> download -> exact bytes -> constant-time SHA-256 -> bounded GGUF inspection -> atomic install | Robolectric tested |
| Bench & Repair | `java/com/example/qaz/companion/QazModelBenchmarkAndTroubleshooting.kt` | Hardware-timed load/TTFT/tok-per-sec benchmark recorder (`ModelBenchmarkResult`) + 7-stage `QazRuntimeTroubleshooting` engine | Unit tested |
| Personas & RAG | `java/com/example/qaz/companion/QazPersonaAndMemoryStore.kt` | Separate versioned `QAZ` & `Vera Bishop` system prompts, workspace document citations, explicit redacted prompt logs | Unit tested |
| Native C++ / CMake | `cpp/CMakeLists.txt`, `cpp/qaz_llama_jni.cpp`, `cpp/llama_cmake/llama_upstream_pin.cmake`, `cpp/llama_jni_smoke.cpp`, `cpp/qaz_pty_core.cpp`, `cpp/qaz_pty_jni.cpp` | Native JNI adapters & fail-closed SHA pinning (`qaz_assert_pinned_llama_rev`); CI host CTest & NDK lanes configured | **NOT COMPILED in container** (NDK & CMake absent; CI workflows validate on Ubuntu runners) |

---

## 3. Honest 7-Stage Model Lifecycle State Machine

```text
1. Catalog / SAF Select  -->  2. Downloading (DownloadManager)  -->  3. Verifying (Bytes + SHA-256 + GGUF)
         |                                                                     |
         v                                                                     v
4. Indexed / Staged  --(Inspect + RAM + Drift + Template Check)-->  5. Loading (JNI / Loopback)
                                                                               |
                                                                               v
7. Generating (Tokens Stream, Cancelable, Thermal Guard)  <---------  6. Runtime Ready
```

- **Fail-Closed Guarantees:**
  - Any `PIN_REQUIRED*` or branch reference in the catalog disables starter download immediately.
  - Any 1-byte tamper, mtime/size drift without fresh SHA-256 verification, missing `PromptTemplateFamily` (`UNRESOLVED`), or RAM/KV overshoot blocks activation with an actionable recovery message—never mislabeling an `Indexed` file as `Runtime Ready`.
  - Enabling **Strict Offline-Only** (the default) blocks remote network terminal tools while permitting `127.0.0.1` loopback and on-device embedded inference.
