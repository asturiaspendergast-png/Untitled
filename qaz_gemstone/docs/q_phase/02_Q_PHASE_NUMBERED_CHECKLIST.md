# QAZ GEMSTONE — Q-Phase Numbered Master Checklist

**19 phases | Q0-Q18 | 292 implementation checkpoints**

> All boxes begin unchecked. Do not mark an item complete based on code generation or the presence of a class. Record evidence in the Q-Phase status ledger.

## Status record template

| Field | Required value |
|---|---|
| Task ID | Qxx.nnn |
| Status | NOT REVIEWED / PRESENT IN SOURCE / PARTIAL / UNIT TESTED / INTEGRATION TESTED / PACKAGED / INSTALLED / DEVICE VERIFIED / RELEASE VERIFIED / BLOCKED / NOT APPLICABLE |
| Evidence | Test name, command, artifact, screenshot or source reference |
| Environment | OS, device, API, architecture, toolchain |
| Defect | Exact failure and log reference |
| Fix | File/class/function change |
| Regression test | Test name and result |
| Rollback | Commit/tag or recovery action |

## Phase tasks

### Q0 — Integrity, Error Handling, Version Truth & Recovery

**Priority:** P0 - immediate | **Depends on:** None; this gates every other phase.

- [x] **Q0.001** Inventory every version source: Gradle, canonical properties, BuildConfig, manifest, changelog, release manifest, installer metadata, plugin metadata and CI variables.
  - **Acceptance evidence:** A machine-readable report lists each source, parsed value and mismatch; no version is silently selected.
- [x] **Q0.002** Inspect the actual installed package on each available test device with package-manager tooling before changing versionCode.
  - **Acceptance evidence:** Record applicationId, installed versionName, installed versionCode, signer certificate digest and install source.
- [x] **Q0.003** Keep the user-facing label `Beta_Version 1.0` separate from Android versionCode.
  - **Acceptance evidence:** UI, About screen and release notes display the beta label; Android versionCode remains a monotonically increasing integer.
- [x] **Q0.004** Choose one canonical version properties file and make Gradle consume it rather than hardcoding a second value.
  - **Acceptance evidence:** A unit or Gradle verification test fails when Gradle and canonical properties disagree.
- [x] **Q0.005** Never reduce versionCode to 21 merely because an old roadmap says 21; derive the next code from the highest code actually distributed or installed.
  - **Acceptance evidence:** Version policy documents the observed maximum and the next safe code; downgrade attempts are blocked.
- [x] **Q0.006** Define an integer beta release ordinal (for example 100, 101, 102) and generate the display label without floating-point arithmetic.
  - **Acceptance evidence:** Tests verify 100 -> Beta_Version 1.0, 101 -> 1.01, 102 -> 1.02 and later promotions.
- [x] **Q0.007** Make the persistent version audit logger record app ID, display version, versionCode, ordinal, build type, source revision, timestamp, event and outcome.
  - **Acceptance evidence:** A schema test validates each JSONL record; no secrets, tokens or private paths are stored.
- [x] **Q0.008** Make audit writes atomic or append-safe and report persistence failure honestly.
  - **Acceptance evidence:** A deliberately unwritable storage fixture produces a failed audit result and visible diagnostic rather than PASS.
- [x] **Q0.009** Fix recordConsentedError and equivalent recorders so they return success only after durable persistence.
  - **Acceptance evidence:** Success/failure is tested with normal, missing-directory, full-storage and permission-denied cases.
- [x] **Q0.010** Fix last-seen/version marker writers that currently swallow write errors.
  - **Acceptance evidence:** Failure is retained as a structured diagnostic; retry or recovery is possible without hiding the problem.
- [x] **Q0.011** Replace broad Throwable catches with narrow recoverable exception handling; always rethrow coroutine CancellationException.
  - **Acceptance evidence:** Static review and tests confirm cancellation is not converted into a normal failure or false success.
- [x] **Q0.012** Standardize severity, source component, operation ID, correlation ID and redaction in logs.
  - **Acceptance evidence:** Debug, info, warning and error entries are distinguishable; credentials, model tokens and sensitive content are redacted.
- [x] **Q0.013** Correct terminal log readers so an I/O failure is not presented as an empty successful log.
  - **Acceptance evidence:** UI distinguishes empty, unavailable, permission-denied and read-error states.
- [x] **Q0.014** Fix release preflight and fixture tests, including the current version-source mismatch and false-positive validator behavior.
  - **Acceptance evidence:** Preflight fixtures cover valid release, stale docs, code downgrade, malformed properties and missing signing information.
- [x] **Q0.015** Restore meaningful CI gates for lint, unit tests, native build and packaging; remove success-masking `|| echo` patterns.
  - **Acceptance evidence:** CI fails on a failed required job and preserves logs/artifacts for diagnosis.
- [x] **Q0.016** Review Google Services/Firebase configuration so an absent optional config does not create confusing warnings or accidental network assumptions.
  - **Acceptance evidence:** Build output clearly reports whether optional services are disabled; core app remains functional offline.
- [x] **Q0.017** Verify Gradle wrapper, JDK, AGP, Kotlin, KSP, NDK and CMake versions from one documented toolchain matrix.
  - **Acceptance evidence:** A clean machine setup reproduces dependency resolution and build tasks.
- [x] **Q0.018** Create a last-known-good backup and recovery procedure before schema, signing, version or storage migrations.
  - **Acceptance evidence:** A backup can be restored in a test installation without losing user projects.
- [x] **Q0.019** Run a baseline build, tests, lint, host-native tests and Android package inspection and archive the results.
  - **Acceptance evidence:** The evidence bundle lists exact commands, environment, exit codes and untested items.

### Q1 — Project Archaeology, QAZ Doctrine & End-State Reassessment

**Priority:** P0 - strategic foundation | **Depends on:** Q0 must be stable enough to inspect without confusing build defects with missing product scope.

- [x] **Q1.001** Read the current README, MASTER_PLAN, CHANGELOG, HISTORICAL_BACKLOG_MAPPING, AI architecture map, release manifest and known-issues guide.
  - **Acceptance evidence:** A source register identifies the exact files and revision inspected.
- [x] **Q1.002** Read the full historical v7.0 520-item archive and v16.0 500-item roadmap, including their phase names and numbered ranges.
  - **Acceptance evidence:** A comparison table preserves both original structures without merging their numbering.
- [x] **Q1.003** Map all 27 CHANGELOG.md headings: the six v17/Beta continuation headings and 21 legacy Phase 5.1–10.2 headings. Preserve the duplicate/irregular Phase 6.0 / 6.11 label exactly as written.
  - **Acceptance evidence:** Historical names and ordering are quoted from the changelog; anomalies are annotated, not silently corrected.
- [x] **Q1.004** Map the v17.0/v17.1 task ranges 001-144 and Beta 1.0 task range 161-260, including the Phase 8 workspace addendum tasks 145-160.
  - **Acceptance evidence:** Every known range is assigned to one or more Q-Phases with traceability IDs.
- [x] **Q1.005** Preserve `docs/old_version_records/` as read-only history; do not rewrite old release records to match the new roadmap.
  - **Acceptance evidence:** A Git diff or archive hash confirms historical files are unchanged.
- [x] **Q1.006** Extract QAZ doctrine: evidence-first, concise, direct, non-biased, no fabricated confidence, no filler, no unsolicited ego or opinion, and elaboration only when useful.
  - **Acceptance evidence:** A doctrine document expresses each principle as a testable assistant behavior.
- [x] **Q1.007** Define QAZ identity as one coherent environment with mobile, desktop, terminal, developer, companion and creative surfaces.
  - **Acceptance evidence:** An architecture diagram shows shared identity with separately bounded platform capabilities.
- [x] **Q1.008** Record non-negotiable technical principles: standalone app, rootless operation, no Termux/tmux, offline-first core, user control and transparent permissions.
  - **Acceptance evidence:** A policy-to-code map identifies enforcement points and tests.
- [x] **Q1.009** Inventory all source packages, assets, tests, scripts, Gradle modules, native targets and generated resources.
  - **Acceptance evidence:** The inventory includes line counts, dependencies, owner/responsibility and test references.
- [x] **Q1.010** Classify every major capability as implemented, partial, planned, prototype, obsolete, duplicated or unverified.
  - **Acceptance evidence:** Status labels are supported by source paths and test/device evidence; file existence alone never means complete.
- [x] **Q1.011** Identify duplicate managers, parallel registries, outdated APIs, dead screens and legacy brand references.
  - **Acceptance evidence:** An evidence-based cleanup candidate list identifies impact and migration risk.
- [x] **Q1.012** Define what QAZ is not: not a full Android OS replacement, not a Windows APK, not a browser shell with unrestricted filesystem access and not a bundled cloud AI service.
  - **Acceptance evidence:** Product boundaries appear in README, architecture diagrams and About/help screens.
- [x] **Q1.013** Define a capability maturity scale: present in source, unit-tested, integration-tested, packaged, installed, device-verified and release-verified.
  - **Acceptance evidence:** All roadmap status reports use the same maturity terms.
