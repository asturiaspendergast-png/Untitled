# QAZ GEMSTONE v17.1 - Stabilization & Native AI Integration Master Roadmap

**Document type:** Implementation master plan and actionable checklist  
**Current source baseline:** v17.0 / versionCode 17  
**Proposed next release:** v17.1 / versionCode 18 (only after acceptance gates pass)  
**Primary target device:** Samsung Galaxy A53 5G  
**Architecture:** Standalone Android application; ARM64-first local GGUF inference  
**Status:** Planning baseline created from the supplied `qaz-gemstone (2).zip`; tasks 001-144 below are not represented as completed. Phase 7 is a P2 addendum and does not supersede P0/P1 gates.

> **Purpose.** Stabilize the current application, integrate a real native local inference engine, and provide a beginner-friendly optional model installer. Do not add unrelated feature expansion until the P0 release, device, runtime, and first-run model gates are complete.

## 1. Non-negotiable project rules

- Standalone QAZ GEMSTONE application. No Termux or tmux dependencies, bindings, fallbacks, launch instructions or assumptions.
- No root, Magisk, bootloader unlock or privileged Android access requirement.
- Preserve `applicationId = com.aistudio.qazgemstone.kxmpzq` and `namespace = com.example`.
- Preserve user workspaces, Room records, folder layout, themes, media, preferences, model registry and signing continuity.
- The core app remains offline-first. Network access is used only for explicit model downloads or separately authorized optional services.
- A downloaded or inspected model is not automatically an executable or loaded model. Use distinct states: Downloading -> Verifying -> Installed -> Indexed -> Loading -> Runtime Ready -> Generating.
- Never load `.so`, `.dex`, `.jar`, native code or executable payloads from user-selected model directories. Native inference code is packaged and signed with the APK.
- No model weights are bundled in the APK. Model downloads are optional and user initiated.
- Do not claim test, build, device, inference or release success without an artifact or test log from the exact commit/device.

## 2. Source archive audit - confirmed findings

| Area | Finding from supplied archive | Consequence |
|---|---|---|
| App identity | `applicationId` is `com.aistudio.qazgemstone.kxmpzq`; namespace is `com.example` | Preserve both exactly |
| Gradle version | `versionCode = 17`, `versionName = "17.0"` | v17.0 is the current code baseline |
| Historical docs | Changelog, release manifest, build guide and preflight still contain v16.0 assumptions | Release preflight currently searches for 16 and will reject the v17 source |
| Build wrapper | `gradlew` is present but archived with mode 0644; no `gradlew.bat` was found | Repair Unix execute bit and add Windows wrapper |
| CI | `.github/workflows/ci.yml` exists; NDK lane ends with `|| echo ...` | Native build errors can be masked as success |
| Lint | Gradle disables release lint abort and sets `abortOnError = false` | Make release lint a real gate after existing issues are fixed |
| Tests | 36 test source files were found. Changelog reports 213 tests in 35 suites historically | Treat historical count as a project record, not a newly reproduced run |
| AI runtime | Runtime interface and loopback server/Ollama adapter exist | Current GGUF generation requires an external local service |
| Model inspection | `OfflineModelInspector` parses model headers/metadata | Inspection is not neural inference |
| Native C++ | CMake currently includes the PTY core | llama.cpp is not currently integrated into the app native build |
| Starter profiles | Three static profiles exist but file name, quantization, size and prompt assumptions need revision | Update profiles to the files verified below |
| Device proof | No APK/AAB is present in the supplied ZIP and this archive does not prove a physical A53 test | Hardware acceptance remains pending |

### Immediate source corrections to make

1. The Gradle build declares v17.0/code 17, but `scripts/release_preflight.sh` hardcodes v16.0/code 16. Make the script parse the Gradle values instead of hardcoding them.
2. Keep the old v16 changelog facts as historical. Add an accurate v17.0 current-source baseline rather than rewriting history.
3. The current profile table expects SmolLM2 Q4_K_M (~250 MB), TinyLlama Q4_K_M (~669 MB), and a lower-case Phi filename ending `q4_k_m.gguf`. The current source repositories examined for this plan expose different file selections/names; see Section 4.
4. `QazChatTemplateFormatter.resolveTemplate()` currently defaults unknown models to Phi-3. Unknown templates must not be guessed. TinyLlama needs its own Zephyr-style template path.
5. `QazLocalInferenceRuntime` explicitly reports that an embedded JNI weights engine is not bundled. Keep this disclosure until actual native generation works.

## 3. Release version policy

- Current baseline remains **v17.0 / versionCode 17** while the stabilization branch is developed.
- Proposed next release is **v17.1 / versionCode 18**. Do not bump the release version early just to make documentation look current.
- When all P0 gates pass, update Gradle to `versionName = "17.1"` and `versionCode = 18`; then create branch `release/vc18-v17.1` and tag `qaz-v17.1-vc18`.
- Package ID, namespace and release signing key remain unchanged.

## 4. Starter model choices - verified source snapshot

The model file names below are case-sensitive. The sizes are approximate upstream display sizes at research time; the final app catalog must pin an immutable repository commit, exact file byte count and SHA-256 before enabling download.

| Choice | Repository / exact file | Quantization and size | License | Prompt family | Use |
|---|---|---:|---|---|---|
| SmolLM2 360M Instruct | `HuggingFaceTB/SmolLM2-360M-Instruct-GGUF` / `smollm2-360m-instruct-q8_0.gguf` | Q8_0 / approx. 386 MB | Apache-2.0 | ChatML | Recommended first install; smallest of these three files |
| TinyLlama 1.1B Chat v1.0 | `tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF` / `TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf` | Q3_K_M / approx. 548 MB | Apache-2.0 | TinyLlama / Zephyr-style | Intermediate mobile baseline; community quantization by TensorBlock |
| Phi-3 Mini 4K Instruct | `microsoft/Phi-3-mini-4k-instruct-gguf` / `Phi-3-mini-4k-instruct-q4.gguf` | Q4_K_M / approx. 2.2 GB | MIT | Phi-3 | Advanced/high-memory option; 4K maximum context model |

**Important compatibility corrections:**
- SmolLM2 official GGUF repository currently lists the Q8_0 file at about 386 MB; it does not expose the old Q4_K_M filename used in the QAZ profile. The base model uses ChatML tokens (`<|im_start|>` / `<|im_end|>`).
- TinyLlama current model repository tree exposes Q3_K_M (about 548 MB); the README still contains older Q4 entries that are not in the current file tree. Its template is Zephyr-style (`<|system|>`, `<|user|>`, `<|assistant|>`, `</s>`), not ChatML.
- Microsoft’s official Phi-3 GGUF file is `Phi-3-mini-4k-instruct-q4.gguf`, about 2.2 GB, Q4_K_M. The model card states 4K context. Preserve this upstream filename in the registry.
- Set a conservative 2048-token device default. Allow Phi-3’s 4096 context only when the live memory assessment approves it. Model context maximum is not an instruction to allocate that entire context on a phone.
- Do not use a file-size-only RAM heuristic. Measure free memory and include KV cache, compute buffers, model weights, UI, operating system and safety reserve.

### Model catalogue publication rule

`QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json` is supplied beside this document as a draft catalogue. Its `revision` and `sha256` fields intentionally contain `PIN_REQUIRED` markers. This is fail-closed behavior: the app must disable download until each row contains a reviewed full 40-character commit SHA, a valid 64-hex SHA-256 and the exact byte size from repository metadata. Do not ship placeholder pins or use `main` in production download URLs.

## 5. Roadmap execution checklist

**Priority definitions:** P0 = release/runtime blocker; P1 = required for a reliable beginner experience; P2 = later polish. Complete phases in order unless a task is explicitly independent.

### 00. Source baseline and audit (001-008)

**Goal:** Lock the exact archive baseline before editing. Treat source code as stronger evidence than historical changelog claims.

- [ ] **001 [P0] Preserve application identity.** Keep `applicationId = com.aistudio.qazgemstone.kxmpzq` and `namespace = com.example` unchanged.  
  **Acceptance:** Done when a clean build’s APK metadata reports the same application ID.
- [ ] **002 [P0] Record the real source version.** Use `app/build.gradle.kts` as current source truth: `versionCode = 17`, `versionName = "17.0"`.  
  **Acceptance:** Done when the source baseline report records both values and no code path silently changes them.
- [ ] **003 [P0] Separate current v17 facts from v16 history.** Mark old v16 changelog/build notes as historical. Do not rewrite past release facts as if they were v17.  
  **Acceptance:** Done when documentation clearly distinguishes historical v16 release records from current v17 source configuration.
- [ ] **004 [P0] Inventory existing AI integration.** Map `QazLocalInferenceRuntime`, `LoopbackLocalInferenceRuntime`, `QazLocalInferenceDriver`, `LocalLlmBridge`, and `OfflineModelInspector`.  
  **Acceptance:** Done when the architecture page accurately states that GGUF inspection exists but embedded JNI inference does not.
