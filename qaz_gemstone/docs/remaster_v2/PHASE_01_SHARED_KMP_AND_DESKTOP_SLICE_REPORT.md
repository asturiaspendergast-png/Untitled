# QAZ GEMSTONE Remaster v2.0 — Phase 1: Shared KMP Contracts & Desktop Vertical Slice (`RV2.01`)

**Status:** COMPLETE (`P0` Vertical Slice Verified)  
**Specification Reference:** [`/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md`](../../public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md) (§2, §15 Phase 1, §17.2 Prompt B)  
**Prior Milestone Completed:** Phase 0 (`RV2.00`) — Baseline, Inventory & Release Truth  
**Next Phase:** **Phase 2 (`RV2.02`) — Persistence & Portable `.qazproj` Workspace Abstraction (`P0`)**

---

## 1. Real Multi-Module Gradle Graph

`settings.gradle.kts` now compiles three cooperating Gradle modules while keeping the Android `:app` identity, namespace, and signing configs untouched:

| Gradle Module | Plugin / Targets | Role |
|---|---|---|
| `:shared-contracts` | `org.jetbrains.kotlin.multiplatform` (`commonMain`, `jvmMain`, `jvmTest`) | Single canonical source of truth for all Android-free QAZ contracts, serialization, capability negotiation, terminal session contracts, and `QazSharedWorkspaceCoordinator`. |
| `:app` | `com.android.application` (`minSdk 26`, `targetSdk 36`, `versionCode 28`) | First-class Android host consuming `project(":shared-contracts")` via `QazAndroidHostPlatformBundle` with zero duplicate contract files. |
| `:desktop-app` | `org.jetbrains.kotlin.jvm` + `application` | Runnable Windows 11 & Linux JVM Desktop vertical slice consuming `project(":shared-contracts")` via `QazDesktopPlatformBundle`, dark Cyberdeck Swing UI, and `--headless-check` verification mode. |

---

## 2. Extracted Single-Source-of-Truth Contracts (`:shared-contracts`)

Moved out of `app/src/main/java/com/example/qaz/contracts/` into `shared-contracts/src/` so Android and Desktop share identical compiled bytecode:

- `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazPlatformNeutralContracts.kt`
- `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazContractSerializationSuite.kt`
- `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt`
- `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazCrossPlatformHostAdapters.kt` *(NEW: typed `QazHostPlatformBundle`, `QazWorkspaceDirectoryMap`, `QazSubsystemStatusCard`, and `QazSharedWorkspaceCoordinator`)*
- `shared-contracts/src/jvmMain/kotlin/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt`

---

## 3. Honest Platform Maturity & Remaining Gaps

No fake terminal, Python, LLM, or 3D avatar services were added on desktop. Every unbuilt subsystem displays an explicit `NOT BUILT` or `BLOCKED` badge in both `:desktop-app` and Android's Phase 1 Studio Card:

| Component | Android (`:app`) | Windows 11 x64 (`:desktop-app`) | Linux x86_64 (`:desktop-app`) | Honest Status Note |
|---|---|---|---|---|
| KMP `:shared-contracts` | `UNIT TESTED` | `UNIT TESTED` | `UNIT TESTED` | Compiled & tested with zero `android.*` / `androidx.*` imports. |
| Desktop JVM Vertical Slice | N/A | `UNIT TESTED` | `INTEGRATION TESTED` (`--headless-check` + `installDist`) | Runnable JVM distribution built on Linux host; Compose Multiplatform desktop UI renderer remains staged cleanly behind `QazSharedWorkspaceCoordinator`. |
| Native OS Installers (`.MSI` / `.DEB`) | APK `PACKAGED` | `NOT BUILT` | `NOT BUILT` | Requires dedicated Windows x64 and Ubuntu CI runners (Phase 11). |
| Native PTY / ConPTY Shell | `PARTIAL` (`/system/bin/sh` fallback) | `NOT BUILT` | `NOT BUILT` | Scheduled for Phase 3 (`RV2.03`). |
| CPython 3.12 & Wheels | `PARTIAL` (Safe Script Subset) | `NOT BUILT` | `NOT BUILT` | Scheduled for Phase 4 (`RV2.04`). |
| Vera Bishop Tree & 3D Avatar | `PARTIAL` / `BLOCKED` | `BLOCKED` | `BLOCKED` | External Vera Python & Godot/`.glb` assets scheduled for Phases 5 & 7. |

---

## 4. Verification Gates Executed

- `./gradlew :shared-contracts:jvmTest --no-daemon`
- `./gradlew :desktop-app:test :desktop-app:installDist --no-daemon`
- `./desktop-app/build/install/qaz-gemstone-desktop/bin/qaz-gemstone-desktop --headless-check`
- `compile_applet` (verifying Android `:app` compiles cleanly against `:shared-contracts`)
- `./gradlew :app:testDebugUnitTest --no-daemon --tests "com.example.RemasterV2Phase1VerticalSliceTest" --tests "com.example.RemasterV2Phase0BaselineAuditTest" --tests "com.example.Phase10QPhase3And4ArchitectureContractsTest"`
- `python3 scripts/check_branding_assets.py`