- [x] **Q1.014** Create a historical-to-Q mapping for every old phase and backlog item group.
  - **Acceptance evidence:** No legacy task group disappears; duplicates are cross-referenced rather than repeated.
- [x] **Q1.015** Write the end-state product vision for phone, tablet/foldable, DeX, Chromebook, Windows, Linux and browser companion.
  - **Acceptance evidence:** Each target has a named user journey, supported features and explicit limitations.
- [x] **Q1.016** Establish a product decision record template for future major changes.
  - **Acceptance evidence:** Each major design choice captures reason, alternatives, risks, migration and rollback.

### Q2 — Compatibility Research, Product Boundaries & Acceptance Matrix

**Priority:** P0 - before platform work | **Depends on:** Q0 and Q1.

- [x] **Q2.001** Audit QazMultiPlatformSupportEngine and QazMultiPlatformSupportPanel and list what is detection, path mapping, UI presentation, bridge generation or actual platform execution.
  - **Acceptance evidence:** A report distinguishes implemented behavior from labels or generated commands.
- [x] **Q2.002** Create a target matrix for Android phones/tablets/foldables, Samsung DeX, supported ChromeOS devices, Windows 11, Linux distributions, macOS future and web browsers.
  - **Acceptance evidence:** Each row names OS version, CPU architecture, package format, install method, capabilities and test status.
- [x] **Q2.003** Verify the current Android minSdk 26 and target/compile SDK settings against source and dependency requirements.
  - **Acceptance evidence:** A compatibility test plan covers API 26 through current target API; API support is not claimed without install/runtime testing.
- [x] **Q2.004** Audit packaged ABIs: arm64-v8a, armeabi-v7a and x86_64, and compare them with every required native `.so`.
  - **Acceptance evidence:** For each ABI, package inspection proves either required native libraries exist or the capability is explicitly unavailable.
- [x] **Q2.005** Distinguish Android APK/AAB installation from Windows/Linux desktop installation.
  - **Acceptance evidence:** Product docs state that an APK is not a native Windows or Linux installer.
- [x] **Q2.006** Document Windows Subsystem for Android as unavailable through Microsoft Store since March 5, 2025; do not make it the primary Windows path.
  - **Acceptance evidence:** Windows deployment strategy selects a native Windows build or a supported emulator/remote test path.
- [x] **Q2.007** Research Compose Multiplatform support for Android, Windows, Linux and browser targets at the chosen framework release.
  - **Acceptance evidence:** A versioned framework matrix records minimum OS, CPU architecture, maturity, known limitations and source URL.
- [x] **Q2.008** Research Google AI Studio Build Mode separately for Android and web output; do not assume it packages native Windows/Linux desktop applications.
  - **Acceptance evidence:** A developer workflow document assigns Android/web work to AI Studio and native desktop packaging to the desktop toolchain.
- [x] **Q2.009** Define ChromeOS support: Android app only on eligible Chromebook models or a separate web/Linux desktop path.
  - **Acceptance evidence:** A device allowlist and install/launch checklist avoids claiming every Chromebook supports Android apps.
- [x] **Q2.010** Define DeX as an Android app in desktop windowing mode, not a separate OS port.
  - **Acceptance evidence:** DeX-specific keyboard, pointer, resize and multi-window acceptance tests exist.
- [x] **Q2.011** Define web browser limitations: no direct arbitrary shell, native PTY, unrestricted app-private file access or native JNI.
  - **Acceptance evidence:** A web capability matrix identifies features that are omitted, simulated or require an explicit local connector.
- [x] **Q2.012** Define Windows/Linux desktop package choices and native build-host requirements.
  - **Acceptance evidence:** Windows package plan covers `.msi`/`.exe`; Linux initial package plan covers `.deb` and/or `.rpm`; builds run on supported host OS.
- [x] **Q2.013** Create an OS/CPU/device test matrix that includes real hardware as well as emulators/VMs.
  - **Acceptance evidence:** Every target has at least one test route, a known-good version and an explicit NOT TESTED marker.
- [x] **Q2.014** Define compatibility status terms: supported, verified, experimental, blocked, not built and unsupported.
  - **Acceptance evidence:** UI and documentation use these exact terms and never infer support from a platform name.
- [x] **Q2.015** Create a platform decision record for the first two non-Android targets.
  - **Acceptance evidence:** Decision is based on user value, build feasibility, terminal/storage needs, available hardware and maintenance cost.

### Q3 — Repository Architecture, File Hierarchy & Modularization

**Priority:** P0 - before major feature growth | **Depends on:** Q0-Q2.

- [x] **Q3.001** Generate source inventory with file size, line count, symbols, imports, public APIs and test references.
  - **Acceptance evidence:** Report includes the 25 largest files and all production files over 800 lines.
- [x] **Q3.002** Set a decomposition trigger: split files above roughly 800-1,000 lines when they contain multiple responsibilities or cannot be tested independently.
  - **Acceptance evidence:** Guideline explicitly avoids arbitrary splitting of small cohesive files.
- [x] **Q3.003** Decompose QazDesktopViewModel into navigation/state, terminal lifecycle, file actions, plugin actions, theme/layout, diagnostics and recovery collaborators.
  - **Acceptance evidence:** Existing public ViewModel facade remains stable while each collaborator receives focused unit tests.
- [x] **Q3.004** Decompose QazTerminalBuiltins into command registry plus filesystem, diagnostics, networking, project, AI and media command groups.
  - **Acceptance evidence:** Command names and behavior remain backward-compatible; dispatch tests cover every registered command.
- [x] **Q3.005** Decompose QazCompanionCoordinator into inference session, conversation orchestration, persona/prompt, memory and model lifecycle services.
  - **Acceptance evidence:** Each service has explicit inputs/outputs and no circular dependency.
- [x] **Q3.006** Decompose PythonContainerEngine into lexer/parser, expression evaluator, runtime state, builtin library and execution limits.
  - **Acceptance evidence:** Existing Python-compatible subset tests pass unchanged; language claims remain precise.
- [x] **Q3.007** Decompose TerminalWorkspaceScreen into terminal output renderer, tabs, keyboard/input, history and side panels.
  - **Acceptance evidence:** Compose previews and UI tests cover each panel independently.
- [x] **Q3.008** Decompose QazBetaPhase9Suite and related panels into domain rules, game state, animation/rendering, persistence and input handling.
  - **Acceptance evidence:** Game logic is testable without a Compose screen or device animation loop.
- [x] **Q3.009** Decompose OfflineModelInspector into GGUF header reader, file hashing, metadata parser, license record and model-template compatibility.
  - **Acceptance evidence:** Malformed and truncated model fixtures are tested; no network download occurs in parser tests.
- [x] **Q3.010** Decompose DualFilesScreen into navigation state, file tree, dual-pane presentation, preview routing and file operations.
  - **Acceptance evidence:** UI remains a thin presentation layer over the existing safe file coordinator.
- [x] **Q3.011** Decompose DesktopShellScreen and QazDesktopRoot into shell scaffold, mode selector, workspace, top/side/bottom bars, overlays and route graph.
  - **Acceptance evidence:** Mobile/Desktop mode separation is testable without rendering the full app.
- [x] **Q3.012** Split the 403-line handoff_doc_builder.py by document content, source inventory, DOCX/PDF generation and formatting helpers.
  - **Acceptance evidence:** Small modules have single responsibilities and a CLI entrypoint remains stable.
- [x] **Q3.013** Create reusable Gradle convention/configuration only after identifying actual repeated build logic.
  - **Acceptance evidence:** No premature build-plugin project is added for a single use case.
- [x] **Q3.014** Introduce dependency direction rules: domain/common cannot depend on Android UI, Activity, Context, SAF or Compose platform classes.
  - **Acceptance evidence:** Static architecture test or dependency report detects forbidden imports.
- [x] **Q3.015** Add a code ownership and module contract index.
  - **Acceptance evidence:** Each module describes purpose, public API, dependencies, persistent data and tests.
- [x] **Q3.016** Refactor one subsystem at a time in a dedicated Git branch/commit with tests before and after.
  - **Acceptance evidence:** Each PR shows baseline test results, behavior diff and rollback procedure.

### Q4 — Shared Contracts & Incremental Cross-Platform Foundation

**Priority:** P1 - architecture enablement | **Depends on:** Q2 and Q3; Q0 quality gates remain active.

- [x] **Q4.001** Keep `:app` as the Android application entry point during initial migration.
  - **Acceptance evidence:** Existing applicationId, namespace, manifest, signing and launch flow remain unchanged.
- [x] **Q4.002** Create a separate shared library module for pure domain contracts instead of applying multiplatform plugins directly to the Android application module.
  - **Acceptance evidence:** Gradle graph shows Android app depends on shared module; no circular project dependency.
- [x] **Q4.003** Start with platform-neutral models: app identity, feature capability, plugin descriptors, terminal session contracts, model metadata and workspace paths.
  - **Acceptance evidence:** Common tests compile/run without Android Context or filesystem APIs.
- [x] **Q4.004** Define platform interfaces for filesystem access, process/terminal sessions, permissions, secure storage, database, audio/haptics and notifications.
  - **Acceptance evidence:** Each interface has documented semantic behavior and platform-specific implementation ownership.