- [ ] **005 [P0] Inventory native CMake scope.** Inspect `app/src/main/cpp/CMakeLists.txt` and list the existing PTY targets separately from the future inference engine.  
  **Acceptance:** Done when no document claims llama.cpp is already compiled into the app.
- [ ] **006 [P1] Record source and test inventory.** Record 217 files under `app/src`, 36 test source files across unit and instrumented test folders, and the test suites present.  
  **Acceptance:** Done when inventory is generated from the supplied archive; historical test totals are not described as newly reproduced.
- [ ] **007 [P1] Record current installer gap.** Confirm there is no complete beginner model download/install workflow in the supplied source.  
  **Acceptance:** Done when download, integrity verification, registry installation, and native runtime loading are listed as separate stages.
- [ ] **008 [P1] Record hardware evidence honestly.** The archive contains no APK/AAB for this build and no physical Galaxy A53 test evidence.  
  **Acceptance:** Done when the release checklist labels these items NOT VERIFIED until executed on the device.

### 01. Release and project consistency (009-022)

**Goal:** Make v17 reproducible and prevent release scripts from rejecting the current app or masking failures.

- [ ] **009 [P0] Make Gradle the version source of truth.** Update `scripts/release_preflight.sh` to read `versionCode` and `versionName` from `app/build.gradle.kts` instead of hardcoding 16.  
  **Acceptance:** Done when the preflight passes on the current v17.0 source and fails if the Gradle version is deliberately changed without matching generated release metadata.
- [ ] **010 [P0] Repair package/version preflight assertions.** Keep assertions for application ID and namespace, but parse values instead of embedding release-specific literals.  
  **Acceptance:** Done when preflight reports the detected package, namespace, version name, and version code.
- [ ] **011 [P0] Reconcile release documents.** Update `docs/RELEASE_MANIFEST.md`, `docs/BUILD_AND_CI_GUIDE.md`, `docs/MASTER_PLAN.md`, and `docs/MIGRATION_GUIDE.md` to describe v17.0 as the current source baseline.  
  **Acceptance:** Done when every current-baseline field matches Gradle and historical v16 material remains clearly marked.
- [ ] **012 [P0] Add a v17.0 changelog baseline.** Add a new current-source section to `docs/CHANGELOG.md`; retain prior Phase 10.2/v16 notes as historical entries.  
  **Acceptance:** Done when the changelog does not falsely attribute v17.0 changes or tests.
- [ ] **013 [P1] Replace generic AI Studio README instructions.** Rewrite `README.md` for this Android project. Explain Android Studio setup, offline-first defaults, local build steps, and optional network behavior.  
  **Acceptance:** Done when no compulsory Gemini API key step is presented for core offline functionality.
- [ ] **014 [P1] Correct wrapper file delivery.** Set executable bit on `gradlew` and add the standard `gradlew.bat` wrapper for Windows users.  
  **Acceptance:** Done when `./gradlew --version` works on Linux/macOS and `gradlew.bat --version` works on Windows.
- [ ] **015 [P0] Preserve signing continuity.** Keep the existing package ID and release signing key. Never generate a replacement release key as a shortcut.  
  **Acceptance:** Done when the owner confirms the existing keystore backup and a test update installs over the current signed build.
- [ ] **016 [P0] Create a pre-update backup gate.** Before database, storage, or model-registry changes, export a QAZ workspace backup and record app version/schema.  
  **Acceptance:** Done when upgrade testing proves data can be restored after a failed migration.
- [ ] **017 [P0] Add forward-only Room migration.** If new persistent download/model tables are added, increment `QazDatabase` schema and add a tested migration from schema 2.  
  **Acceptance:** Done when Room migration tests pass without destructive fallback or deleting existing data.
- [ ] **018 [P1] Protect model assets from source archives.** Keep `.gguf`, `.onnx`, `.tflite`, user prompts, workspace files, `.env`, and private signing material out of source ZIPs and Git.  
  **Acceptance:** Done when preflight scans and rejects a test archive containing prohibited payloads.
- [ ] **019 [P1] Clarify network boundaries.** Document that model downloads are user-triggered internet operations while inference can remain local and offline after download.  
  **Acceptance:** Done when the settings UI and docs distinguish download connectivity from inference connectivity.
- [ ] **020 [P1] Remove stale model size assumptions.** Remove model byte/RAM assumptions that no longer match the source files selected in this plan.  
  **Acceptance:** Done when model sizes come from a pinned catalog manifest and runtime RAM is estimated independently.
- [ ] **021 [P1] Harden lint gate gradually.** Review `checkReleaseBuilds = false` and `abortOnError = false`; fix existing findings, then turn release lint into a blocking gate.  
  **Acceptance:** Done when release lint fails on newly introduced errors instead of reporting success with unresolved failures.
- [ ] **022 [P1] Add release artifact provenance.** Record source commit, Gradle version, SDK/NDK versions, APK SHA-256, test report and signing status for each release.  
  **Acceptance:** Done when the release manifest points to actual CI artifacts and distinguishes debug from release signing.

### 02. Reproducible build, CI and regression gates (023-034)

**Goal:** Make failures visible. CI must fail when compilation, native linking, lint, or tests fail.

- [ ] **023 [P0] Pin and document the build toolchain.** Record JDK, Gradle wrapper, Android Gradle Plugin, Kotlin, SDK, NDK and CMake versions from the source configuration.  
  **Acceptance:** Done when a clean checkout uses the documented toolchain without local-only fixes.
- [ ] **024 [P0] Run clean Kotlin/Compose build.** Execute `:app:assembleDebug` from a clean checkout after Gradle sync.  
  **Acceptance:** Done when the exact commit creates a debug APK and CI stores the build log.
- [ ] **025 [P0] Run the complete JVM/Robolectric suite.** Execute `:app:testDebugUnitTest` and retain XML/HTML reports.  
  **Acceptance:** Done when CI reports exact passed/failed/skipped counts for this commit.
- [ ] **026 [P0] Make lint findings actionable.** Run `:app:lintDebug`, fix errors and document any narrow justified suppressions.  
  **Acceptance:** Done when blocking lint is clean for the release lane.
- [ ] **027 [P0] Inspect APK identity and contents.** Use Android build tools to inspect package ID, version, SDK, permissions and native libraries after each build.  
  **Acceptance:** Done when a CI assertion checks expected package/version and the required `libqazpty.so` ABI outputs.
- [ ] **028 [P0] Stop swallowing NDK failures.** Remove `|| echo "Native PTY hardware smoke requires physical ARM64 target"` from the CI NDK build command.  
  **Acceptance:** Done when an NDK/CMake compile or link failure returns a failing CI status.
- [ ] **029 [P0] Make NDK detection deterministic.** Make the Gradle native-build condition and CI environment use the same SDK/NDK/CMake detection path.  
  **Acceptance:** Done when the ARM64 lane proves CMake configuration ran rather than silently skipping native targets.
- [ ] **030 [P1] Keep PTY tests separate from AI tests.** Preserve existing PTY regression tests and add independent llama JNI test tasks after the engine is integrated.  
  **Acceptance:** Done when a failure identifies the subsystem that broke.
- [ ] **031 [P1] Add emulator ABI coverage.** Build and test x86_64 emulator output separately from ARM64 device output.  
  **Acceptance:** Done when CI records which ABIs actually contain which native libraries.
- [ ] **032 [P1] Test no-NDK fallback explicitly.** Run a lane without NDK and verify the terminal’s documented Kotlin/system-shell fallback remains functional.  
  **Acceptance:** Done when absence of the optional native PTY does not crash app startup.
- [ ] **033 [P1] Publish verification artifacts.** Upload APK, test reports, lint report, native build logs, and SHA-256 as CI artifacts.  
  **Acceptance:** Done when a developer can trace a failed or successful release to a specific commit.
- [ ] **034 [P1] Add a source-archive preflight test.** Create a temporary archive fixture with a missing document, model binary, `.env`, and prohibited Termux string.  
  **Acceptance:** Done when the script catches each fixture and the valid archive passes.

### 03. Samsung Galaxy A53 5G acceptance (035-046)

**Goal:** Validate the app on the actual phone and use live telemetry rather than assumed device specifications.

- [ ] **035 [P0] Capture actual device profile.** Record Android version, RAM total/free, storage free, CPU ABI, thermal state, display size/refresh capability and battery state from QAZ HUD.  
  **Acceptance:** Done when an exportable device diagnostics report is attached to the test run.
- [ ] **036 [P0] Test in-place installation.** Install the new debug build over a same-signature test build without uninstalling the app.  
  **Acceptance:** Done when app data, Room records, themes, folders, model registry and terminal workspaces remain intact.
- [ ] **037 [P0] Test cold and warm startup.** Measure process cold start and warm start; capture crashes and startup state.  
  **Acceptance:** Done when the app reaches the desktop repeatedly without a blank, frozen or repeated boot overlay.
