# QAZ GEMSTONE Remaster v2.0 — Phase 0: Baseline, Inventory & Release Truth (`RV2.00`)

**Status:** COMPLETE (`P0` Baseline Locked)  
**Specification Reference:** [`/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md`](../../public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md)  
**Prior Milestone Completed:** Q Evolution 1,000-Step Masterplan (`QE.0001`–`QE.1000`, `1000/1000` COMPLETE — handed off at `QE.1000`)  
**Next Phase:** **Phase 1 (`RV2.01`) — Shared KMP Contracts & Desktop Vertical Slice (`P0`)**

---

## 1. Gradle Module Graph & Compile Truth

- **`settings.gradle.kts`:** Includes `:app` only (`rootProject.name = "QAZ GEMSTONE"`).
- **`app/build.gradle.kts`:** Applies `android.application`, `kotlin.compose`, `secrets`, and `google.services` plugins. Kotlin Multiplatform (`kotlin.multiplatform`) and Compose Multiplatform desktop targets are **not yet configured** (`NOT BUILT` — scheduled for Phase 1).
- **Preserved Android Identity (Immutable):**
  - `applicationId = "com.aistudio.qazgemstone.kxmpzq"`
  - `namespace = "com.example"`
  - `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)`
  - Room DB `qaz_gemstone_workspace.db` `version = 2` with explicit `MIGRATION_1_2` (zero destructive fallback).
  - Signing configs (`release`, `debugConfig`) preserved untouched.

---

## 2. Canonical Version Metadata Reconciliation (P0 Resolved)

Prior drift detected across active files has been reconciled without ever lowering an already-incremented `versionCode`:

| File | Before Phase 0 | After Phase 0 (Canonical Truth) |
|---|---|---|
| `app/build.gradle.kts` | `versionCode = 28`, `versionName = "28.0"` | `versionCode = 28`, `versionName = "28.0"` (unchanged canonical authority) |
| `config/qaz-version.properties` | `28` / `"28.0"` (stale comment referencing reset to `1`) | `28` / `"28.0"` (`minObservedVersionCode = 28`, monotonic comment reconciled) |
| `README.md` | Stale `versionCode = 24` / `"24.0"` | Reconciled to `versionCode = 28` / `"28.0"` (`Beta_Version 1.0`, next `29 / 1.01`) |
| `docs/MASTER_PLAN.md` | Stale `versionCode = 24` / `"24.0"` | Reconciled to `versionCode = 28` / `"28.0"` (`Beta_Version 1.0`, next `29 / 1.01`) |

Runtime verification is enforced via `BetaVersionAuditLogger.verifyVersionTruthIntegrity()` and `QazRemasterV2BaselineAuditEngine.runPhase0BaselineAudit()`.

---

## 3. Source-Backed Repository Inventory (Measured Directly on Disk)

| Category | Verified Count | Scope / Honest Note |
|---|---:|---|
| Main Kotlin files (`app/src/main/**/*.kt`) | 330+ | Android host, Compose UI, contracts, engines (`QE.0001`–`QE.1000` + `RV2.00`) |
| Test Kotlin files (`app/src/test/**/*.kt`) | 80+ | JVM unit + Robolectric/Compose suites (physical Galaxy A53 5G remains `NOT TESTED`) |
| Bundled QAZ Python files (`app/src/main/**/*.py`) | 18 | Bundled stdlib/bridge `.py` assets executed by `PythonContainerEngine` |
| Native C++/CMake files (`app/src/main/cpp/**/*`) | 8 | Android `qazpty` + optional pinned `qazllama`; POSIX host smoke only |
| `public/assets/aistudio/` Vera `.py` files | 0 | Not present in this workspace; must be recovered as versioned source in Phase 5 |
| Godot/3D assets (`.gd`, `.tscn`, `.glb`, `.gltf`, `.blend`, `.godot`) | 0 | Not present in this workspace; must be recovered before Phase 7 visual render tests |

---

## 4. Honest Per-Platform Maturity Matrix