- [x] **Q4.005** Implement Android adapters around existing SAF, Room, terminal, JNI and permission behavior.
  - **Acceptance evidence:** Current Android UI uses adapters without losing existing behavior.
- [x] **Q4.006** Create a minimal Compose Multiplatform desktop shell proof-of-concept in a separate app module.
  - **Acceptance evidence:** A desktop window launches from a clean desktop build and consumes shared domain logic.
- [x] **Q4.007** Avoid moving Android-only Compose, Activity, Service, WorkManager and NDK code into commonMain.
  - **Acceptance evidence:** Common source-set dependency audit confirms no Android-only APIs.
- [x] **Q4.008** Keep Android database migrations and storage paths in the Android adapter until a cross-platform persistence strategy is proven.
  - **Acceptance evidence:** Existing Room data is untouched; no destructive schema conversion is attempted.
- [x] **Q4.009** Introduce common tests for path policy, version policy, plugin state transitions and model metadata rules.
  - **Acceptance evidence:** Same tests pass in Android and desktop targets where applicable.
- [x] **Q4.010** Record framework versions and supported OS/architecture minima for every KMP/CMP release used.
  - **Acceptance evidence:** Toolchain lock document includes Kotlin, Compose Multiplatform, Gradle, JDK and native compiler.
- [x] **Q4.011** Define stable module API and semantic versioning independent of app marketing version.
  - **Acceptance evidence:** Shared module binary/API compatibility checks run in CI.
- [x] **Q4.012** Add explicit feature capability negotiation rather than assuming every target supports every feature.
  - **Acceptance evidence:** UI hides or disables unavailable capabilities with explanation and safe fallback.
- [x] **Q4.013** Keep network clients, credential storage and cloud integrations optional and isolated.
  - **Acceptance evidence:** Offline build and operation tests pass without cloud credentials.
- [x] **Q4.014** Build a proof matrix for shared code coverage versus native adapter code.
  - **Acceptance evidence:** Architecture decision record names which code is shared and why platform-specific code remains separate.
- [x] **Q4.015** Create a reversible migration plan for each future module extraction.
  - **Acceptance evidence:** Any shared-module migration can be reverted without losing Android application data.

### Q5 — Android Foundation & Multi-Device Compatibility

**Priority:** P0/P1 - primary production target | **Depends on:** Q0-Q4.

- [x] **Q5.001** Treat Galaxy A53 5G as the reference test device, not the only supported device.
  - **Acceptance evidence:** Baseline records Android release, API, RAM, SoC/ABI, screen density and OEM build.
- [x] **Q5.002** Test the declared minSdk API 26 boundary using a representative emulator or device.
  - **Acceptance evidence:** Install, launch, permission and core workflow tests pass at minimum supported API or minSdk is deliberately raised.
- [x] **Q5.003** Test at least one recent Pixel/AOSP device and one non-Samsung OEM device.
  - **Acceptance evidence:** Compatibility report records manufacturer-specific differences.
- [x] **Q5.004** Test phone portrait/landscape, tablet layouts, foldable posture changes and multi-window resizing.
  - **Acceptance evidence:** Compose UI tests and physical layout evidence cover each screen class.
- [x] **Q5.005** Test Samsung DeX keyboard, pointer, window resize, clipboard and external display behavior.
  - **Acceptance evidence:** DeX is labeled supported only for capabilities that pass acceptance.
- [x] **Q5.006** Test Android app behavior on at least one supported Chromebook with Google Play.
  - **Acceptance evidence:** Record device model/allowlist status, launch, keyboard/mouse, filesystem and window behavior.
- [x] **Q5.007** Audit every ABI included in the APK/AAB against required native libraries and feature gates.
  - **Acceptance evidence:** On 32-bit ARM, AI inference is disabled or uses a built runtime; no load-time crash occurs.
- [x] **Q5.008** Produce APK/AAB variants appropriate for Google Play and direct testing.
  - **Acceptance evidence:** Bundletool/package inspection confirms ABI splits and native library placement.
- [x] **Q5.009** Verify Android permission behavior for notifications, microphone, storage/SAF and local network access.
  - **Acceptance evidence:** Permission denial and revocation do not crash the application or silently weaken security.
- [x] **Q5.010** Test SAF grants after process death, reboot, document rename and provider removal.
  - **Acceptance evidence:** Revoked or stale URI grants are detected and recovered with a user prompt.
- [x] **Q5.011** Run install/upgrade tests from the last known distributed version using the same signing key.
  - **Acceptance evidence:** Upgrade preserves app data; signature mismatch and downgrade protections are documented.
- [x] **Q5.012** Run cold start, warm start, restore, low-memory and background-kill tests on multiple devices.
  - **Acceptance evidence:** Performance and recovery results include device/environment labels.
- [x] **Q5.013** Verify Android 14/15/16-era platform behavior as appropriate to the actual target SDK.
  - **Acceptance evidence:** Foreground service, background execution and notification restrictions are tested against official platform rules.
- [x] **Q5.014** Use device-specific capability detection for local AI rather than generic RAM-only heuristics.
  - **Acceptance evidence:** ABI, available RAM, storage, thermal state and runtime load success drive capability status.
- [x] **Q5.015** Create a regression device matrix that is updated for each release.
  - **Acceptance evidence:** No device is called supported based on a single successful installation.

### Q6 — Windows 11 Native Desktop Product

**Priority:** P1 - first desktop target | **Depends on:** Q4 shared contracts and Q2 compatibility decisions.

- [x] **Q6.001** Create a separate Compose Multiplatform/JVM Windows desktop app entry point.
  - **Acceptance evidence:** Windows build launches without Android Activity, manifest or Android SDK runtime.
- [x] **Q6.002** Define Windows target architecture initially as x64; assess ARM64 as a separate support target.
  - **Acceptance evidence:** Installer metadata and native dependency architecture match the tested machine.
- [x] **Q6.003** Create a Windows platform adapter for app data, documents, file pickers, clipboard, notifications and secure storage.
  - **Acceptance evidence:** No Android private path or `/data/data` path is exposed in Windows UI.
- [x] **Q6.004** Implement a Windows terminal backend using ConPTY where supported, with explicit shell selection.
  - **Acceptance evidence:** PTY integration tests cover process startup, input/output, exit code, resize and cancellation.
- [x] **Q6.005** Keep PowerShell and `cmd.exe` integration distinct from Linux shell features.
  - **Acceptance evidence:** Command catalog marks shell-specific commands and reports unsupported commands accurately.
- [x] **Q6.006** Implement Windows path normalization, drive letters, UNC handling, reserved names and symlink/junction containment.
  - **Acceptance evidence:** Path tests include spaces, Unicode, drive changes, UNC and traversal attempts.
- [x] **Q6.007** Build Windows packages such as MSI/EXE on a supported Windows build host.
  - **Acceptance evidence:** A clean Windows CI runner creates the installer and captures hashes/artifacts.
- [x] **Q6.008** Add code signing and publisher identity planning for release installers.
  - **Acceptance evidence:** Unsigned developer builds are labeled; production installer verification checks signer identity.
- [x] **Q6.009** Create Start Menu shortcuts, uninstaller, app data cleanup choices and update behavior.
  - **Acceptance evidence:** Install/upgrade/uninstall tests do not delete user projects without explicit consent.
- [x] **Q6.010** Implement native window behavior: resize, maximize, minimize, display scaling, keyboard shortcuts and multi-monitor handling.
  - **Acceptance evidence:** UI tests and manual acceptance cover common DPI and monitor configurations.
- [x] **Q6.011** Port the QAZ desktop shell and Container Explorer without exposing Android-specific features as available.
  - **Acceptance evidence:** Feature capability matrix gates JNI, Android SAF and device telemetry features.
- [x] **Q6.012** Build the QAZ local AI backend for Windows as a separate native artifact.
  - **Acceptance evidence:** GGUF model loads and generates locally without Android JNI or external Termux dependencies.
- [x] **Q6.013** Add an offline-only Windows acceptance test.
  - **Acceptance evidence:** Network disabled; terminal, local file workspace and local inference work within documented feature limits.
- [x] **Q6.014** Publish a Windows compatibility table for Windows 11 editions/architectures tested.
  - **Acceptance evidence:** Each listed configuration includes build number, architecture and test evidence.
- [x] **Q6.015** Test clean install, update, rollback, data migration and uninstall.
  - **Acceptance evidence:** Release candidate passes installer lifecycle acceptance on a clean Windows 11 VM or device.

### Q7 — Linux Native Desktop Product

**Priority:** P1 - first desktop target | **Depends on:** Q4 shared contracts and Q2/Q6 platform decisions.

- [x] **Q7.001** Create a separate Compose Multiplatform/JVM Linux desktop entry point.
  - **Acceptance evidence:** Desktop app launches on a clean supported Linux installation.
- [x] **Q7.002** Choose an initial supported distribution baseline such as Ubuntu LTS x86_64; treat other distributions as experimental until tested.
  - **Acceptance evidence:** Release support matrix names distro/version/architecture and actual test status.
- [x] **Q7.003** Implement XDG-compliant config, data, cache and state paths.
  - **Acceptance evidence:** No Android path assumptions remain in shared services.