- [ ] **038 [P0] Test desktop and folder persistence.** Open folders, move icons, change folder appearance, restart QAZ and verify layout persistence.  
  **Acceptance:** Done when folder membership, order, themes and wallpapers persist after process death.
- [ ] **039 [P1] Test screen rotation and layout modes.** Test portrait, landscape, compact and expanded layouts, including keyboard open/close transitions.  
  **Acceptance:** Done when controls remain reachable and no overlay permanently blocks touch input.
- [ ] **040 [P0] Test SAF and model storage.** Grant and revoke selected-folder access; verify QAZ reports lost access and never silently deletes or replaces user files.  
  **Acceptance:** Done when permission revocation produces a recoverable message.
- [ ] **041 [P0] Test terminal and PTY lifecycle.** Create a session; type, resize, scroll, stop, reopen, force-stop and relaunch.  
  **Acceptance:** Done when no orphan process or dead terminal state remains.
- [ ] **042 [P1] Test power and battery behavior.** Measure idle and active use with normal and reduced-effects profiles.  
  **Acceptance:** Done when HUD telemetry updates and optimization settings do not break desktop behavior.
- [ ] **043 [P0] Test thermal response.** Run sustained rendering and inference only after engine integration; observe Android thermal status.  
  **Acceptance:** Done when QAZ reduces threads/context or pauses work safely as heat rises.
- [ ] **044 [P1] Test audio/haptics and media focus.** Test UI click cues, sticker interaction cues, mute, haptics and background audio focus.  
  **Acceptance:** Done when UI sounds can be muted independently of user media playback.
- [ ] **045 [P1] Test TalkBack and large text.** Navigate home icons, folder bubbles, terminal, AI Model Foundry and dialogs with accessibility services.  
  **Acceptance:** Done when controls have meaningful labels, focus order and readable scaling.
- [ ] **046 [P0] Test Strict Offline-Only behavior.** Enable airplane mode and verify desktop, terminal, settings, file management and locally installed model inference.  
  **Acceptance:** Done when no remote request is attempted and local inference still works.

### 04. Embedded native GGUF inference engine (047-064)

**Goal:** Replace the external-loopback-only path with a QAZ-owned, in-process ARM64 inference runtime while retaining loopback as an optional adapter.

- [ ] **047 [P0] Pin upstream llama.cpp source.** Select the `ggml-org/llama.cpp` upstream repository and pin a reviewed full commit SHA.  
  **Acceptance:** Done when the build uses an immutable commit rather than an unpinned branch or downloaded binary.
- [ ] **048 [P0] Retain upstream license notices.** Include the llama.cpp/ggml license notices and any acceleration-library notices in app notices and source distribution.  
  **Acceptance:** Done when the release can identify every native third-party component and its license.
- [ ] **049 [P0] Add a dedicated CMake target.** Integrate llama.cpp through CMake under `app/src/main/cpp`; do not replace or break the existing PTY target.  
  **Acceptance:** Done when native PTY and inference targets configure independently.
- [ ] **050 [P0] Build ARM64 as the first device target.** Produce the required native library for `arm64-v8a` using the Android NDK toolchain.  
  **Acceptance:** Done when the A53-compatible ABI loads from the packaged APK.
- [ ] **051 [P1] Add emulator ABI support.** Add x86_64 inference build only after ARM64 works; report unsupported ABI clearly where no runtime is packaged.  
  **Acceptance:** Done when the APK never claims an embedded engine exists on an ABI without the library.
- [ ] **052 [P0] Keep CPU baseline portable.** Use runtime CPU feature detection; do not force a global `-march` target that excludes older ARM64 devices.  
  **Acceptance:** Done when generic ARM64 build remains valid and optional kernels are selected only after feature checks.
- [ ] **053 [P1] Add optional ARM acceleration after baseline.** Evaluate documented ARM64 KleidiAI acceleration as an optional build profile, not a prerequisite for correctness.  
  **Acceptance:** Done when optimized and portable CPU paths pass the same output/regression tests.
- [ ] **054 [P0] Create a QAZ JNI boundary.** Add a small JNI wrapper with explicit create/load/generate/cancel/unload/destroy methods.  
  **Acceptance:** Done when Kotlin owns lifecycle and no unmanaged native pointer survives activity or process teardown.
- [ ] **055 [P0] Implement `EmbeddedLlamaCppRuntime`.** Implement `QazLocalInferenceRuntime` with a native llama.cpp backend.  
  **Acceptance:** Done when runtime self-test reports embedded native availability from a packaged library.
- [ ] **056 [P0] Load only verified app-managed files.** Pass a canonical app-managed model path to JNI only after checksum and GGUF inspection succeed.  
  **Acceptance:** Done when unregistered, partial, corrupt or arbitrary executable files cannot be loaded.
- [ ] **057 [P0] Stream tokens into Kotlin Flow.** Expose generated token chunks as `Flow<InferenceStreamChunk>` without blocking the Compose main thread.  
  **Acceptance:** Done when token streaming, timing, cancellation and UI state update correctly.
- [ ] **058 [P0] Implement real cancellation.** Make cancel stop generation and return native resources to a consistent state.  
  **Acceptance:** Done when cancelled generation stops promptly and the next request can run.
- [ ] **059 [P0] Separate loading from ready state.** Keep `INDEXED`, `LOADING`, `RUNTIME_READY`, `GENERATING`, `UNAVAILABLE`, and `ERROR` semantically distinct.  
  **Acceptance:** Done when the UI never labels metadata-only import as inference-ready.
- [ ] **060 [P0] Add memory-aware context planning.** Use live available RAM, model metadata, requested context and measured runtime overhead to calculate a conservative safe configuration.  
  **Acceptance:** Done when a model can be installed yet clearly marked not safe to load under current conditions.
- [ ] **061 [P1] Add thermal-aware thread controls.** Select conservative CPU thread count and reduce it or pause generation when thermal status rises.  
  **Acceptance:** Done when sustained inference does not lock the UI or ignore thermal state.
- [ ] **062 [P1] Limit resident models.** Load one neural model at a time in the first release; unload before switching.  
  **Acceptance:** Done when model switching frees the former model’s native buffers.
- [ ] **063 [P0] Add genuine offline inference test.** Load a known model, submit a prompt, stream tokens, cancel, unload, reload and repeat in airplane mode.  
  **Acceptance:** Done when the response comes from bundled JNI inference with no local server or cloud service.
- [ ] **064 [P1] Retain optional loopback adapter.** Keep existing `LoopbackLocalInferenceRuntime` available as an explicitly chosen alternative.  
  **Acceptance:** Done when embedded and loopback runtimes are selectable, diagnosed and never silently substituted for one another.

### 05. Beginner Starter Model Installation Center (065-085)

**Goal:** Give new users a guided, optional, transparent way to select, download, verify, register and test one starter GGUF model.

- [ ] **065 [P1] Add the AI Model Foundry screen.** Add a dedicated screen inside QAZ Companion / AI Lab with model cards and one primary Install action.  
  **Acceptance:** Done when a beginner can start without typing shell commands or entering a server URL.
- [ ] **066 [P1] Make downloads opt-in.** Do not download any model on first app launch. Explain that downloading needs internet but later inference can be offline.  
  **Acceptance:** Done when the user explicitly chooses a model and confirms the network action.
- [ ] **067 [P1] Bundle a reviewed static catalog.** Add `StarterModelCatalog` plus a bundled JSON catalog containing only approved repository IDs, files, license, quantization, context and expected size.  
  **Acceptance:** Done when the UI can display the catalog while the app is offline.
- [ ] **068 [P0] Pin the repository revision.** Before release, resolve each repository to a full immutable 40-character commit SHA. Never use `main` as the download revision.  
  **Acceptance:** Done when each catalog row has a full revision and tests reject a branch name.
- [ ] **069 [P0] Pin the file SHA-256.** Capture each exact file’s trusted SHA-256 and byte size from Hugging Face repository metadata at catalog release time.  
  **Acceptance:** Done when missing or malformed hashes disable download rather than bypass integrity checks.
- [ ] **070 [P1] Display license and provenance.** Show the model license and repository attribution before installation; clearly identify community-quantized TinyLlama.  
  **Acceptance:** Done when acceptance is recorded per model license/revision and is available in model details.
- [ ] **071 [P0] Request one-time network authorization.** Respect Strict Offline-Only Mode. Explain and obtain explicit approval for the selected model download without enabling cloud inference.  
  **Acceptance:** Done when download authorization is scoped to the user action and offline mode is restored afterward.
- [ ] **072 [P0] Check storage before download.** Require free space for expected file size plus a safety reserve; show the exact required and available space.  
  **Acceptance:** Done when insufficient storage blocks installation with a clear recovery instruction.