| Subsystem | Source Anchor | Android | Windows 11 x64 | Linux Ubuntu x86_64 | Honest Disclosure |
|---|---|---|---|---|---|
| Application Host & Packaging | `settings.gradle.kts`, `app/build.gradle.kts` | `PACKAGED` | `NOT BUILT` | `NOT BUILT` | Only Android `:app` compiles today; desktop JVM host begins in Phase 1. |
| Platform-Neutral Contracts | `contracts/QazPlatformNeutralContracts.kt`, `engines/QazKmpDomainContractEngine.kt` | `UNIT TESTED` | `PRESENT IN SOURCE` | `PRESENT IN SOURCE` | Pure contract logic unit-tested on JVM; awaiting KMP `:shared` extraction. |
| Terminal PTY & Shells | `app/src/main/cpp/CMakeLists.txt`, `terminal/QazPtySession.kt` | `PARTIAL` | `NOT BUILT` | `PRESENT IN SOURCE` | Android falls back to `/system/bin/sh` without NDK; CMake lacks `WIN32` ConPTY branch. |
| Python Runtime | `engines/PythonContainerEngine.kt` | `UNIT TESTED` | `NOT BUILT` | `NOT BUILT` | Labelled honestly as `QAZ Safe Script Subset (Not CPython)`; CPython 3.12 begins in Phase 4. |
| XDG & Known Folders Storage | `engines/QazDesktopPackagingSpecGenerator.kt` | `UNIT TESTED` | `PRESENT IN SOURCE` | `PRESENT IN SOURCE` | Phase 0 fixed Linux `L4_PYTHON_STORAGE` from `$XDG_CACHE_HOME` to `$XDG_DATA_HOME` and tagged JSON `SPEC_ONLY_NOT_BUILT`. |
| Local AI (`llama.cpp`/LiteRT/ONNX) | `app/src/main/cpp/llama_cmake/`, `companion/EmbeddedLlamaCppRuntime.kt` | `PARTIAL` | `NOT BUILT` | `NOT BUILT` | Pinned recipe & loopback runtime tested; native binaries per OS/ABI begin in Phase 6. |
| Vera Persona & 3D Avatar | `companion/QazPersonaAndMemoryStore.kt` | `PARTIAL` | `BLOCKED` | `BLOCKED` | `0` Vera `.py` files and `0` Godot/`.glb` assets present in workspace; external recovery needed. |
| Physical Device Acceptance | `docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | Samsung Galaxy A53 5G and live Win11/Linux installs remain unexecuted in cloud container. |

---

## 5. CMake Native Split Plan (For Phase 3 & Phase 6)

`app/src/main/cpp/CMakeLists.txt` currently splits only `if(ANDROID)` vs `else()` (linking POSIX `util`). Remaster v2.0 Phase 3 will replace `else()` with explicit OS/ABI branches:
- `if(ANDROID)` -> `qazpty` (`arm64-v8a`, `x86_64`) + optional pinned `qazllama` (`arm64-v8a`, `x86_64`).
- `elseif(WIN32)` -> `qaz_conpty` using Win32 `CreatePseudoConsole` (`kernel32`), zero POSIX `libutil` dependency.
- `elseif(UNIX)` -> `qaz_posix_pty` using `openpty`/`termios`/`SIGWINCH` with `libutil` only where required on Linux.

---

## 6. Python 3.12 x OS x ABI Compatibility Baseline (For Phase 4)

- **Android:** Chaquopy embedded CPython 3.12 (`arm64-v8a` / `x86_64`) with build-time pinned Android wheels; **LiteRT** for `.tflite` inference (no claim of `pip install tensorflow`).
- **Windows 11 x64:** Managed/native CPython 3.12 per-project venv; native Windows CPU TensorFlow vs **WSL2 GPU** explicitly separated.
- **Linux Ubuntu 22.04/24.04 x86_64:** Managed/native CPython 3.12 per-project venv respecting PEP 668 externally-managed distro Python; native CPU/CUDA per upstream matrix.
- **Restricted Mode:** `PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL = "QAZ Safe Script Subset (Not CPython)"` remains strictly opt-in and never silently substitutes for CPython failures.

---

## 7. P0 / P1 / P2 Phase Execution Tracker

- [x] **Phase 0 (`RV2.00`, P0):** Baseline, Inventory & Release Truth *(COMPLETE)*
- [ ] **Phase 1 (`RV2.01`, P0):** Shared KMP Contracts & Desktop Vertical Slice *(NEXT)*
- [ ] **Phase 2 (`RV2.02`, P0):** Persistence & Portable Workspace Abstraction
- [ ] **Phase 3 (`RV2.03`, P0):** Real Multi-Platform Terminal & Programmer Keyboard
- [ ] **Phase 4 (`RV2.04`, P0):** CPython 3.12 Runtime & Scientific Package Matrix
- [ ] **Phase 5 (`RV2.05`, P0/P1):** Vera Bishop Package Restoration & Python/Kotlin Bridge
- [ ] **Phase 6 (`RV2.06`, P1):** Local AI Backend Parity (`llama.cpp`, LiteRT, ONNX Runtime)
- [ ] **Phase 7 (`RV2.07`, P1):** Avatar Renderer Asset Recovery & Godot/Filament Bake-Off
- [ ] **Phase 8 (`RV2.08`, P1):** UI/UX Remaster — QAZ Neural Cyberdeck
- [ ] **Phase 9 (`RV2.09`, P2):** Developer Workbench Expansion (LSP, DAP, Git, Notebooks, Plugins)
- [ ] **Phase 10 (`RV2.10`, P2):** QAZ Link Phone-to-Desktop Pairing & Encrypted Sync
- [ ] **Phase 11 (`RV2.11`, P0-Release):** Release Hardening, Signed Packages & Hardware Sign-Off