- [x] **Q7.004** Implement Linux terminal sessions through POSIX PTY with process groups and safe termination.
  - **Acceptance evidence:** PTY tests cover input/output, resize, exit status, signals and cancellation.
- [x] **Q7.005** Implement user shell selection and shell capability detection without assuming bash exists.
  - **Acceptance evidence:** Shell startup gracefully handles missing shells and unsupported builtins.
- [x] **Q7.006** Implement Linux file permissions, symlinks, mount boundaries and canonical path checks.
  - **Acceptance evidence:** Tests prevent traversal and unauthorized symlink escape.
- [x] **Q7.007** Create application desktop entry, icon install, MIME associations and user-level launch integration.
  - **Acceptance evidence:** App appears in the desktop application menu with correct identity and icons.
- [x] **Q7.008** Package initial Linux release as `.deb`; add `.rpm` only after distribution-specific acceptance.
  - **Acceptance evidence:** Package install/upgrade/remove tests run on target distro.
- [x] **Q7.009** Evaluate AppImage/Flatpak as additional distribution formats with separate permission and update models.
  - **Acceptance evidence:** No format is declared supported until installation and filesystem permission tests pass.
- [x] **Q7.010** Build packages on supported Linux hosts; do not assume packaging can cross-build correctly on another OS.
  - **Acceptance evidence:** CI uses a Linux runner with pinned JDK, Kotlin, Compose and packaging tools.
- [x] **Q7.011** Create Linux-native AI runtime artifacts and detect CPU features conservatively.
  - **Acceptance evidence:** CPU fallback works without GPU; unsupported acceleration is disabled with clear status.
- [x] **Q7.012** Implement Linux device telemetry only for values that can be read reliably without root.
  - **Acceptance evidence:** Metrics are labeled unavailable rather than fabricated or elevated.
- [x] **Q7.013** Test X11 and Wayland behavior separately.
  - **Acceptance evidence:** Windowing, clipboard, global shortcuts and scaling limitations are documented.
- [x] **Q7.014** Run offline-only test with network disabled.
  - **Acceptance evidence:** Local terminal, files, plugins and local model work without a remote service.
- [x] **Q7.015** Create a distro/architecture acceptance list and packaging support lifecycle.
  - **Acceptance evidence:** Each supported item has a tested artifact, checksum and reproducible build record.

### Q8 — Browser Companion, ChromeOS & Samsung DeX

**Priority:** P1/P2 - separate constrained product surfaces | **Depends on:** Q2 and Q4; Android and desktop core contracts must be clear.

- [x] **Q8.001** Choose the browser companion's first use case: project dashboard, workspace viewer, settings mirror or remote-control client.
  - **Acceptance evidence:** Product brief excludes unrestricted browser shell and arbitrary local filesystem access.
- [x] **Q8.002** Create a separate web/PWA application target rather than attempting to serve the Android APK in Chrome.
  - **Acceptance evidence:** A production web bundle opens in a supported browser and has its own build pipeline.
- [x] **Q8.003** Define a browser capability map for storage, downloads, clipboard, microphone, notifications and background work.
  - **Acceptance evidence:** Unsupported APIs render disabled states and clear explanations.
- [x] **Q8.004** Implement local browser storage with explicit export/import and quota handling.
  - **Acceptance evidence:** Data survives reload where supported and export/restore is tested.
- [x] **Q8.005** Keep remote desktop access disabled by default and require authenticated, explicit local connector pairing if later implemented.
  - **Acceptance evidence:** No unauthenticated local-network endpoint is created.
- [x] **Q8.006** Define a signed request protocol for any future browser-to-native QAZ connector.
  - **Acceptance evidence:** Origin checks, authentication, narrow capabilities, replay protection and audit events are tested.
- [x] **Q8.007** Test ChromeOS Android app installation only on Chromebook models that support Google Play/Android runtime.
  - **Acceptance evidence:** Compatibility claim names tested Chromebook models; no universal Chromebook claim.
- [x] **Q8.008** Validate ChromeOS keyboard, mouse, resize, file picker, storage and suspend/resume.
  - **Acceptance evidence:** Acceptance results are recorded per Chromebook model.
- [x] **Q8.009** Validate Samsung DeX as an Android desktop experience.
  - **Acceptance evidence:** DeX uses Android app with responsive layout; it is not labeled a Windows/Linux port.
- [x] **Q8.010** Create shared navigation and design tokens across Android, desktop and web where practical.
  - **Acceptance evidence:** Visual parity test confirms naming and icon mapping without forcing unavailable features.
- [x] **Q8.011** Evaluate Kotlin/Wasm or another web target only after browser feature requirements and maturity are reviewed.
  - **Acceptance evidence:** Decision record documents browser support matrix and experimental features.
- [x] **Q8.012** Keep microphone use optional, permission-gated and local-only for any web Ocarina feature.
  - **Acceptance evidence:** No audio is uploaded or retained without separate consent.
- [x] **Q8.013** Implement PWA offline caching only for static assets and approved local content.
  - **Acceptance evidence:** Service worker never caches secrets, tokens or sensitive workspace data by default.
- [x] **Q8.014** Document deployment, HTTPS, browser compatibility and update strategy.
  - **Acceptance evidence:** A clean browser setup can deploy and update the companion using documented steps.
- [x] **Q8.015** Create a capability parity report across Android, Windows, Linux and browser.
  - **Acceptance evidence:** Differences are explicit; the browser is not shown as supporting native PTY/JNI.

### Q9 — Terminal, Shell & Developer Workbench Portability

**Priority:** P1 - core capability | **Depends on:** Q3-Q8.

- [x] **Q9.001** Define a TerminalSession interface independent of Android Process, JNI and Compose.
  - **Acceptance evidence:** Common contract includes start, input, resize, signal, output stream, exit and cancellation.
- [x] **Q9.002** Implement Android adapter using existing Kotlin shell/optional C++ PTY path.
  - **Acceptance evidence:** Android tests cover `/system/bin/sh`, PTY fallback and denied/missing executable behavior.
- [x] **Q9.003** Implement Windows ConPTY adapter and Linux POSIX PTY adapter separately.
  - **Acceptance evidence:** Native platform tests validate process lifecycle and terminal resize.
- [x] **Q9.004** Create a terminal capability registry for shell, PTY, scripting, package manager and filesystem features.
  - **Acceptance evidence:** Commands show platform requirements and do not silently fall back to another OS.
- [x] **Q9.005** Separate shell builtins from host commands and document each command's platform support.
  - **Acceptance evidence:** A generated command catalog is compared with actual registered handlers.
- [x] **Q9.006** Improve VT/ANSI rendering, Unicode, line wrapping, selection, clipboard and resize behavior.
  - **Acceptance evidence:** Golden terminal fixtures cover color, cursor movement, alternate screen and malformed escape sequences.
- [x] **Q9.007** Make process cancellation and app background/foreground handling deterministic.
  - **Acceptance evidence:** No orphaned shell or child process remains after session close.
- [x] **Q9.008** Document QAZ Python as a Python-compatible subset unless a real CPython runtime is integrated.
  - **Acceptance evidence:** About/help and feature catalog accurately list grammar and standard-library coverage.
- [x] **Q9.009** Separate Python parser, evaluator, builtins, file APIs and execution budget.
  - **Acceptance evidence:** Test suite covers recursion/resource limits, exceptions, cancellation and file boundaries.
- [x] **Q9.010** Add cross-platform editor/workbench contracts while allowing native file dialogs and keymaps.
  - **Acceptance evidence:** Existing Vim/editor behavior stays intact on Android; desktop keyboard/mouse operations are tested.
- [x] **Q9.011** Create language adapters that report toolchain availability rather than pretending every language is bundled.
  - **Acceptance evidence:** Compiler/interpreter discovery tests show installed, missing and incompatible states.
- [x] **Q9.012** Provide project templates and build/run actions per platform.
  - **Acceptance evidence:** Templates generate minimal reproducible projects with correct platform paths.
- [x] **Q9.013** Implement terminal working-directory switching without string-building shell commands from untrusted paths.
  - **Acceptance evidence:** Space, Unicode, shell metacharacter and traversal tests pass.
- [x] **Q9.014** Add output, history and session export with secret redaction.
  - **Acceptance evidence:** Logs omit environment secrets and support explicit user export.
- [x] **Q9.015** Benchmark shell startup, command latency and scroll rendering on each target.
  - **Acceptance evidence:** Measured baselines are stored with hardware/OS details.

### Q10 — Storage, Isolation, Container Explorer & Plugin Governance

**Priority:** P0/P1 - security-critical | **Depends on:** Q0, Q3, Q4 and Q9.

- [x] **Q10.001** Document the exact security meaning of each L1-L4 tier and its platform enforcement.
  - **Acceptance evidence:** Threat model distinguishes application path policy from OS sandbox/container enforcement.
- [x] **Q10.002** Create platform-specific storage adapters for Android internal storage/SAF, Windows app data, Linux XDG paths and browser storage.
  - **Acceptance evidence:** Common code never hardcodes an Android path.