- [ ] **073 [P0] Check memory separately from disk.** Estimate runtime memory independently of model file size and show whether the model is downloadable, loadable now, or loadable only under a reduced context.  
  **Acceptance:** Done when the UI never claims a small file necessarily means low RAM.
- [ ] **074 [P1] Use Android DownloadManager.** Download only the catalog-selected HTTPS file to an app-specific directory such as `getExternalFilesDir("models")`.  
  **Acceptance:** Done when no broad storage permission or public shared-folder write permission is required.
- [ ] **075 [P1] Restrict transfer destinations.** Construct URLs from repository ID + pinned revision + exact filename. Reject user-entered URLs and non-HTTPS schemes.  
  **Acceptance:** Done when catalog is the only authority for remote download sources.
- [ ] **076 [P1] Set safe download defaults.** Default to unmetered/Wi-Fi downloads, visible completion notifications, and no roaming; let user explicitly change mobile-data policy.  
  **Acceptance:** Done when large downloads cannot unexpectedly consume mobile data.
- [ ] **077 [P1] Persist download request state.** Save DownloadManager request ID, model ID, expected file size and revision so the UI can reattach after app restart.  
  **Acceptance:** Done when a running system download is rediscovered after force-stop/relaunch.
- [ ] **078 [P1] Report transfer progress.** Display bytes, percentage, state and estimated size from DownloadManager queries.  
  **Acceptance:** Done when progress is accurate and does not freeze the UI.
- [ ] **079 [P1] Implement user cancellation.** Allow cancellation; remove partial/unverified files and clearly explain whether a new download will be required.  
  **Acceptance:** Done when cancelling never leaves a model marked installed.
- [ ] **080 [P0] Verify byte count and digest.** After successful transfer, compare actual bytes and SHA-256 against the pinned catalog values.  
  **Acceptance:** Done when a single-byte-corrupted test file is rejected and removed/quarantined.
- [ ] **081 [P0] Run bounded GGUF inspection.** Use `OfflineModelInspector` on the completed file and confirm GGUF magic/version, architecture, quantization and expected context metadata.  
  **Acceptance:** Done when the inspector’s result matches the catalog and incompatible files are not registered.
- [ ] **082 [P0] Install atomically.** Move the verified file from temporary name to its canonical model path only after all checks pass.  
  **Acceptance:** Done when interrupted downloads never appear in the active model list.
- [ ] **083 [P0] Register with explicit lifecycle.** Record `sourceRepository`, pinned revision, original filename, license, accepted timestamp, SHA-256, local path, format, quantization and install state.  
  **Acceptance:** Done when Model Registry distinguishes Downloaded, Verified, Indexed, Runtime Ready and Error.
- [ ] **084 [P1] Add manual SAF import fallback.** Keep the existing user-selected file import path for users who download models elsewhere or transfer them offline.  
  **Acceptance:** Done when manual import uses the same validation and license/source metadata prompts.
- [ ] **085 [P1] Add model removal/export controls.** Allow user-requested removal and optional export to a user-selected location; warn that uninstalling QAZ removes app-specific models.  
  **Acceptance:** Done when removing a model does not remove chat history, workspaces or unrelated files.

### 06. Model compatibility, templates and QAZ/Vera integration (086-100)

**Goal:** Make the selected model actually understand prompts, stream useful answers, and operate within the device budget.

- [ ] **086 [P0] Correct SmolLM2 profile.** Use `smollm2-360m-instruct-q8_0.gguf`, Q8_0, approx. 386 MB, ChatML, and a conservative 2K device default.  
  **Acceptance:** Done when profile metadata matches the pinned Hugging Face file and a prompt/stop test passes.
- [ ] **087 [P0] Correct TinyLlama profile.** Use `TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf`, approx. 548 MB, and the source model’s Zephyr-style role markers.  
  **Acceptance:** Done when the profile no longer assumes the stale Q4_K_M file or ChatML template.
- [ ] **088 [P0] Add a TinyLlama template family.** Add `TINYLLAMA` or `ZEPHYR` to `PromptTemplateFamily`, with `<|system|>`, `<|user|>`, `<|assistant|>` and `</s>` stop handling.  
  **Acceptance:** Done when formatted prompts exactly match the selected model template.
- [ ] **089 [P0] Correct Phi-3 filename mapping.** Use the upstream filename `Phi-3-mini-4k-instruct-q4.gguf`, Q4_K_M, approx. 2.2 GB, MIT license.  
  **Acceptance:** Done when QAZ does not expect the old synthetic `q4_k_m.gguf` filename.
- [ ] **090 [P0] Keep Phi-3 context bounded.** Treat 4096 as the model’s maximum profile, but start at 2048 on-device unless live memory assessment approves 4096.  
  **Acceptance:** Done when the 4K model identity is retained without forcing 4K allocation on a memory-limited phone.
- [ ] **091 [P0] Fix unknown-template fallback.** Do not resolve every unknown model to Phi-3. Return an unresolved/unsupported result and require validated metadata or an explicit supported choice.  
  **Acceptance:** Done when unknown models cannot receive an incorrectly guessed prompt wrapper.
- [ ] **092 [P0] Validate template per catalog row.** Test SmolLM2 ChatML, TinyLlama Zephyr-style and Phi-3 template tokens, end markers and stop sequences.  
  **Acceptance:** Done when each profile has a golden prompt-format test and a short generation smoke test.
- [ ] **093 [P1] Set a safe first-run preset.** Start at temperature 0.7, max tokens 128-256 and conservative context; display settings before advanced users change them.  
  **Acceptance:** Done when the beginner profile returns a response without requiring parameter knowledge.
- [ ] **094 [P0] Integrate QAZ persona.** Apply the selected QAZ system prompt after engine load and keep persona text separate from model weights.  
  **Acceptance:** Done when persona switching changes prompt behavior without changing or rewriting the GGUF file.
- [ ] **095 [P1] Integrate Vera Bishop persona.** Add Vera as a separate persona configuration with distinct voice/prompt rules and explicit selection.  
  **Acceptance:** Done when Vera and QAZ use the same verified runtime without sharing an unintended system prompt.
- [ ] **096 [P1] Preserve private memory controls.** Keep memory, prompt logging and chat retention explicit and user-controlled.  
  **Acceptance:** Done when no raw prompt logging occurs without the user enabling it.
- [ ] **097 [P1] Add a model benchmark page.** Measure load time, first-token delay, tokens/sec, peak app memory and thermal trend for each model on the actual device.  
  **Acceptance:** Done when benchmark values are labelled device-specific measurements, not generic marketing estimates.
- [ ] **098 [P1] Add runtime troubleshooting.** Explain import vs indexed vs downloaded vs verified vs runtime-ready vs generating.  
  **Acceptance:** Done when the user can identify exactly which stage failed and see a safe recovery action.
- [ ] **099 [P1] Add model switching and unload tests.** Switch between installed models, unloading the previous native model and returning to chat.  
  **Acceptance:** Done when only one model is resident and repeated switching does not leak native memory.
- [ ] **100 [P1] Add model integrity rescan.** Recompute file digest before load when the model changed on disk or a registry integrity flag is stale.  
  **Acceptance:** Done when tampered/replaced files cannot be loaded using stale registry metadata.

### 07. Final release, documentation and handoff (101-112)

**Goal:** Package a testable release with complete evidence and honest device status.

- [ ] **101 [P0] Run all release gates on one commit.** Run preflight, unit/Robolectric tests, lint, debug assembly and ARM64 native build from the same commit.  
  **Acceptance:** Done when CI artifacts and logs identify the exact same commit hash.
- [ ] **102 [P0] Complete Galaxy A53 acceptance.** Run the device checklist for update, data continuity, startup, terminal, model download, inference, thermal and offline operation.  
  **Acceptance:** Done when each test is PASS, FAIL with reproduction, or NOT TESTED; no blank status is allowed.
- [ ] **103 [P0] Test first-run model setup.** From a clean install, choose SmolLM2, accept license, download, verify, install, load and generate a response.  
  **Acceptance:** Done when the entire path succeeds without Terminal, Termux, tmux, Ollama or a separate server.
- [ ] **104 [P0] Test Phi-3 resource guard.** Attempt Phi-3 on the device with live memory reporting and conservative context.  
  **Acceptance:** Done when QAZ either loads safely or blocks activation with a clear memory explanation; app must not crash.
- [ ] **105 [P1] Test TinyLlama prompt correctness.** Install the current catalogued TinyLlama Q3_K_M file and verify its special tokens and stopping behavior.  
  **Acceptance:** Done when no raw template tokens leak into user-visible answers.
- [ ] **106 [P0] Verify strict offline generation.** After models are installed, enable airplane mode and generate responses from each model that passed device compatibility.  
  **Acceptance:** Done when network monitors confirm no remote inference request was made.
- [ ] **107 [P0] Update all project docs and source maps.** Update README, master plan, changelog, model catalog, release manifest, migration guide, build guide and recovery guide.  
  **Acceptance:** Done when a new developer can reproduce the build and understand every AI stage.