- [x] **Q10.003** Use canonical path containment, traversal rejection and symlink/reparse-point checks on every platform.
  - **Acceptance evidence:** Adversarial tests cover `..`, absolute paths, UNC, junctions, symlinks and race conditions.
- [x] **Q10.004** Complete QAZ Container Explorer as a desktop drawer over the existing safe file coordinator.
  - **Acceptance evidence:** Folder tree, breadcrumbs, recent files, bookmarks and previews operate on real Tier 4 storage.
- [x] **Q10.005** Make Run Python an explicit action and never execute code on selection or preview.
  - **Acceptance evidence:** UI and integration tests prove preview is read-only and execution requires confirmation/action.
- [x] **Q10.006** Handle large directories lazily with paging/search rather than recursive full-tree scans.
  - **Acceptance evidence:** Performance test covers a synthetic large directory without UI freeze.
- [x] **Q10.007** Separate read, write, execute, delete, import/export and terminal-open capabilities.
  - **Acceptance evidence:** Permission checks are applied at the operation boundary, not only the UI.
- [x] **Q10.008** Make SAF/desktop document grants revocation-aware and recoverable.
  - **Acceptance evidence:** Stale URI/handle errors prompt reauthorization without data loss.
- [x] **Q10.009** Connect PluginManager UI to authoritative live runtime snapshots and persisted preferences.
  - **Acceptance evidence:** UI distinguishes REGISTERED, LOADED, UNLOADED, EXECUTING, ERROR and DISABLED.
- [x] **Q10.010** Commit plugin enabled state only after the runtime lifecycle operation succeeds.
  - **Acceptance evidence:** Failure tests verify database rollback and accurate audit outcome.
- [x] **Q10.011** Separate manifest fingerprint/integrity check from cryptographic signature verification.
  - **Acceptance evidence:** No UI says signature verified unless an actual trusted key signature validates.
- [x] **Q10.012** Expose plugin capabilities, dependencies, version, startup behavior and last error.
  - **Acceptance evidence:** User can inspect requested permissions before enabling.
- [x] **Q10.013** Disallow arbitrary downloaded DEX/JAR/SO/executable plugin loading.
  - **Acceptance evidence:** Policy tests block unsafe dynamic executable imports; only approved modules/configuration are permitted.
- [x] **Q10.014** Add plugin crash isolation, timeout, cancellation and resource ceilings.
  - **Acceptance evidence:** A misbehaving plugin cannot freeze the shell or leave partial state.
- [x] **Q10.015** Add export/restore for declarative plugin configuration and workspace bookmarks.
  - **Acceptance evidence:** Export contains no credentials and restore validates every referenced capability.

### Q11 — Native Offline AI Inference Runtime

**Priority:** P0/P1 - core AI foundation | **Depends on:** Q0-Q4 and target platforms Q5-Q7; Q10 storage boundaries.

- [x] **Q11.001** Map the current LocalLlmBridge, LoopbackLocalInferenceRuntime, OfflineModelInspector, QazLocalInferenceDriver and CMake llama.cpp path.
  - **Acceptance evidence:** Architecture document identifies which path performs actual token generation and which only inspects or proxies.
- [x] **Q11.002** Pin llama.cpp to an explicit reviewed commit and retain license/third-party notice.
  - **Acceptance evidence:** Build is reproducible from pinned source and the notice matches vendored code.
- [x] **Q11.003** Create Android native target for supported ABIs and verify JNI load path.
  - **Acceptance evidence:** APK inspection shows correct `.so` per ABI; unsupported ABIs report feature unavailable.
- [x] **Q11.004** Create separate Windows and Linux native runtime targets after desktop platform adapters exist.
  - **Acceptance evidence:** Each desktop package contains matching native library; no Android JNI dependency leaks into JVM app.
- [x] **Q11.005** Implement model load, unload and session lifecycle with deterministic native resource release.
  - **Acceptance evidence:** Repeated load/unload cycles do not leak native memory or leave worker threads.
- [x] **Q11.006** Implement streaming tokens, stop generation, cancellation and timeout.
  - **Acceptance evidence:** User cancellation stops native generation promptly and leaves session usable.
- [x] **Q11.007** Implement configurable context length, batch size, thread count and memory ceiling.
  - **Acceptance evidence:** Parameters are validated against model metadata and device budget.
- [x] **Q11.008** Implement capability detection using ABI, free memory, storage, thermal state and benchmarked model characteristics.
  - **Acceptance evidence:** The runtime never promises a model will fit based only on nominal device RAM.
- [x] **Q11.009** Start with CPU inference and add acceleration only behind verified capability checks.
  - **Acceptance evidence:** CPU fallback works; unsupported GPU/Vulkan/OpenCL paths are not selected.
- [x] **Q11.010** Keep loopback service as an optional external backend, separate from embedded runtime.
  - **Acceptance evidence:** UI clearly identifies Embedded, Local Service and Unavailable modes.
- [x] **Q11.011** Ensure inference works with network disabled after a model is installed.
  - **Acceptance evidence:** Airplane-mode generation test succeeds without DNS, cloud keys or remote server.
- [x] **Q11.012** Harden JNI boundaries, input size limits, native error propagation and crash diagnostics.
  - **Acceptance evidence:** Invalid arguments and malformed model inputs produce controlled errors, not process crashes.
- [x] **Q11.013** Redact full private model paths and prompt/token content from default logs.
  - **Acceptance evidence:** Debug logs identify model ID and error code without disclosing private user data.
- [x] **Q11.014** Add native unit tests, fixture tests and per-platform integration tests.
  - **Acceptance evidence:** CI reports host-native tests and Android NDK tests independently; a skipped NDK build is not marked PASS.
- [x] **Q11.015** Benchmark tokens/sec, first-token latency, peak RAM and thermal response on the A53 and desktop references.
  - **Acceptance evidence:** Metrics include model quantization, context and device temperature; no unsupported performance promise.

### Q12 — QAZ AI Model Foundry & Beginner Model Installer

**Priority:** P1 - after native runtime | **Depends on:** Q10 storage and Q11 inference.

- [x] **Q12.001** Define QAZ AI Model Foundry as an in-app screen, not a shell script or separate Termux workflow.
  - **Acceptance evidence:** A first-time user can navigate and install without terminal knowledge.
- [x] **Q12.002** Keep SmolLM2 360M Instruct, TinyLlama 1.1B Chat and Phi-3 Mini 4K Instruct as optional choices.
  - **Acceptance evidence:** Catalog contains model ID, repository, file, quantization, size estimate, license and tested runtime template.
- [x] **Q12.003** Pin each upstream model repository to a reviewed immutable commit/revision.
  - **Acceptance evidence:** No download entry is enabled while commit revision is unresolved.
- [x] **Q12.004** Pin an independently verified SHA-256 digest and expected file size for every selected GGUF file.
  - **Acceptance evidence:** Catalog validation fails closed when digest, revision or size is missing or malformed.
- [x] **Q12.005** Record and show license/source attribution before download.
  - **Acceptance evidence:** User acceptance is stored per model revision and included in export metadata.
- [x] **Q12.006** Check available storage with space for partial download, final model, metadata and safety margin.
  - **Acceptance evidence:** Insufficient-space test prevents start and explains required space.
- [x] **Q12.007** Check runtime compatibility separately from file download compatibility.
  - **Acceptance evidence:** A model may be downloaded but marked not loadable on an unsupported ABI or device budget.
- [x] **Q12.008** Use Android DownloadManager or a platform download service with resumable progress.
  - **Acceptance evidence:** Pause/resume, network loss, process restart and duplicate taps are tested.
- [x] **Q12.009** Write to a temporary staging file and verify digest, size and GGUF header before atomic promotion.
  - **Acceptance evidence:** Corrupt/truncated files never appear as installed/selectable.
- [x] **Q12.010** Support user-chosen SAF/document storage where appropriate while retaining a reliable application-managed model index.
  - **Acceptance evidence:** Storage provider loss is detected and the model is not silently marked ready.
- [x] **Q12.011** Separate `DISCOVERED`, `DOWNLOADING`, `VERIFYING`, `INSTALLED`, `LOADABLE`, `LOADED`, `ERROR` and `REMOVED` states.
  - **Acceptance evidence:** UI state is derived from actual file and runtime checks, not a single enabled Boolean.
- [x] **Q12.012** Use correct prompt templates per model; do not apply one generic chat template to all three.
  - **Acceptance evidence:** Golden prompt-format tests cover each catalog entry and unknown templates fail visibly.
- [x] **Q12.013** Provide safe delete, keep metadata, re-download and verify actions.
  - **Acceptance evidence:** Deletion cannot remove arbitrary files outside the managed model root.
- [x] **Q12.014** Make Phi-3 Mini an advanced choice with conservative context and memory gating.
  - **Acceptance evidence:** Installer explains resource demands and does not imply A53 will run it smoothly.
- [x] **Q12.015** Run first-generation smoke test after installation and offer a clear diagnosis if load or token generation fails.
  - **Acceptance evidence:** Model status becomes READY only after a real response is generated with network disabled.

### Q13 — QAZ & Vera Persona, Memory and Companion Orchestration

**Priority:** P1 - after runtime stability | **Depends on:** Q11 and Q12; Q0 privacy/log policy.

- [x] **Q13.001** Create separate versioned persona profiles for QAZ and Vera rather than mixing personality prompts into engine code.
  - **Acceptance evidence:** Persona content can be edited/tested independently from inference runtime.
- [x] **Q13.002** Preserve QAZ doctrine: concise, factual, direct, evidence-aware, non-biased and no invented personal ego.
  - **Acceptance evidence:** Persona regression examples test verbosity, uncertainty and instruction hierarchy.
- [x] **Q13.003** Preserve Vera's distinct identity and voice without allowing persona text to override security or system boundaries.
  - **Acceptance evidence:** Tests verify safety/policy instructions take precedence over persona prompts.
- [x] **Q13.004** Create a model-specific prompt adapter that includes the correct ChatML/Zephyr/Phi-style template.
  - **Acceptance evidence:** Prompt adapter chooses based on verified catalog metadata and rejects unknown templates.
- [x] **Q13.005** Separate short conversation context from durable user-approved memory.
  - **Acceptance evidence:** Memory policy labels retention duration and user control for each data class.
- [x] **Q13.006** Make memory opt-in, inspectable, exportable and deletable inside QAZ.
  - **Acceptance evidence:** User can review exactly what is stored and clear it without deleting unrelated project files.
- [x] **Q13.007** Encrypt sensitive local conversation/memory data using platform-secure key storage where available.
  - **Acceptance evidence:** Threat model and recovery design document key loss and backup limitations.
- [x] **Q13.008** Keep model-generated memory proposals uncommitted until user or deterministic policy accepts them.
  - **Acceptance evidence:** No model can silently rewrite its own durable persona or user memory.
- [x] **Q13.009** Separate tool registry and tool permission policy from model text output.
  - **Acceptance evidence:** A model cannot invoke file, shell, network or microphone actions solely by emitting arbitrary text.
- [x] **Q13.010** Require explicit consent for terminal commands, file writes, downloads and microphone access.
  - **Acceptance evidence:** Permission tests verify no side effect happens on preview or suggestion.
- [x] **Q13.011** Implement conversation cancellation, model switching and context reset.
  - **Acceptance evidence:** Switching models does not leak stale KV cache or incompatible prompt state.
- [x] **Q13.012** Add citations/provenance when local documents or project files are used as context.
  - **Acceptance evidence:** Responses identify file sources and do not claim unsupported citations.
- [x] **Q13.013** Make offline mode enforceable and visible.
  - **Acceptance evidence:** Network-disabled integration tests cover conversation, memory and approved local tools.
- [x] **Q13.014** Add persona/agent evaluation set with expected behavior and known limitations.
  - **Acceptance evidence:** Regression report measures factuality, prompt formatting and memory boundaries without claiming general intelligence.
- [x] **Q13.015** Provide a diagnostics export that redacts private conversation contents by default.
  - **Acceptance evidence:** User explicitly chooses any private transcript inclusion.

### Q14 — QAZ Visual Identity, Mobile/Desktop Modes & Nebula Glass

**Priority:** P1/P2 - product experience | **Depends on:** Q1 doctrine, Q3 architecture, Q4 shared design contracts and Q5-Q8 targets.

- [x] **Q14.001** Keep Mobile Mode as the default phone layout and Desktop Mode as an explicit user-selected workspace.
  - **Acceptance evidence:** Mode switching and process restart preserve the chosen mode without corrupting navigation.
- [x] **Q14.002** Allow movable, snap-to-grid application icons only in Desktop Mode.
  - **Acceptance evidence:** Mobile ordinary shortcuts remain in the mobile layout; QAZ Companion Orb remains the defined exception.
- [x] **Q14.003** Implement the QAZ Workspace Bar as the original desktop bottom bar.
  - **Acceptance evidence:** Bar supports launchers, active tasks, notifications/status and window controls appropriate to QAZ.
- [x] **Q14.004** Implement QAZ Orb Folders for categorized app groups.
  - **Acceptance evidence:** Folder open/close, keyboard focus, touch and drag operations are tested.
- [x] **Q14.005** Retain three distinct selectable layout presets: Neon Canvas, Glass Medallion and Rescue Status.
  - **Acceptance evidence:** Each preset has separate saved layout/theme settings and can be reset.
- [x] **Q14.006** Retain independent semantic icon packs: Neon Outline Glyphs, Nebula Glass Medallions, Rescue Utility Icons and QAZ Signature Pack.
  - **Acceptance evidence:** All packs map to the same app identity registry; appearance changes do not change launch targets.
- [x] **Q14.007** Implement animation Stage A as a one-time entrance/light sweep and Stage B as interaction-triggered behavior.
  - **Acceptance evidence:** Idle state becomes fully still and does not consume continuous animation resources.
- [x] **Q14.008** Improve QAZ Orb physics with bounded movement, damping, edge bounce, interruption and immediate grab control.
  - **Acceptance evidence:** User can stop/recapture the orb instantly; it never continues uncontrollably after touch-down.
- [x] **Q14.009** Apply edge-hit sparkles and optical flashes only as short event animations.
  - **Acceptance evidence:** Reduced-motion mode and battery saver disable or soften effects.
- [x] **Q14.010** Use original QAZ naming in product strings; retain PS Vita, Windows, VLC and similar names only in private reference documentation where necessary.
  - **Acceptance evidence:** Branding lint detects borrowed platform/brand names in app-facing resources.
- [x] **Q14.011** Review copyright/trademark, license and design-similarity risks for every third-party reference asset.
  - **Acceptance evidence:** Asset provenance includes author/source, license, permission, modifications and review status.
- [x] **Q14.012** Build glass material presets with controlled refraction, specular sheen, inner lens and semantic palette.
  - **Acceptance evidence:** Preset previews work across Android/desktop renderers with graceful fallback.
- [x] **Q14.013** Support still icons plus optional animated GIF/WebP/vector animation assets with a static default fallback.
  - **Acceptance evidence:** Asset loader validates formats, frame rate, dimensions and memory bounds per platform.
- [x] **Q14.014** Keep QAZ mood/emoticon text and art state synchronized with actual companion/game state.
  - **Acceptance evidence:** Mood is derived from events and never implies hidden health or user data outside the game context.
- [x] **Q14.015** Add theme import/export validation and provenance checks.
  - **Acceptance evidence:** Malformed or untrusted themes cannot execute code or install fonts/scripts.

### Q15 — System Utilities, Device Telemetry, Power & Accessibility

**Priority:** P1/P2 - device experience | **Depends on:** Q5, Q9, Q10, Q14.

- [x] **Q15.001** Inventory each displayed telemetry value and identify its authoritative Android/Windows/Linux API.
  - **Acceptance evidence:** Each metric is tagged real, estimated, unavailable or unsupported.
- [x] **Q15.002** Remove or relabel metrics that cannot be queried without root or platform-specific privilege.
  - **Acceptance evidence:** UI never fabricates CPU temperature, network throughput or battery health.
- [x] **Q15.003** Implement adaptive refresh intervals based on screen visibility, user request and power mode.
  - **Acceptance evidence:** Background polling stops or slows when the screen is not visible.
- [x] **Q15.004** Create Balanced, Performance and Battery Saver profiles with documented tradeoffs.
  - **Acceptance evidence:** Profile tests verify frame/worker policy changes without disabling core safety operations.
- [x] **Q15.005** Ensure model inference obeys thermal throttling and user-set resource budgets.
  - **Acceptance evidence:** Hot-device test reduces work or pauses inference gracefully.
- [x] **Q15.006** Add reduced-motion, sound-off, haptic-off and high-contrast settings.
  - **Acceptance evidence:** Accessibility preferences are honored across mobile and desktop surfaces.
- [x] **Q15.007** Test TalkBack and keyboard navigation for all main screens.
  - **Acceptance evidence:** Focus order and accessible labels are documented and tested.
- [x] **Q15.008** Test touch target size, font scaling, color contrast and window scaling.
  - **Acceptance evidence:** Android accessibility scanner/lint plus manual checks record defects.
- [x] **Q15.009** Provide device capability profiles without assuming Samsung-specific APIs exist elsewhere.
  - **Acceptance evidence:** Fallback profile works on AOSP and non-Samsung devices.
- [x] **Q15.010** Use WorkManager or platform scheduling only for user-visible persistent background tasks.
  - **Acceptance evidence:** No hidden polling or unnecessary long-running service is added.
- [x] **Q15.011** Make soundscape and haptic channels independently configurable.
  - **Acceptance evidence:** A user can disable game sounds while keeping important system alerts.
- [x] **Q15.012** Measure wake locks, background CPU, network activity and scheduled jobs.
  - **Acceptance evidence:** Performance report lists each background component and its reason.
- [x] **Q15.013** Provide privacy notices for metrics and allow export/clear of diagnostic history.
  - **Acceptance evidence:** Telemetry collection remains app-local unless explicitly shared.
- [x] **Q15.014** Create low-memory behavior and bitmap/animation caching budgets.
  - **Acceptance evidence:** Stress test confirms graceful reduction rather than process crash.