- [ ] **108 [P1] Generate final asset and architecture maps.** Generate the app source/asset contact sheet and a module-level AI architecture diagram.  
  **Acceptance:** Done when diagrams match the source tree and do not depict unimplemented modules as finished.
- [ ] **109 [P0] Bump release version only at release.** When v17.1 is ready, set `versionName = "17.1"` and `versionCode = 18`; use branch `release/vc18-v17.1`.  
  **Acceptance:** Done when preflight and artifacts confirm the monotonic version bump and the owner approves release.
- [ ] **110 [P0] Produce signed and unsigned artifacts safely.** Build debug APK for testing and release APK/AAB only with owner-controlled signing credentials.  
  **Acceptance:** Done when signing material is never included in source ZIPs or generated documentation.
- [ ] **111 [P1] Create final handoff bundle.** Package Markdown, editable DOCX, PDF, catalog JSON, source audit and implementation prompt.  
  **Acceptance:** Done when every deliverable opens and the ZIP contains no model weights or private keys.
- [ ] **112 [P1] Freeze deferred feature expansion.** Do not add unrelated visual features until stability, real inference, and starter installation acceptance gates pass.  
  **Acceptance:** Done when new features are moved to a later backlog and do not delay the v17.1 milestone.

## 6. Exact beginner installer workflow

The starter installer is an in-app managed workflow, not a shell script and not a Termux command. The user selects an optional model in QAZ AI Model Foundry; QAZ handles the rest.

### User experience sequence

1. User opens **QAZ Companion -> AI Model Foundry**.
2. Screen explains: model downloads require internet; once the file is installed, local generation can work offline.
3. User chooses one model card. SmolLM2 is marked **Recommended first install**. TinyLlama is **Intermediate**. Phi-3 is **Advanced / High memory**.
4. Show exact file size, quantization, license, repository attribution, available free storage, current free RAM and recommended context.
5. User accepts the model license and explicitly authorizes the selected download. Do not turn off Strict Offline-Only globally or silently enable cloud inference.
6. QAZ creates an Android `DownloadManager` request to an app-specific folder such as `getExternalFilesDir("models")`. Use HTTPS only, the pinned revision and exact filename; do not accept a user-entered URL.
7. Show bytes/percentage/state and an Android download notification. Save the DownloadManager request ID so the app can reconnect to it after a restart.
8. When the system reports completion, verify exact byte count and SHA-256 from the pinned catalog. Failed verification means quarantine/delete and no registry install.
9. Run bounded GGUF inspection and compare architecture, quantization, GGUF version, context metadata and template family to the catalog.
10. Rename/move the verified temporary file atomically to the canonical model path. Only then register it as Installed/Verified/Indexed.
11. Run native model load self-test. Only a successful native load changes status to Runtime Ready.
12. Run one small prompt-template smoke test, then offer **Set as default for QAZ** or **Choose Vera**. Do not auto-load multiple models.

### Recommended Android implementation

Use the platform `DownloadManager` for large downloads so the operating system owns transfer retries and download notification. Store files in an app-specific directory, not public Downloads, so broad storage permissions are unnecessary. Persist the request ID/model ID/pinned revision in DataStore or the existing model registry. Query the request after app restart. On successful transfer, verify the file before atomically renaming it. If the user cancels, remove the request and ensure no partial file can be mistaken for an installed model.

**Do not** run a shell command, download an executable runtime binary, dynamically load a `.so` from the model folder, silently contact a cloud inference API, or auto-download all three models. The native inference engine is compiled into the APK; model weights are data files only.

### Storage and memory policy

- Storage requirement = pinned model size + a safety reserve (minimum reserve 256 MB) + enough space for app/system operation. Show the actual calculation to the user.
- The file may be downloaded even when memory is insufficient to load it, but show **Installed - cannot safely load now** and block activation until a new live memory check passes.
- Use `ActivityManager.MemoryInfo` and QAZ telemetry at load time. Account for context/KV cache and native compute buffers; model file size is not the RAM requirement.
- Begin with one resident neural model. Unload the prior model before loading another. Add idle unload and low-memory unload only after lifecycle tests pass.
- For Phi-3, default to 2048 context on phone. Offer 4096 only after live memory assessment and device benchmarks.
- Default to Wi-Fi/unmetered download. Require an explicit per-download choice to use metered data. Never download on roaming by default.

## 7. File-level implementation map

| File / location | Required change |
|---|---|
| `app/build.gradle.kts` | Keep current source baseline; add pinned native dependencies only through CMake/build configuration; add WorkManager only if later needed, not as a substitute for platform download support |
| `scripts/release_preflight.sh` | Parse version from Gradle; verify docs/manifests, secrets, source archive and catalog pins |
| `.github/workflows/ci.yml` | Make unit, lint, APK, PTY NDK and later llama ARM64 lanes fail closed |
| `app/src/main/cpp/CMakeLists.txt` | Add pinned llama.cpp CMake target without breaking QAZ PTY target |
| `app/src/main/cpp/qaz_llama_jni.cpp` (new) | Implement narrow native lifecycle/generation JNI adapter |
| `app/src/main/java/com/example/qaz/companion/EmbeddedLlamaCppRuntime.kt` (new) | Implement `QazLocalInferenceRuntime` using packaged JNI |
| `app/src/main/java/com/example/qaz/companion/NativeLlamaBridge.kt` (new) | Typed Kotlin JNI boundary; no UI references |
| `app/src/main/java/com/example/qaz/companion/StarterModelCatalog.kt` (new) | Parse bundled static catalog; reject placeholders and unpinned rows |
| `app/src/main/java/com/example/qaz/companion/StarterModelDownloadCoordinator.kt` (new) | Create/query/cancel Android DownloadManager jobs |
| `app/src/main/java/com/example/qaz/companion/StarterModelInstaller.kt` (new) | Sequence license, storage check, download, SHA, inspector, atomic move and registry update |
| `app/src/main/java/com/example/qaz/companion/StarterModelStorage.kt` (new) | Canonical app-specific models directory, safe filenames, atomic file operations and export |
| `app/src/main/java/com/example/qaz/companion/QazLocalInferenceDriver.kt` | Add TinyLlama/Zephyr template family; remove guessed Phi-3 fallback |
| `app/src/main/java/com/example/qaz/companion/QazLocalInferenceRuntime.kt` | Update test profiles, capability matrix, states and memory budgeting |
| `app/src/main/java/com/example/qaz/companion/OfflineModelInspector.kt` | Add/verify inspection for completed app-managed file path; preserve SAF manual import |
| `app/src/main/java/com/example/qaz/viewmodel/QazCompanionCoordinator.kt` | Connect installer and embedded runtime lifecycle |
| `app/src/main/java/com/example/qaz/ui/QazCompanionDriverPanel.kt` and new Model Foundry screen | Show optional cards, license, download progress, validation and runtime status |
| `app/src/main/java/com/example/qaz/data/QazDatabase.kt` / entities if needed | Add a forward-only migration only if persistent download records require new Room schema |
| `docs/*` | Update release baseline, model source, AI pipeline, recovery and test evidence |

## 8. Acceptance gates - do not release until P0 gates pass

| Gate | Required proof | Status at plan creation |
|---|---|---|
| Version/release consistency | Preflight passes against current Gradle truth; no stale hardcoded v16 expectation | OPEN |
| Reproducible build | Clean checkout debug APK, test reports, lint results | NOT RE-EXECUTED FOR THIS PLAN |
| Native PTY | ARM64 NDK compile + live A53 PTY lifecycle | NOT VERIFIED HERE |
| Native AI | Packaged JNI loads a GGUF and streams tokens in airplane mode | NOT IMPLEMENTED IN SUPPLIED ARCHIVE |
| Installer integrity | Pinned revision + file size + SHA256 + GGUF metadata all pass | NOT IMPLEMENTED |
| Beginner SmolLM2 flow | Fresh install -> choose -> license -> download -> verify -> load -> prompt -> offline generate | NOT IMPLEMENTED |
| TinyLlama compatibility | Q3_K_M file + Zephyr-style prompt + stop token test | PROFILE NEEDS CORRECTION |
| Phi-3 resource gate | Correct official file + live RAM/context check + no crash | NOT VERIFIED ON DEVICE |
| Data continuity | Update over existing signed build; backup/restore and Room migration tests | NOT VERIFIED ON DEVICE |

## 9. Build and verification commands

Run from the project root after the wrapper permission is fixed:

```bash
bash scripts/release_preflight.sh
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

Run the native build with the project-pinned Android NDK/CMake configured. CI must return a non-zero exit code on any native compile/link failure. After build, inspect package ID, version, permissions and packaged `lib/` contents. On the phone, test only an APK signed with the expected application signing identity; do not uninstall an existing user build merely to bypass a signature mismatch.

## 10. Gemini / AI Studio implementation directive

Use this supplied archive as the sole authoritative project source. Implement the roadmap in order and submit one phase at a time. Before editing, produce a change plan listing exact files. Preserve the app ID, namespace, v17.0 starting version, Room data, signing continuity and all working features. First repair the release/preflight/CI mismatch and make a clean v17.0 baseline build. Then validate on the Samsung Galaxy A53 5G. Next integrate a pinned llama.cpp source tree into the existing CMake/JNI architecture, ARM64-first, with no Termux/tmux and no dynamically loaded user libraries. Only after native generation passes in airplane mode, implement QAZ AI Model Foundry and the three approved catalog options. Pin exact repository revisions and SHA256 before enabling downloads. Use the exact file names, quantizations and prompt templates in Section 4. Never label an inspected model as runtime-ready. Run tests after each phase, show changed files and real logs, and leave unverified hardware gates marked NOT TESTED. Do not add unrelated features until all P0 acceptance gates pass. Phase 7 (tasks 113-144) is explicitly secondary polish and must not delay release-critical work.

## 11. Research references

- SmolLM2 official GGUF repository and file list: https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF
- SmolLM2 instruct model card: https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct
- TinyLlama community GGUF repository and file list: https://huggingface.co/tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF
- TinyLlama base/chat model card: https://huggingface.co/TinyLlama/TinyLlama-1.1B-Chat-v1.0
- Microsoft Phi-3 Mini 4K Instruct official GGUF: https://huggingface.co/microsoft/Phi-3-mini-4k-instruct-gguf
- llama.cpp Android integration/build notes: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- llama.cpp build documentation: https://github.com/ggml-org/llama.cpp/blob/master/docs/build.md
- Hugging Face Hub download guide: https://huggingface.co/docs/huggingface_hub/main/guides/download

**Research note:** Repository filenames, file availability, quantization, license and size are a snapshot. The immutable commit and file hash are release inputs and must be pinned again when the installer is implemented. Do not treat a model-card README table as proof a named file is still present in the current repository tree.

---

**End of original core roadmap. The Phase 7 addendum below extends this master plan without changing the P0/P1 release order.**


---

# ADDENDUM — PHASE 7: QAZ DESKTOP MODE, VISUAL IDENTITY & FLOATING MASCOT

**Priority:** P2 / secondary polish. **Release relationship:** This phase does not block the P0 stabilization, device-validation, native-inference, or beginner model-installer gates. Start it after those core gates are stable, or work on design specifications in parallel without changing release-critical code.

**Why this phase exists:** The screenshots were visual references, not a request to reproduce another platform. They show several different QAZ desktop compositions and two distinct icon languages. This addendum translates them into implementation rules so a code-generation tool does not combine every element into one crowded screen or place desktop-only behavior into the mobile interface.

## A. Exact desktop-mode definition

QAZ Desktop Mode is a **desktop-style workspace rendered inside the QAZ Android application**. It borrows familiar desktop interaction patterns—wallpaper workspace, movable shortcuts, a bottom taskbar/dock, launcher menu, optional status panel and task switching—but it does not replace Android's system launcher and does not, by itself, turn Android into a Linux desktop. Describe Linux terminal/container capabilities separately and only when they actually run.

### Mode boundary contract

| Behavior | Mobile Mode (default) | QAZ Desktop Mode |
|---|---|---|
| Main layout | Compact, touch-first Android app navigation | Desktop workspace canvas with panel, icons and bottom workspace bar |
| Ordinary app icons | Fixed grid/list or existing mobile navigation | User can drag, move, snap to grid and arrange shortcuts |
| Bottom bar | Do not force a desktop taskbar into every mobile screen | Persistent or auto-hide QAZ Workspace Bar |
| Left launcher rail | Use current mobile navigation | Optional collapsible quick-launch/category rail |
| Right device panel | Use existing HUD where appropriate | Optional status/tools panel, not always visible |
| QAZ floating mascot | The one exception: may be dragged and gently bounced inside the QAZ app | May be positioned as a desktop widget; normal desktop shortcuts remain independently movable |
| Window/task controls | Existing mobile navigation/back behavior | Desktop-like active-app indicators and quick switching where supported |

Do not move, free-float or expose ordinary app icons as draggable objects in Mobile Mode. The QAZ mascot/bubble is the only exception, and it remains confined to the QAZ application surface; do not request Android's system-wide overlay permission for this feature.

### Desktop layout anatomy

1. **Wallpaper canvas:** The center is an open, uncluttered workspace. The original QAZ artwork is the background. Desktop shortcut icons are arranged in a responsive grid or deliberately saved positions, never randomly scattered.
2. **Top information strip:** Optional small QAZ identity/workspace label and truthful device indicators. Show only values actually available to QAZ; do not fabricate operating-system status.
3. **Left quick-launch rail:** Optional, collapsible Home, Files, Terminal, Settings, Applications, System Tools, Network, Media, Games, Help and Power destinations. Users may pin, hide or reorder categories. Keep labels short and readable.
4. **Bottom QAZ Workspace Bar:** One coherent bar, not multiple competing docks. Left zone: launcher/menu and workspace indicator. Center zone: pinned shortcuts and supported active-app indicators. Right zone: actual connectivity/audio/battery state, clock and date. On narrow displays, allow compact icons, overflow and auto-hide.
5. **Optional right status panel:** Device HUD, storage, power/thermal indicators and QAZ rescue tools. It is a collapsible widget panel; it must not be mandatory on every layout or duplicate the top/bottom status indicators.
6. **Folders and orb groups:** App groups can appear as original QAZ translucent folder-orbs containing small medallion/glyph badges. Opening the orb reveals a tidy folder sheet. The orb is a QAZ visual treatment, not a copy of another product's branding.

### Three reference compositions — selectable presets, not simultaneous requirements

- **Preset A — Neon Canvas (1001048803):** An open wallpaper canvas, thin neon-outline circular icons, compact left shortcuts, and a translucent bottom workspace bar. Favor clean spacing and a strong view of the wallpaper.
- **Preset B — Glass Medallion (1001048804; 1001048805 is an exact duplicate):** Glossy, dimensional, coin-like medallion icons, a stronger left category rail, a bottom app dock/workspace bar and an optional theme-preview card. Favor rich materials without stacking too many panels.
- **Preset C — Rescue Status (1001048806):** Larger icon grid on the left, prominent QAZ wallpaper/character space, an optional right-side system status and rescue-tools panel, and a bottom workspace bar. Favor visibility of device tools.

Users select one composition from Desktop Appearance. They may change icon pack independently from layout preset. Do not render A, B and C simultaneously. Use responsive breakpoints so the A53 portrait view remains usable; wide layouts may show the complete rail/canvas/status-panel arrangement.

## B. QAZ alternative icon pack specification

The screenshots contain distinct icon languages. Keep them as separate selectable packs, with a consistent icon-role map so Files always means Files, Terminal always means Terminal, and Power always means Power.

1. **Neon Outline Glyph Pack:** Crisp, high-contrast pictograms centered inside thin circular neon rings. Cyan/blue primary strokes with violet/magenta accents. Minimal internal detail; best for the clean Neon Canvas preset.
2. **Nebula Glass Medallion Pack:** Convex glass/metal coin-like app badges with controlled reflections, colored enamel centers and a strong circular rim. Use original QAZ-drawn glyphs or emblems; best for the Glass Medallion preset.
3. **Rescue Utility Pack:** Function-first symbols with clearer silhouettes and stronger semantic colors (for example, terminal/cyan, files/gold, settings/blue, power/red). Prioritize instant recognition and high-contrast variants; best for Rescue Status.
4. **QAZ Signature Pack:** Original QAZ crest, QAZ bubble/mascot badge and QAZ-specific service marks. It is the brand identity set, not a substitute for ordinary app-function icons.

All packs must share the same semantic asset IDs and accessible labels. Theme changes may alter artwork, material, rim, sheen and color treatment, but must not silently change what an icon launches. Folder-orb shells may be applied over any pack as a separate desktop treatment.

## C. Bouncing QAZ icon — the single mobile-mode exception

Treat the QAZ bubble as a small interactive fidget widget contained inside QAZ. It is not an Android-wide overlay and does not make every mobile app icon movable.

- **Drag:** The user can pick up the QAZ bubble, move it with the finger and release it anywhere inside safe workspace bounds.
- **Inertia:** On release, use the measured drag velocity for a short, bounded glide. Avoid unbounded acceleration or endless motion.
- **Wall bounce:** When the bubble reaches the QAZ content area's safe edge, reflect the movement vector with configurable damping. The icon may bounce/slide off the inside wall and settle; it must not cross the system status/navigation areas, cover critical controls or disappear behind the taskbar.
- **Rest state:** Stop animation when energy falls below a threshold. No perpetual physics loop while idle. Respect system Reduce Motion and QAZ Battery Saver.
- **Gesture contract:** Tap opens the QAZ quick panel/companion. Drag moves the bubble. Long-press opens appearance/behavior options. Double-tap may trigger a brief signature flourish only if it does not conflict with tap-to-open; document the priority and test it.
- **Optional feedback:** Short sound and haptic responses are user-configurable and off when system/QAZ mute or quiet mode is active. No sound should play on every frame or every collision.
- **Persistence:** Remember the last safe position per display size/orientation. On resize/rotation, clamp the bubble to the nearest valid edge instead of restoring an off-screen coordinate.
- **Accessibility:** Provide a keyboard/focus alternative, TalkBack label and a non-drag route to open the same QAZ panel. The widget must not block screen-reader navigation.

## D. Naming, trademark and asset provenance policy

**Internal design references are explanatory only.** Names such as PS Vita, Windows-style taskbar or VLC may appear in planning notes to communicate a familiar interaction or capability. They are not QAZ product names, theme names, logos, app labels, marketing claims or evidence of affiliation.

Use original QAZ-facing terms:

| Reference wording used only to explain an idea | QAZ product terminology |
|---|---|
| “PS Vita-style bubble/folder layout” | **QAZ Orb Folders** / **Nebula Orb Launcher** |
| “Windows-style bottom taskbar” | **QAZ Workspace Bar** |
| “VLC-like built-in media player” | **QAZ Media Hub** or **QAZ Media Player** |
| “Linux desktop-style mode” | **QAZ Desktop Mode** (desktop-style workspace inside the Android app) |
| “PS Vita bubble icons” | **QAZ Glass Medallion Pack** or **QAZ Orb Icon Pack** |

Rules:
- Do not use third-party names in QAZ app titles, feature labels, theme-pack names, app-store copy, screenshots, splash screens, package identifiers or promotional artwork unless a documented compatibility reference is genuinely necessary.
- Do not use third-party logos, proprietary icons, character art, copied screenshots, distinctive sound effects, proprietary typefaces or copied source code as QAZ assets. Create original QAZ assets or use assets with documented licenses/permissions.
- Do not recreate a product's exact branded screen or overall visual presentation. Extract the functional requirement (for example, “movable icons and a bottom taskbar”) and implement it with QAZ layout, artwork, iconography, typography, motion and color choices.
- Preserve required notices and attribution for open-source libraries, media codecs, fonts, model weights and other third-party materials. Renaming a UI label is not permission to remove a license notice.
- In developer compatibility documentation, third-party product names may be used factually where necessary to identify an actual supported format or external app. Mark them as third-party trademarks and state that there is no affiliation or endorsement where appropriate. Prefer generic wording in the product UI, such as “Open with a compatible installed player.”
- Add an asset provenance record for every icon, wallpaper, sound, font, animation and model: creator/source, license, permission evidence, modifications, attribution requirements and intended distribution.
- Before public distribution, run a trademark clearance search for QAZ, QAZ GEMSTONE, proposed feature/theme names and logos in the intended software/service categories. Search exact, similar-sounding, visual and related-goods marks; review live records and common-law uses. Obtain qualified trademark/legal review for unresolved conflicts. A renamed label alone does not guarantee clearance.

**Legal accuracy note:** In the United States, copyright generally does not protect ideas, systems or methods as such, but it can protect their specific artistic/software expression. Names and short phrases are generally outside copyright but may be protected as trademarks. Trademark risk depends in part on similarity and related goods/services; product appearance may raise separate trade-dress questions. This is a practical product-development checklist, not a legal opinion or guarantee against claims.

## E. Phase 7 implementation checklist — P2 / optional polish (113-144)

Complete this phase after the core P0/P1 gates are stable. It can be implemented in small sub-branches; each item has a testable acceptance condition.

- [ ] **113 [P2] Create a QAZ terminology registry.** Add a maintained glossary for official product, mode, launcher, taskbar, media, icon-pack and folder names. **Acceptance:** A reviewer can distinguish official QAZ names from internal reference language.
- [ ] **114 [P2] Rename third-party-inspired UI labels.** Replace vendor/platform product names in QAZ-owned labels with the original QAZ terms in Section D. Do not rename actual third-party dependencies or package attribution. **Acceptance:** Screens, accessibility labels, settings, onboarding and marketing metadata use approved QAZ names.
- [ ] **115 [P2] Separate compatibility references from branding.** Keep necessary third-party names only in factual compatibility/dependency notices. **Acceptance:** A source scan reports no unapproved brand string in user-facing resources; allowlisted legal/dependency notices remain intact.
- [ ] **116 [P2] Audit visual/audio asset provenance.** Inventory icon, wallpaper, sticker, font, sound and motion assets with creator, source and license data. **Acceptance:** Every distributed asset has a documented origin and permitted-use basis.
- [ ] **117 [P2] Create original QAZ replacements where provenance is missing.** Re-draw or replace uncertain logos, glyphs, sounds and artwork rather than assuming reference images grant reuse rights. **Acceptance:** No asset with unknown ownership is included in the release pack.
- [ ] **118 [P2] Add a pre-release name/mark clearance task.** Search exact and similar QAZ names and planned feature names; escalate possible conflicts for qualified review. **Acceptance:** Clearance notes are stored with the release checklist; no claim of guaranteed legal safety is made.
- [ ] **119 [P2] Add automated branding/asset lint.** Scan UI strings, app metadata and asset manifests for blocked reference terms, unlicensed assets and missing attribution. Use a small allowlist for factual compatibility/license notices. **Acceptance:** CI blocks unapproved terms/assets and provides file/line paths.
- [ ] **120 [P2] Define Desktop Mode as an in-app workspace.** Document that it is a desktop-style QAZ interface inside Android, not a replacement Android home launcher or proof of a Linux kernel desktop. **Acceptance:** README, settings and onboarding describe scope accurately.
- [ ] **121 [P2] Add an explicit mode selector.** Provide Mobile Mode and QAZ Desktop Mode as separate layout states with a clear transition and persisted selection. **Acceptance:** Mode changes do not reset user data, desktop positions or app settings.
- [ ] **122 [P2] Preserve Mobile Mode behavior.** Keep ordinary icons in the existing touch-first grid/list; do not expose desktop drag/drop or a forced taskbar here. **Acceptance:** Mobile-mode UI regression tests confirm only the QAZ mascot is freely movable.
- [ ] **123 [P2] Build the desktop safe-area canvas.** Define wallpaper, top panel, left rail, workspace canvas, optional right panel and bottom bar as distinct Compose regions. **Acceptance:** No region overlaps Android insets or touch-critical controls at A53 portrait/landscape sizes.
- [ ] **124 [P2] Implement a truthful top information strip.** Display QAZ/workspace identity and only device states available from Android APIs. **Acceptance:** No fabricated CPU frequency, RAM, network or battery values are shown.
- [ ] **125 [P2] Implement a configurable left quick-launch rail.** Add show/hide, collapse, pin, reorder and category grouping. **Acceptance:** User configuration persists across restart and does not change app identity or permissions.
- [ ] **126 [P2] Add the optional right status/tools panel.** Reuse verified device HUD values and QAZ rescue shortcuts; keep it collapsible. **Acceptance:** Panel can be disabled and no information is duplicated confusingly across panels.
- [ ] **127 [P2] Implement the QAZ Workspace Bar.** Add launcher/workspace zone, pinned/active app zone and a system-tray/clock zone. **Acceptance:** One coherent bottom bar works in desktop mode and adapts to narrow screens without a second competing dock.
- [ ] **128 [P2] Add taskbar app-state behavior.** Distinguish pinned shortcuts from active QAZ screens/windows; provide supported quick switching and clear active indicators. **Acceptance:** Every indicator corresponds to an actually open/active QAZ destination; unsupported true OS windows are not implied.
- [ ] **129 [P2] Enable ordinary icon movement only in Desktop Mode.** Add edit/drag behavior, grid snapping, collision/overlap handling, reset-to-grid and context actions. **Acceptance:** Icons remain within the canvas and their positions persist across restart.
- [ ] **130 [P2] Add QAZ Orb Folders.** Permit dropping an app shortcut onto another compatible folder target or using Create Folder; show a translucent orb with a small badge preview. **Acceptance:** Folder membership is persisted, reversible and accessible without relying on color alone.
- [ ] **131 [P2] Persist responsive layouts.** Store semantic grid cells/anchors rather than raw screen pixels; reflow safely on rotation, density changes and display resizing. **Acceptance:** No icon is lost off-screen after orientation changes.
- [ ] **132 [P2] Add selectable desktop composition presets.** Implement Neon Canvas, Glass Medallion and Rescue Status as separate presets described in Section A. **Acceptance:** Selecting one preset applies a coherent layout; it does not render all panels at once.
- [ ] **133 [P2] Add Neon Outline Glyph icon pack.** Create original high-contrast circular glyphs with consistent role semantics. **Acceptance:** Pack passes icon-role, size, contrast and launch-target tests.
- [ ] **134 [P2] Add Nebula Glass Medallion icon pack.** Create original dimensional coin/orb badges with controlled gloss and reflections. **Acceptance:** Icons remain legible at launcher size and do not obscure the underlying function glyph.
- [ ] **135 [P2] Add Rescue Utility icon pack.** Create function-first, high-contrast utility icons for system, files, terminal, rescue, power and connectivity. **Acceptance:** Each icon remains distinguishable in monochrome/high-contrast accessibility mode.
- [ ] **136 [P2] Keep icon pack independent from layout preset.** Permit a user to pair any approved icon pack with any supported layout. **Acceptance:** Changing icons does not rearrange shortcuts or alter launch targets.
- [ ] **137 [P2] Add pack manifests and validation.** Define semantic asset ID, resolution, animation state, foreground/background, contrast variant, license and attribution metadata. **Acceptance:** Invalid or incomplete packs are rejected with a readable diagnostic.
- [ ] **138 [P2] Add icon readability and accessibility variants.** Include reduced-gloss/high-contrast variants, accessible labels, focus state and scalable hit areas. **Acceptance:** TalkBack and keyboard users can identify and activate every desktop shortcut.
- [ ] **139 [P2] Preserve the QAZ mascot as the mobile-mode exception.** Keep the bubble within the QAZ app view only; do not request system overlay permission. **Acceptance:** It can be moved in Mobile Mode while all other ordinary app shortcuts stay fixed.
- [ ] **140 [P2] Implement damped drag-and-bounce physics.** Track finger movement, apply short release inertia and reflect from the safe workspace edges with configurable damping. **Acceptance:** Motion settles quickly, cannot escape the content bounds, and does not block other controls.
- [ ] **141 [P2] Add mascot gesture and feedback settings.** Define tap-to-open, drag-to-move, long-press-to-customize and optional double-tap flourish; add independent sound/haptic and Reduce Motion controls. **Acceptance:** Gestures do not double-trigger; mute/quiet/reduced-motion settings are respected.
- [ ] **142 [P2] Test mode and mascot persistence.** Test mode switching, orientation, app restart, touch cancel, multi-touch, accessibility navigation and screen resizing. **Acceptance:** The mascot never becomes lost, stuck or inaccessible and Mobile Mode remains uncluttered.
- [ ] **143 [P2] Profile desktop rendering and battery cost.** Measure frame pacing, memory, idle CPU and battery usage with each icon pack/panel combination. **Acceptance:** Static states do not run continuous animation loops; reduced-effects mode disables decorative motion.
- [ ] **144 [P2] Add a dedicated Phase 7 implementation brief.** Give code-generation tools the exact mode boundary, panel anatomy, presets, icon packs, motion rules and naming restrictions from this addendum. **Acceptance:** A generated implementation plan names the correct modules and does not place desktop-only drag behavior in Mobile Mode.

## F. Phase 7 file-level implementation map

| Likely location (confirm exact paths against source before editing) | Responsibility |
|---|---|
| `app/src/main/res/values/strings.xml` and Compose UI labels | Replace QAZ-owned labels with approved QAZ terminology; preserve factual notices |
| New `docs/QAZ_TERMINOLOGY_REGISTRY.md` | Official product and feature names; reference-only vocabulary |
| New `docs/ASSET_PROVENANCE_REGISTER.md` | Creator/source/license and attribution for every distributed visual/audio asset |
| New `scripts/check_branding_assets.py` | CI scan for blocked UI terms and missing asset provenance |
| Existing desktop/home Compose route and view model | Explicit Mobile/Desktop mode state and navigation |
| New `QazDesktopWorkspace.kt` | Desktop canvas and layout composition |
| New `QazWorkspaceBar.kt` | Bottom launcher/pinned/active/tray bar |
| New `QazDesktopLauncherRail.kt` | Optional left quick-launch rail |
| New `QazDesktopStatusPanel.kt` | Optional right HUD/rescue panel |
| New `QazDesktopLayoutPreset.kt` | Neon Canvas, Glass Medallion and Rescue Status presets |
| New `QazIconPackRegistry.kt` / pack manifest model | Semantic icon mapping and independent theme-pack switching |
| New `QazFloatingMascotController.kt` | Constrained drag, inertia, bounce, persistence and accessibility controls |
| Compose UI tests / screenshot tests | Mode separation, responsive layout, icon movement and mascot behavior |

Do not create these files blindly: inspect the actual source tree first, reuse existing components where sound, and list exact changed paths before editing.

## G. Phase 7 completion gate

Phase 7 is complete when all of the following are demonstrated:

- Mobile Mode remains touch-first; ordinary icons are not movable there.
- Only the QAZ mascot is movable in Mobile Mode, and it never becomes a system-wide overlay.
- Desktop Mode has a QAZ Workspace Bar, open wallpaper canvas, movable/snap-to-grid shortcuts and optional panels.
- Neon Outline, Nebula Glass Medallion and Rescue Utility are selectable packs with the same semantic app mapping.
- At least three desktop layout presets are selectable; the screen does not stack all reference panels simultaneously.
- The mascot's damped bounce settles, respects safe bounds, accessibility and reduced-motion settings.
- All branding strings are QAZ-native; necessary third-party notices/attributions remain accurate.
- Visual, touch, rotation, restart, accessibility, battery and UI regression tests pass on the A53 and supported emulator sizes.

**Release priority:** P0/P1 core stabilization and native AI remain first. Phase 7 is P2 polish and must not delay those gates.

## H. User reference images

The following reference board converts the four supplied screenshots into three distinct design presets. The two files `1001048804.png` and `1001048805.png` are exact duplicates. The board is interpretive art direction; it is not proof that any feature is implemented.

![QAZ Desktop Mode reference board](QAZ_PHASE7_DESKTOP_REFERENCE_BOARD.jpg)

## I. Phase 7-specific Gemini / AI Studio directive

Implement Phase 7 only after the roadmap's P0/P1 acceptance gates are stable. First inspect the existing Compose desktop/home code and report the exact files to reuse or change. Do not create a new parallel launcher if an existing one can be extended safely. Implement an explicit `MobileMode` and `DesktopMode`. In Mobile Mode preserve the existing touch-first layout and keep all normal application shortcuts fixed; only the QAZ floating mascot bubble may be dragged. Constrain the mascot to the QAZ app content area, give it short damped release inertia and safe-edge bounce, then stop its animation; do not request Android overlay permission. In Desktop Mode build a wallpaper canvas, optional collapsible left rail, one bottom `QAZ Workspace Bar`, optional right status/rescue panel, and a grid of draggable/snap-to-grid application shortcuts. Implement Neon Canvas, Glass Medallion and Rescue Status as three selectable presets, not one combined layout. Add Neon Outline Glyph, Nebula Glass Medallion and Rescue Utility icon packs with identical semantic icon IDs and accessibility labels. The QAZ icon pack and Orb Folders remain original QAZ artwork. Replace third-party-inspired UI labels with QAZ-native terms; keep necessary open-source notices and factual compatibility attributions. Do not copy third-party logos, character art, audio, screenshots, source code or distinctive branded screen designs. Add an asset provenance register and automated string/asset checks. Test portrait, landscape, restart, layout persistence, TalkBack, reduced motion, mute, battery and safe-area behavior. Show the exact changed files and test logs; do not claim physical-device tests that were not run.

## J. Phase 7 reference and legal research notes

- USPTO, *Likelihood of Confusion*: https://www.uspto.gov/trademarks/search/likelihood-confusion
- USPTO, *Federal Trademark Searching*: https://www.uspto.gov/trademarks/search/federal-trademark-searching
- USPTO, *Comprehensive Clearance Search*: https://www.uspto.gov/trademarks/search/comprehensive-clearance-search-similar-trademarks
- U.S. Copyright Office, *What Does Copyright Protect?*: https://www.copyright.gov/help/faq/faq-protect.html
- U.S. Copyright Office, *Copyright Basics* (Circular 1): https://www.copyright.gov/circs/circ01.pdf

These public references explain general U.S. copyright/trademark concepts; they do not determine whether a particular QAZ name, icon or layout is legally clear. Seek qualified legal advice for commercial/public release decisions.

### Quick pre-release naming and asset check

- [ ] Search exact and similar QAZ names, pronunciations, logos and proposed feature/theme names in federal trademark records, relevant state records and the wider marketplace.
- [ ] Check related software, mobile-app, media and online-service goods/services; do not rely only on an exact-word search.
- [ ] Review live and potentially relevant common-law uses; record the search date, terms, results and reviewer.
- [ ] Search prominent logo/design elements when a mark includes original graphic artwork.
- [ ] Confirm every shipped icon, wallpaper, sound, font, animation and model has a known source, license/permission and required attribution.
- [ ] Preserve open-source, codec and model notices even when QAZ renames its own UI labels.
- [ ] Record independent creation evidence for original QAZ UI/artwork; escalate uncertain similarities for qualified legal review before public promotion or distribution.