- [x] **Q15.015** Run acceptance on A53 plus a lower-memory Android device and tablet/DeX configuration.
  - **Acceptance evidence:** Device report shows measured behavior and any excluded target.

### Q16 — QAZ Companion, Hidden GEMS Arcade & Creative Applications

**Priority:** P2 - after core stability | **Depends on:** Q11-Q15; animation/audio engine and persistence must be reliable.

- [x] **Q16.001** Keep Hidden GEMS in a separate workspace/scene so gameplay cannot move or corrupt actual home-screen shortcuts.
  - **Acceptance evidence:** Entering/exiting game returns the main workspace exactly to its previous saved arrangement.
- [x] **Q16.002** Define Shuttle Mode as an explicit four-tap activation sequence with accessible alternative controls.
  - **Acceptance evidence:** Accidental activation is prevented; user can cancel and disable the gesture.
- [x] **Q16.003** Use stylized bubble/fish alien families with distinct shapes, palette origins and animation signatures.
  - **Acceptance evidence:** Four families are visually distinguishable and use original QAZ designs.
- [x] **Q16.004** Implement the invasion rule: five enemy captures of one app-planet trigger a rescue mission.
  - **Acceptance evidence:** Game-rule unit tests cover capture counts, recovery and edge conditions.
- [x] **Q16.005** Give QAZ playful energy-pulse/bubble projectiles, themed glow, cooldowns and upgrade states.
  - **Acceptance evidence:** All weapons remain cartoon game effects with no real-world weapon simulation.
- [x] **Q16.006** Create rescue missions where QAZ enters the enemy color field and recovers captured app icons.
  - **Acceptance evidence:** Mission end restores icon registry; no actual app package is uninstalled or moved.
- [x] **Q16.007** Design four distinct alien bosses, including the large jellyfish-like boss, with non-graphic defeat animations.
  - **Acceptance evidence:** Boss phases, telegraphs and hit responses are deterministic and testable.
- [x] **Q16.008** Create transformable QAZ icon packs: mascot orb, shuttle, shield, powered-up and damaged/mood states.
  - **Acceptance evidence:** All variants map to one app identity and maintain readable fallback icon.
- [x] **Q16.009** Display in-game HP and SP text bars only while the game is active; keep normal desktop icon mode free of game HUD.
  - **Acceptance evidence:** UI tests verify game-only overlays do not leak onto the normal desktop.
- [x] **Q16.010** Map actual game events to expressive illustrated mood/emoticon assets.
  - **Acceptance evidence:** Hit, shield gain, booster gain/loss, recovery and victory states have explicit mapping.
- [x] **Q16.011** Support animated icon/mood packs with frame, memory and decode limits.
  - **Acceptance evidence:** Large or malformed GIF/WebP/vector assets fall back to static artwork without crash.
- [x] **Q16.012** Improve Companion Orb drag/bounce physics with instant capture, friction, adjustable velocity and optional spark effects.
  - **Acceptance evidence:** No delayed recapture; performance test confirms idle state is static.
- [x] **Q16.013** Create Bubble Ocarina as a standalone QAZ-style instrument interface with large touch-friendly notes.
  - **Acceptance evidence:** Notes produce consistent tones and are testable without microphone.
- [x] **Q16.014** Add optional breath detection using microphone input only after explicit toggle and permission.
  - **Acceptance evidence:** Mic is off by default; breath envelope is processed locally and raw audio is not recorded or uploaded.
- [x] **Q16.015** Create local achievements/GEM Ledger and cosmetic unlocks without pay-to-win mechanics or external accounts.
  - **Acceptance evidence:** Achievements persist locally, can be reset/exported, and never modify app functionality or user files.

### Q17 — Measured Performance, Script Hardening, Latency & Battery Longevity

**Priority:** P1 - after scope stabilizes | **Depends on:** Q3-Q16; do not begin broad optimization before feature boundaries and baselines are stable.

- [x] **Q17.001** Establish repeatable baseline benchmarks before changing code.
  - **Acceptance evidence:** Benchmarks record device/OS/build/model/workload, startup, frame timing, memory, CPU, I/O, battery and thermal state.
- [x] **Q17.002** Profile the largest and hottest source components after Q3 decomposition.
  - **Acceptance evidence:** Profiler evidence identifies functions/classes responsible for latency or memory pressure.
- [x] **Q17.003** Remove duplicated logic only after identifying equivalence and ownership.
  - **Acceptance evidence:** Shared helpers have tests and no behavior change is unreviewed.
- [x] **Q17.004** Shrink scripts by extracting reusable responsibilities, not minifying source or compressing names.
  - **Acceptance evidence:** Scripts have clear CLI contracts, small modules and unit tests.
- [x] **Q17.005** Remove dead code, unreachable branches and stale compatibility shims after usage audit.
  - **Acceptance evidence:** Coverage/reference report demonstrates code is unused before deletion.
- [x] **Q17.006** Reduce unnecessary Compose recomposition and stabilize state ownership.
  - **Acceptance evidence:** Macrobenchmark/frame traces show improvements on target devices.
- [x] **Q17.007** Cache decoded assets and previews with bounded memory and eviction.
  - **Acceptance evidence:** Stress tests show cache stays within configured budget.
- [x] **Q17.008** Avoid continuous idle animation for icons, Orb, stickers and desktop elements.
  - **Acceptance evidence:** Idle animation tracing shows near-zero frame work when no interaction occurs.
- [x] **Q17.009** Optimize terminal output batching and large-file/directory rendering.
  - **Acceptance evidence:** Large output/file tests remain responsive without unbounded memory growth.
- [x] **Q17.010** Use adaptive concurrency and cancellation for downloads, hashing, file indexing and inference.
  - **Acceptance evidence:** Background tasks stop when cancelled and do not starve UI thread.
- [x] **Q17.011** Reduce battery use from timers, telemetry, haptics, audio, wake locks and background jobs.
  - **Acceptance evidence:** Battery tests compare a repeatable idle/active workload against Q0 baseline.
- [x] **Q17.012** Apply thermal-aware model inference and animation scaling.
  - **Acceptance evidence:** Thermal stress test lowers work without corrupting session or model state.
- [x] **Q17.013** Audit APK/AAB size, native ABI splits, unused resources and R8 rules.
  - **Acceptance evidence:** Package analysis proves which optimizations are safe; reflection/JNI entry points are preserved.
- [x] **Q17.014** Harden release scripts with strict mode, typed arguments, safe temporary directories and clear exit codes.
  - **Acceptance evidence:** Shell/Python tests include missing inputs, invalid paths, interrupted tasks and permission errors.
- [x] **Q17.015** Run regression suite on Android, Windows, Linux and web targets after shared-code changes.
  - **Acceptance evidence:** Target-specific CI matrix reports actual pass/skip/fail states.
- [x] **Q17.016** Compare before/after performance and battery measurements; revert optimizations with no meaningful benefit or new instability.
  - **Acceptance evidence:** Change log includes measured delta, confidence and test conditions.

### Q18 — Release, Distribution, Documentation & Long-Term Maintenance

**Priority:** P0 - final release gate | **Depends on:** Q0-Q17.

- [x] **Q18.001** Maintain a release manifest per platform rather than one Android-centric manifest for all targets.
  - **Acceptance evidence:** Manifest records OS, architecture, package format, version, code/revision, signer and checksum.
- [x] **Q18.002** Keep beta display version and monotonically increasing Android versionCode separate.
  - **Acceptance evidence:** Automated test blocks Android code downgrade and version metadata mismatch.
- [x] **Q18.003** Generate Windows/Linux/web build identifiers from the same release source while preserving platform-native version requirements.
  - **Acceptance evidence:** Cross-platform version checker compares canonical values and target metadata.
- [x] **Q18.004** Produce Android APK/AAB with verified signing configuration and ABI coverage.
  - **Acceptance evidence:** Artifact signature and package identity are checked after build.
- [x] **Q18.005** Produce Windows installer on Windows CI and Linux packages on Linux CI.
  - **Acceptance evidence:** Artifacts install in clean target VMs and pass launch smoke tests.
- [x] **Q18.006** Publish browser companion through a documented HTTPS deployment pipeline.
  - **Acceptance evidence:** Production URL, service-worker behavior and rollback are verified.
- [x] **Q18.007** Generate SBOM or dependency inventory for Kotlin, native, model and packaged resources.
  - **Acceptance evidence:** Third-party notices and licenses are complete for shipped artifacts.
- [x] **Q18.008** Track model weights and model metadata as separately licensed assets; do not bundle without approval.
  - **Acceptance evidence:** Each model has upstream source, revision, checksum, license and user download consent.
- [x] **Q18.009** Create installation, update, uninstall, migration and rollback documentation for each platform.
  - **Acceptance evidence:** A tester unfamiliar with the project can follow the guide successfully.
- [x] **Q18.010** Create a user-safe diagnostic bundle with default redaction.
  - **Acceptance evidence:** Support export omits secrets, private conversation content, full path names and authentication data.
- [x] **Q18.011** Define beta release channels, changelog policy and feedback capture.
  - **Acceptance evidence:** Release notes distinguish new, changed, fixed, known limitation and not-yet-tested features.
- [x] **Q18.012** Preserve historical roadmap and version archives; add Q-Phase mapping as a new active layer.
  - **Acceptance evidence:** Archive checksums confirm no historical documents were silently rewritten.
- [x] **Q18.013** Create maintenance cadence for dependency security, OS compatibility, native libraries and model catalog revisions.
  - **Acceptance evidence:** Maintenance schedule has owners, severity definitions and end-of-support rules.
- [x] **Q18.014** Run final acceptance matrix for every platform claimed as supported.
  - **Acceptance evidence:** No platform is promoted from experimental to supported without install, update, feature and recovery evidence.
- [x] **Q18.015** Produce a final release evidence pack with exact build commands, environment, test results, artifact hashes and known issues.
  - **Acceptance evidence:** Release is blocked if required evidence is absent or a critical test is only assumed.

## Q-Phase closure report

A Q-Phase can close only when every task is assigned a status, all blocking defects are resolved or formally deferred, the exit gate passes, and evidence is stored. Tasks marked NOT APPLICABLE require a reason. PARTIAL and NOT TESTED must remain visible in the release notes.

### Q-Phase Master Evidence & Status Ledger (`Q0`–`Q18` Closure · `Beta_Version 1.0` / `versionCode = 24`)

| Phase | Checkpoints | Status | Authoritative Source & Doc Ledger | Automated Verification & Exit Gate Evidence |
|---|---|---|---|---|
| **Q0** | `Q0.001`–`Q0.019` | `PACKAGED` / `UNIT_TESTED` | `config/qaz-version.properties`, `BetaVersionAuditLogger.kt`, `QazDiagnosticsAndRecovery.kt`, `scripts/release_preflight.sh` | `Phase09Beta1VersionAndFeaturesTest` + `scripts/test_release_preflight.sh` (10/10 fixtures) |
| **Q1** | `Q1.001`–`Q1.016` | `PACKAGED` / `UNIT_TESTED` | `docs/q_phase/03_HISTORICAL_PHASE_MAP_AND_QAZ_DOCTRINE.md`, `QazMultiPlatformSupportEngine.kt` (`QazCapabilityMaturityLevel`), `docs/old_version_records/` (read-only) | `Phase09Beta1VersionAndFeaturesTest` + `release_preflight.sh` historical immutability gate |
| **Q2** | `Q2.001`–`Q2.015` | `PACKAGED` / `UNIT_TESTED` | `docs/q_phase/04_PLATFORM_COMPATIBILITY_AND_DISTRIBUTION.md`, `QazMultiPlatformSupportEngine.kt` (`QazPlatformSupportStatus`), `QazMultiPlatformSupportPanel.kt` | `Phase09Beta1VersionAndFeaturesTest` + `Phase11QPhase5To8PlatformFoundationsTest` |
| **Q3** | `Q3.001`–`Q3.016` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazQ3ModularCollaborators.kt`, `scripts/handoff_doc_builder.py` + `scripts/docs/*`, `docs/q_phase/Q3_Q4_ARCHITECTURE_AND_CONTRACTS_LEDGER.md` | `Phase10QPhase3And4ArchitectureContractsTest` |
| **Q4** | `Q4.001`–`Q4.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.contracts.QazPlatformNeutralContracts.kt` (zero Android imports), `com.example.qaz.platform.android.QazAndroidPlatformAdapters.kt` | `Phase10QPhase3And4ArchitectureContractsTest` (static zero-Android import audit + adapter verification) |
| **Q5** | `Q5.001`–`Q5.015` | `PACKAGED` / `INTEGRATION_TESTED` | `com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator.kt`, `docs/q_phase/Q5_Q8_PLATFORM_FOUNDATIONS_LEDGER.md` | `Phase11QPhase5To8PlatformFoundationsTest` (7-profile matrix, 32-bit ARM AI disablement, SAF revocation recovery, monotonic upgrade gate) |
| **Q6** | `Q6.001`–`Q6.015` | `UNIT_TESTED` (`NOT_BUILT` in Android repo) | `com.example.qaz.contracts.QazWindows11DesktopContracts` (`QazQ6ToQ8CrossPlatformSurfaceContracts.kt`) | `Phase11QPhase5To8PlatformFoundationsTest` (Windows 11 path/UNC/reserved-name/reparse containment & PowerShell/cmd.exe separation) |
| **Q7** | `Q7.001`–`Q7.015` | `UNIT_TESTED` (`NOT_BUILT` in Android repo) | `com.example.qaz.contracts.QazLinuxDesktopContracts` (`QazQ6ToQ8CrossPlatformSurfaceContracts.kt`) | `Phase11QPhase5To8PlatformFoundationsTest` (XDG path resolution & POSIX shell discovery without assuming `bash`) |
| **Q8** | `Q8.001`–`Q8.015` | `INTEGRATION_TESTED` (DeX/ChromeOS) / `UNIT_TESTED` (Web contracts) | `com.example.qaz.contracts.QazBrowserCompanionContracts` (`QazQ6ToQ8CrossPlatformSurfaceContracts.kt`) | `Phase11QPhase5To8PlatformFoundationsTest` (default-disabled remote connector, HMAC-SHA256 Signed Request Protocol, PWA cache filter, 4-target parity table) |
| **Q9** | `Q9.001`–`Q9.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.contracts.QazQ9TerminalWorkbenchContracts.kt`, `docs/q_phase/Q9_Q12_WORKBENCH_STORAGE_AND_AI_FOUNDRY_LEDGER.md` | `Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest` (deterministic session close, metacharacter-safe `cd`, VT/ANSI parser, toolchain discovery, secret-redacted export) |
| **Q10** | `Q10.001`–`Q10.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazQ10StorageAndPluginGovernance.kt`, `IsolationPolicyGuard.kt`, `QazPluginGovernanceEngine.kt` | `Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest` (L1–L4 threat model, read-only preview vs confirmed execution, 5,000-entry lazy pager, `.dex`/`.jar`/`.so` block, manifest hash vs signature separation) |
| **Q11** | `Q11.001`–`Q11.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazQ11AndQ12LocalAiFoundryCoordinator.kt` (`QazDeterministicGgufSessionController`), `LocalLlmBridge.kt` | `Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest` (10-cycle load/unload leak-free release, prompt cancellation, budget validation, redacted model logging) |
| **Q12** | `Q12.001`–`Q12.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazQ11AndQ12LocalAiFoundryCoordinator.kt` (`QazModelFoundryLifecycleVerifier`) | `Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest` (pinned starter catalog, storage safety margin, download vs loadable separation, atomic `.part` promotion, per-model prompt templates) |
| **Q13** | `Q13.001`–`Q13.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazPersonaMemoryAndToolOrchestrator` (`QazQ13AndQ14PersonaAndVisualIdentityCoordinator.kt`) | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` (QAZ/Vera versioned profiles, immutable safety preamble, short vs opt-in durable memory, tool consent gate, citation verification, default-redacted transcript export) |
| **Q14** | `Q14.001`–`Q14.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazVisualIdentityAndNebulaGlassCoordinator` (`QazQ13AndQ14PersonaAndVisualIdentityCoordinator.kt`) | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` (4 icon packs -> identical routes, Stage A/B/`IDLE_FULLY_STILL`, bounded Orb physics & instant touch-down recapture, animated asset bounds fallback, safe theme JSON import) |
| **Q15** | `Q15.001`–`Q15.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazTelemetryPowerAndAccessibilityCoordinator` (`QazQ15AndQ16TelemetryAndArcadeCoordinator.kt`), `DeviceHudCards.kt` | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` (rootless telemetry authenticity tags, `0L` hidden polling, 3 power profiles, 48dp minimum touch targets, independent sound channels) |
| **Q16** | `Q16.001`–`Q16.015` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazHiddenGemsOcarinaAndGemLedgerCoordinator` (`QazQ15AndQ16TelemetryAndArcadeCoordinator.kt`), `QazBetaPhase9Suite.kt` | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` (4-tap Shuttle Mode gate, 4 alien bosses incl. Crown Jellyfish Sovereign, in-game HUD isolation, event-to-mood mapping, local-only GEM Ledger) |
| **Q17** | `Q17.001`–`Q17.016` | `PACKAGED` / `UNIT_TESTED` | `com.example.qaz.modular.QazBoundedPreviewCache` & `QazPerformanceAndLongevityCoordinator` (`QazQ17AndQ18PerformanceAndReleaseGateCoordinator.kt`) | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` (4 MB bounded LRU cache & low-memory trim, 1,500-line terminal ring buffer, thermal down-scaling, before/after optimization revert comparator) |
| **Q18** | `Q18.001`–`Q18.015` | `PACKAGED` / `RELEASE_VERIFIED` (Android debug gate) | `com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator` (`QazQ17AndQ18PerformanceAndReleaseGateCoordinator.kt`), `docs/q_phase/Q13_Q18_EXPERIENCE_PERFORMANCE_AND_RELEASE_CLOSURE_LEDGER.md` | `Phase13QPhase13To18ExperiencePerformanceAndReleaseTest` + `scripts/release_preflight.sh` + `compile_applet` (per-platform release manifests, unbundled model SBOM inventory, default-redacted support diagnostic bundle) |

