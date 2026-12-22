# QAZ GEMSTONE — Q-Phase Evolutionary Master Plan

**New active planning system | Beta_Version 1.0 baseline | 19 Q-Phases: Q0-Q18**

> This is a fresh planning layer, not a rewrite of old history. Preserve `docs/old_version_records/` exactly. Historical roadmaps are evidence and traceability sources; this Q-Phase plan is the new execution structure after the Q0 baseline audit.

## Executive direction

QAZ GEMSTONE evolves from its Android-first, rootless cyberdeck workspace into a coherent multi-surface environment: Android mobile, Android desktop/DeX, eligible ChromeOS devices, native Windows desktop, native Linux desktop and a deliberately limited browser companion. The system shares product identity and portable domain logic while using native adapters for terminal, storage, permissions, notifications, hardware, audio and AI inference.

QAZ does **not** become one APK that installs unchanged on every operating system. Each platform gets a real build target and installer. Shared code is reused where it is technically sound; platform capabilities remain explicit.

## QAZ doctrine and non-negotiable rules

- **Truth before claims:** source exists does not mean feature works; build pass does not mean device pass; UI status does not mean runtime status.
- **Concise, factual, non-biased behavior:** QAZ communicates directly, avoids filler, identifies uncertainty and does not invent capabilities or self-important persona claims.
- **One coherent environment:** mobile, desktop, terminal, companion, AI and creative tools are connected but not collapsed into a single oversized module.
- **Offline-first and user-controlled:** local capability works without cloud services wherever technically possible; network, microphone, file writes, downloads and commands require explicit permission.
- **Rootless and standalone:** no root/Magisk requirement and no Termux/tmux bindings, dependencies, daemons or fallback integrations.
- **Platform honesty:** no APK-as-Windows-installer, no browser shell claims, no fabricated hardware telemetry, no false cryptographic verification.
- **Historical integrity:** old plans, release records, assets and source decisions remain available for traceability; new plans do not rewrite history.
- **Incremental migration:** preserve the working Android application and user data while extracting portable modules and introducing desktop/web targets one at a time.
- **Evidence-gated completion:** every task has status, test evidence, environment and rollback; never mark PASS based solely on generated code or a screen appearing.

## Version policy

- Human-facing beta label: `Beta_Version 1.0`, then `Beta_Version 1.01`, `1.02`, etc., using integer release ordinals (100, 101, 102), not floating-point arithmetic.
- Android `versionCode` remains monotonically increasing and must never be reset. Before selecting the next value, inspect the highest version actually distributed/installed and the signing/update history.
- The current source archive has a contradiction: `config/qaz-version.properties` and README describe code 21 while `app/build.gradle.kts` hardcodes code 24/name `24.0`. Q0 must reconcile this from installed/distributed evidence. Do not assume 21 is safe.
- Platform-specific package versions may have their own monotonic fields, but must map to the canonical QAZ beta release record.

## How to execute Q-Phases

1. Begin with Q0; it blocks broad feature work until the version/build/logging defects are repaired.
2. Run Q1 archaeology against exact current source and historical documents; do not mark a feature complete because an old changelog says it was added.
3. Execute Q2 compatibility decisions before creating platform targets.
4. Q3/Q4 establish modularity/shared boundaries before large-scale platform migration.
5. Complete Android confidence first, then Windows/Linux native products, then browser/ChromeOS surfaces.
6. Terminal/storage/plugin/AI/visual/creative systems are evolved behind platform capabilities and safety contracts.
7. Q17 optimization comes after feature scope stabilizes and is guided by measured baselines.
8. Q18 release is a separate acceptance gate for each platform.

## Completion-state vocabulary

- `NOT REVIEWED`: no source audit yet.
- `PRESENT IN SOURCE`: code/assets exist; no functional claim implied.
- `PARTIAL`: some behavior exists; listed work remains.
- `UNIT TESTED`: direct tests pass.
- `INTEGRATION TESTED`: connected subsystems pass.
- `PACKAGED`: target artifact built and inspected.
- `INSTALLED`: clean installation succeeds on a named environment.
- `DEVICE VERIFIED`: physical device/platform acceptance passes.
- `RELEASE VERIFIED`: update, rollback, signing, notices and release evidence pass.
- `BLOCKED` / `NOT APPLICABLE`: reason required.

## Phase dependency overview

```text
Q0 Integrity & Recovery
  -> Q1 Project Archaeology & Doctrine
  -> Q2 Compatibility & Target Matrix
  -> Q3 Repository Modularization
  -> Q4 Shared/KMP Foundation
     -> Q5 Android Compatibility
     -> Q6 Windows Desktop
     -> Q7 Linux Desktop
     -> Q8 Browser / ChromeOS / DeX
  -> Q9 Terminal & Developer Workbench
  -> Q10 Storage / Isolation / Plugins
  -> Q11 Native Offline AI
  -> Q12 Model Foundry
  -> Q13 QAZ & Vera Integration
  -> Q14 Visual Identity & Desktop Modes
  -> Q15 Power / Telemetry / Accessibility
  -> Q16 Companion / Games / Creative Tools
  -> Q17 Measured Optimization & Battery
  -> Q18 Release / Distribution / Maintenance
```

## The Q-Phase roadmap
### Q0 — Integrity, Error Handling, Version Truth & Recovery

**Priority:** P0 - immediate  
**Dependencies:** None; this gates every other phase.  
**Historical lineage:** Carries forward v16 Phases 01 and 10, v17 Tasks 001-046 and the Beta 1.0 version-audit work.

Establish whether the code, build, installed application, logs and release claims are telling the same truth. This phase addresses the recurring version mismatch first, then standardizes error handling, status markers, diagnostics, rollback and CI. Do not add features while critical version/build integrity defects remain.

**Exit gate:** A clean, reproducible Android debug build and release preflight pass; the installed package identity and versionCode are known; versionName, canonical properties, manifest and audit logger agree; failures are visible and never recorded as success; backup/rollback paths are tested.

**Execution checklist:**

- [ ] **Q0.001 — Inventory every version source: Gradle, canonical properties, BuildConfig, manifest, changelog, release manifest, installer metadata, plugin metadata and CI variables.**  
  - Evidence: A machine-readable report lists each source, parsed value and mismatch; no version is silently selected.
- [ ] **Q0.002 — Inspect the actual installed package on each available test device with package-manager tooling before changing versionCode.**  
  - Evidence: Record applicationId, installed versionName, installed versionCode, signer certificate digest and install source.
- [ ] **Q0.003 — Keep the user-facing label `Beta_Version 1.0` separate from Android versionCode.**  
  - Evidence: UI, About screen and release notes display the beta label; Android versionCode remains a monotonically increasing integer.
- [ ] **Q0.004 — Choose one canonical version properties file and make Gradle consume it rather than hardcoding a second value.**  
  - Evidence: A unit or Gradle verification test fails when Gradle and canonical properties disagree.
- [ ] **Q0.005 — Never reduce versionCode to 21 merely because an old roadmap says 21; derive the next code from the highest code actually distributed or installed.**  
  - Evidence: Version policy documents the observed maximum and the next safe code; downgrade attempts are blocked.
- [ ] **Q0.006 — Define an integer beta release ordinal (for example 100, 101, 102) and generate the display label without floating-point arithmetic.**  
  - Evidence: Tests verify 100 -> Beta_Version 1.0, 101 -> 1.01, 102 -> 1.02 and later promotions.
- [ ] **Q0.007 — Make the persistent version audit logger record app ID, display version, versionCode, ordinal, build type, source revision, timestamp, event and outcome.**  
  - Evidence: A schema test validates each JSONL record; no secrets, tokens or private paths are stored.
- [ ] **Q0.008 — Make audit writes atomic or append-safe and report persistence failure honestly.**  
  - Evidence: A deliberately unwritable storage fixture produces a failed audit result and visible diagnostic rather than PASS.
- [ ] **Q0.009 — Fix recordConsentedError and equivalent recorders so they return success only after durable persistence.**  
  - Evidence: Success/failure is tested with normal, missing-directory, full-storage and permission-denied cases.
- [ ] **Q0.010 — Fix last-seen/version marker writers that currently swallow write errors.**  
  - Evidence: Failure is retained as a structured diagnostic; retry or recovery is possible without hiding the problem.
- [ ] **Q0.011 — Replace broad Throwable catches with narrow recoverable exception handling; always rethrow coroutine CancellationException.**  
  - Evidence: Static review and tests confirm cancellation is not converted into a normal failure or false success.
- [ ] **Q0.012 — Standardize severity, source component, operation ID, correlation ID and redaction in logs.**  
  - Evidence: Debug, info, warning and error entries are distinguishable; credentials, model tokens and sensitive content are redacted.
- [ ] **Q0.013 — Correct terminal log readers so an I/O failure is not presented as an empty successful log.**  
  - Evidence: UI distinguishes empty, unavailable, permission-denied and read-error states.
- [ ] **Q0.014 — Fix release preflight and fixture tests, including the current version-source mismatch and false-positive validator behavior.**  
  - Evidence: Preflight fixtures cover valid release, stale docs, code downgrade, malformed properties and missing signing information.
- [ ] **Q0.015 — Restore meaningful CI gates for lint, unit tests, native build and packaging; remove success-masking `|| echo` patterns.**  
  - Evidence: CI fails on a failed required job and preserves logs/artifacts for diagnosis.
- [ ] **Q0.016 — Review Google Services/Firebase configuration so an absent optional config does not create confusing warnings or accidental network assumptions.**  
  - Evidence: Build output clearly reports whether optional services are disabled; core app remains functional offline.
- [ ] **Q0.017 — Verify Gradle wrapper, JDK, AGP, Kotlin, KSP, NDK and CMake versions from one documented toolchain matrix.**  
  - Evidence: A clean machine setup reproduces dependency resolution and build tasks.
- [ ] **Q0.018 — Create a last-known-good backup and recovery procedure before schema, signing, version or storage migrations.**  
  - Evidence: A backup can be restored in a test installation without losing user projects.
- [ ] **Q0.019 — Run a baseline build, tests, lint, host-native tests and Android package inspection and archive the results.**  
  - Evidence: The evidence bundle lists exact commands, environment, exit codes and untested items.

### Q1 — Project Archaeology, QAZ Doctrine & End-State Reassessment

**Priority:** P0 - strategic foundation  
**Dependencies:** Q0 must be stable enough to inspect without confusing build defects with missing product scope.  
**Historical lineage:** Uses the v7.0 520-item archive, v16.0 500-item roadmap, v17.0/v17.1 Tasks 001-144, Beta 1.0 Tasks 161-260 and changelog history.

Return to the beginning and reconstruct what QAZ was meant to become. Compare the original vision, historical roadmaps, existing code and current constraints. Separate the enduring doctrine from old implementation choices, product-name references and abandoned assumptions. Define the intended end-state before further expansion.

**Exit gate:** A signed-off doctrine, capability inventory, historical crosswalk, current-state matrix, obsolete/duplicate list and end-state architecture exist. The old_version_records directory is unchanged.

**Execution checklist:**

- [ ] **Q1.001 — Read the current README, MASTER_PLAN, CHANGELOG, HISTORICAL_BACKLOG_MAPPING, AI architecture map, release manifest and known-issues guide.**  
  - Evidence: A source register identifies the exact files and revision inspected.
- [ ] **Q1.002 — Read the full historical v7.0 520-item archive and v16.0 500-item roadmap, including their phase names and numbered ranges.**  
  - Evidence: A comparison table preserves both original structures without merging their numbering.
- [ ] **Q1.003 — Map all 27 CHANGELOG.md headings: the six v17/Beta continuation headings and 21 legacy Phase 5.1–10.2 headings. Preserve the duplicate/irregular Phase 6.0 / 6.11 label exactly as written.**  
  - Evidence: Historical names and ordering are quoted from the changelog; anomalies are annotated, not silently corrected.
- [ ] **Q1.004 — Map the v17.0/v17.1 task ranges 001-144 and Beta 1.0 task range 161-260, including the Phase 8 workspace addendum tasks 145-160.**  
  - Evidence: Every known range is assigned to one or more Q-Phases with traceability IDs.
- [ ] **Q1.005 — Preserve `docs/old_version_records/` as read-only history; do not rewrite old release records to match the new roadmap.**  
  - Evidence: A Git diff or archive hash confirms historical files are unchanged.
- [ ] **Q1.006 — Extract QAZ doctrine: evidence-first, concise, direct, non-biased, no fabricated confidence, no filler, no unsolicited ego or opinion, and elaboration only when useful.**  
  - Evidence: A doctrine document expresses each principle as a testable assistant behavior.
- [ ] **Q1.007 — Define QAZ identity as one coherent environment with mobile, desktop, terminal, developer, companion and creative surfaces.**  
  - Evidence: An architecture diagram shows shared identity with separately bounded platform capabilities.
- [ ] **Q1.008 — Record non-negotiable technical principles: standalone app, rootless operation, no Termux/tmux, offline-first core, user control and transparent permissions.**  
  - Evidence: A policy-to-code map identifies enforcement points and tests.
- [ ] **Q1.009 — Inventory all source packages, assets, tests, scripts, Gradle modules, native targets and generated resources.**  
  - Evidence: The inventory includes line counts, dependencies, owner/responsibility and test references.
- [ ] **Q1.010 — Classify every major capability as implemented, partial, planned, prototype, obsolete, duplicated or unverified.**  
  - Evidence: Status labels are supported by source paths and test/device evidence; file existence alone never means complete.
- [ ] **Q1.011 — Identify duplicate managers, parallel registries, outdated APIs, dead screens and legacy brand references.**  
  - Evidence: An evidence-based cleanup candidate list identifies impact and migration risk.
- [ ] **Q1.012 — Define what QAZ is not: not a full Android OS replacement, not a Windows APK, not a browser shell with unrestricted filesystem access and not a bundled cloud AI service.**  
  - Evidence: Product boundaries appear in README, architecture diagrams and About/help screens.
- [ ] **Q1.013 — Define a capability maturity scale: present in source, unit-tested, integration-tested, packaged, installed, device-verified and release-verified.**  
  - Evidence: All roadmap status reports use the same maturity terms.
- [ ] **Q1.014 — Create a historical-to-Q mapping for every old phase and backlog item group.**  
  - Evidence: No legacy task group disappears; duplicates are cross-referenced rather than repeated.
- [ ] **Q1.015 — Write the end-state product vision for phone, tablet/foldable, DeX, Chromebook, Windows, Linux and browser companion.**  
  - Evidence: Each target has a named user journey, supported features and explicit limitations.
- [ ] **Q1.016 — Establish a product decision record template for future major changes.**  
  - Evidence: Each major design choice captures reason, alternatives, risks, migration and rollback.

### Q2 — Compatibility Research, Product Boundaries & Acceptance Matrix

**Priority:** P0 - before platform work  
**Dependencies:** Q0 and Q1.  
**Historical lineage:** Consolidates v16 Phase 09, v17 A53 acceptance and the current QazMultiPlatformSupportEngine / Panel.

Turn broad compatibility aspirations into actual build targets, installation packages, OS versions, CPU architectures, permission boundaries and test devices. A target selector or compatibility panel is not proof that a platform build exists.

**Exit gate:** A signed compatibility matrix identifies supported, experimental, unsupported and not-yet-built targets, with package formats and reproducible acceptance procedures.

**Execution checklist:**

- [ ] **Q2.001 — Audit QazMultiPlatformSupportEngine and QazMultiPlatformSupportPanel and list what is detection, path mapping, UI presentation, bridge generation or actual platform execution.**  
  - Evidence: A report distinguishes implemented behavior from labels or generated commands.
- [ ] **Q2.002 — Create a target matrix for Android phones/tablets/foldables, Samsung DeX, supported ChromeOS devices, Windows 11, Linux distributions, macOS future and web browsers.**  
  - Evidence: Each row names OS version, CPU architecture, package format, install method, capabilities and test status.
- [ ] **Q2.003 — Verify the current Android minSdk 26 and target/compile SDK settings against source and dependency requirements.**  
  - Evidence: A compatibility test plan covers API 26 through current target API; API support is not claimed without install/runtime testing.
- [ ] **Q2.004 — Audit packaged ABIs: arm64-v8a, armeabi-v7a and x86_64, and compare them with every required native `.so`.**  
  - Evidence: For each ABI, package inspection proves either required native libraries exist or the capability is explicitly unavailable.
- [ ] **Q2.005 — Distinguish Android APK/AAB installation from Windows/Linux desktop installation.**  
  - Evidence: Product docs state that an APK is not a native Windows or Linux installer.
- [ ] **Q2.006 — Document Windows Subsystem for Android as unavailable through Microsoft Store since March 5, 2025; do not make it the primary Windows path.**  
  - Evidence: Windows deployment strategy selects a native Windows build or a supported emulator/remote test path.
- [ ] **Q2.007 — Research Compose Multiplatform support for Android, Windows, Linux and browser targets at the chosen framework release.**  
  - Evidence: A versioned framework matrix records minimum OS, CPU architecture, maturity, known limitations and source URL.
- [ ] **Q2.008 — Research Google AI Studio Build Mode separately for Android and web output; do not assume it packages native Windows/Linux desktop applications.**  
  - Evidence: A developer workflow document assigns Android/web work to AI Studio and native desktop packaging to the desktop toolchain.
- [ ] **Q2.009 — Define ChromeOS support: Android app only on eligible Chromebook models or a separate web/Linux desktop path.**  
  - Evidence: A device allowlist and install/launch checklist avoids claiming every Chromebook supports Android apps.
- [ ] **Q2.010 — Define DeX as an Android app in desktop windowing mode, not a separate OS port.**  
  - Evidence: DeX-specific keyboard, pointer, resize and multi-window acceptance tests exist.
- [ ] **Q2.011 — Define web browser limitations: no direct arbitrary shell, native PTY, unrestricted app-private file access or native JNI.**  
  - Evidence: A web capability matrix identifies features that are omitted, simulated or require an explicit local connector.
- [ ] **Q2.012 — Define Windows/Linux desktop package choices and native build-host requirements.**  
  - Evidence: Windows package plan covers `.msi`/`.exe`; Linux initial package plan covers `.deb` and/or `.rpm`; builds run on supported host OS.
- [ ] **Q2.013 — Create an OS/CPU/device test matrix that includes real hardware as well as emulators/VMs.**  
  - Evidence: Every target has at least one test route, a known-good version and an explicit NOT TESTED marker.
- [ ] **Q2.014 — Define compatibility status terms: supported, verified, experimental, blocked, not built and unsupported.**  
  - Evidence: UI and documentation use these exact terms and never infer support from a platform name.
- [ ] **Q2.015 — Create a platform decision record for the first two non-Android targets.**  
  - Evidence: Decision is based on user value, build feasibility, terminal/storage needs, available hardware and maintenance cost.

### Q3 — Repository Architecture, File Hierarchy & Modularization

**Priority:** P0 - before major feature growth  
**Dependencies:** Q0-Q2.  
**Historical lineage:** Builds on the existing packages (core, data, engines, terminal, companion, power, telemetry, theme, UI, viewmodel) and the v16/v17 architecture maps.

Reduce maintenance cost by giving each feature a bounded home, splitting oversized classes by responsibility and separating platform-specific code from reusable logic. Do not shrink scripts by merely minifying or compressing source; modularize responsibility and reuse instead.

**Exit gate:** A dependency map, proposed target tree, module ownership rules and staged extraction plan exist. Each extraction is protected by tests and preserves public behavior.

**Execution checklist:**

- [ ] **Q3.001 — Generate source inventory with file size, line count, symbols, imports, public APIs and test references.**  
  - Evidence: Report includes the 25 largest files and all production files over 800 lines.
- [ ] **Q3.002 — Set a decomposition trigger: split files above roughly 800-1,000 lines when they contain multiple responsibilities or cannot be tested independently.**  
  - Evidence: Guideline explicitly avoids arbitrary splitting of small cohesive files.
- [ ] **Q3.003 — Decompose QazDesktopViewModel into navigation/state, terminal lifecycle, file actions, plugin actions, theme/layout, diagnostics and recovery collaborators.**  
  - Evidence: Existing public ViewModel facade remains stable while each collaborator receives focused unit tests.
- [ ] **Q3.004 — Decompose QazTerminalBuiltins into command registry plus filesystem, diagnostics, networking, project, AI and media command groups.**  
  - Evidence: Command names and behavior remain backward-compatible; dispatch tests cover every registered command.
- [ ] **Q3.005 — Decompose QazCompanionCoordinator into inference session, conversation orchestration, persona/prompt, memory and model lifecycle services.**  
  - Evidence: Each service has explicit inputs/outputs and no circular dependency.
- [ ] **Q3.006 — Decompose PythonContainerEngine into lexer/parser, expression evaluator, runtime state, builtin library and execution limits.**  
  - Evidence: Existing Python-compatible subset tests pass unchanged; language claims remain precise.
- [ ] **Q3.007 — Decompose TerminalWorkspaceScreen into terminal output renderer, tabs, keyboard/input, history and side panels.**  
  - Evidence: Compose previews and UI tests cover each panel independently.
- [ ] **Q3.008 — Decompose QazBetaPhase9Suite and related panels into domain rules, game state, animation/rendering, persistence and input handling.**  
  - Evidence: Game logic is testable without a Compose screen or device animation loop.
- [ ] **Q3.009 — Decompose OfflineModelInspector into GGUF header reader, file hashing, metadata parser, license record and model-template compatibility.**  
  - Evidence: Malformed and truncated model fixtures are tested; no network download occurs in parser tests.
- [ ] **Q3.010 — Decompose DualFilesScreen into navigation state, file tree, dual-pane presentation, preview routing and file operations.**  
  - Evidence: UI remains a thin presentation layer over the existing safe file coordinator.
- [ ] **Q3.011 — Decompose DesktopShellScreen and QazDesktopRoot into shell scaffold, mode selector, workspace, top/side/bottom bars, overlays and route graph.**  
  - Evidence: Mobile/Desktop mode separation is testable without rendering the full app.
- [ ] **Q3.012 — Split the 403-line handoff_doc_builder.py by document content, source inventory, DOCX/PDF generation and formatting helpers.**  
  - Evidence: Small modules have single responsibilities and a CLI entrypoint remains stable.
- [ ] **Q3.013 — Create reusable Gradle convention/configuration only after identifying actual repeated build logic.**  
  - Evidence: No premature build-plugin project is added for a single use case.
- [ ] **Q3.014 — Introduce dependency direction rules: domain/common cannot depend on Android UI, Activity, Context, SAF or Compose platform classes.**  
  - Evidence: Static architecture test or dependency report detects forbidden imports.
- [ ] **Q3.015 — Add a code ownership and module contract index.**  
  - Evidence: Each module describes purpose, public API, dependencies, persistent data and tests.
- [ ] **Q3.016 — Refactor one subsystem at a time in a dedicated Git branch/commit with tests before and after.**  
  - Evidence: Each PR shows baseline test results, behavior diff and rollback procedure.

### Q4 — Shared Contracts & Incremental Cross-Platform Foundation

**Priority:** P1 - architecture enablement  
**Dependencies:** Q2 and Q3; Q0 quality gates remain active.  
**Historical lineage:** New architectural phase based on current Android-only Gradle structure and platform compatibility research.

Introduce Kotlin Multiplatform where it provides real value, without attempting to convert the whole Android app in one step. Preserve the Android application module as the initial production app and extract platform-neutral libraries gradually.

**Exit gate:** At least one stable domain module compiles and tests on Android and desktop; platform APIs are behind explicit interfaces; Android release build remains intact.

**Execution checklist:**

- [ ] **Q4.001 — Keep `:app` as the Android application entry point during initial migration.**  
  - Evidence: Existing applicationId, namespace, manifest, signing and launch flow remain unchanged.
- [ ] **Q4.002 — Create a separate shared library module for pure domain contracts instead of applying multiplatform plugins directly to the Android application module.**  
  - Evidence: Gradle graph shows Android app depends on shared module; no circular project dependency.
- [ ] **Q4.003 — Start with platform-neutral models: app identity, feature capability, plugin descriptors, terminal session contracts, model metadata and workspace paths.**  
  - Evidence: Common tests compile/run without Android Context or filesystem APIs.
- [ ] **Q4.004 — Define platform interfaces for filesystem access, process/terminal sessions, permissions, secure storage, database, audio/haptics and notifications.**  
  - Evidence: Each interface has documented semantic behavior and platform-specific implementation ownership.
- [ ] **Q4.005 — Implement Android adapters around existing SAF, Room, terminal, JNI and permission behavior.**  
  - Evidence: Current Android UI uses adapters without losing existing behavior.
- [ ] **Q4.006 — Create a minimal Compose Multiplatform desktop shell proof-of-concept in a separate app module.**  
  - Evidence: A desktop window launches from a clean desktop build and consumes shared domain logic.
- [ ] **Q4.007 — Avoid moving Android-only Compose, Activity, Service, WorkManager and NDK code into commonMain.**  
  - Evidence: Common source-set dependency audit confirms no Android-only APIs.
- [ ] **Q4.008 — Keep Android database migrations and storage paths in the Android adapter until a cross-platform persistence strategy is proven.**  
  - Evidence: Existing Room data is untouched; no destructive schema conversion is attempted.
- [ ] **Q4.009 — Introduce common tests for path policy, version policy, plugin state transitions and model metadata rules.**  
  - Evidence: Same tests pass in Android and desktop targets where applicable.
- [ ] **Q4.010 — Record framework versions and supported OS/architecture minima for every KMP/CMP release used.**  
  - Evidence: Toolchain lock document includes Kotlin, Compose Multiplatform, Gradle, JDK and native compiler.
- [ ] **Q4.011 — Define stable module API and semantic versioning independent of app marketing version.**  
  - Evidence: Shared module binary/API compatibility checks run in CI.
- [ ] **Q4.012 — Add explicit feature capability negotiation rather than assuming every target supports every feature.**  
  - Evidence: UI hides or disables unavailable capabilities with explanation and safe fallback.
- [ ] **Q4.013 — Keep network clients, credential storage and cloud integrations optional and isolated.**  
  - Evidence: Offline build and operation tests pass without cloud credentials.
- [ ] **Q4.014 — Build a proof matrix for shared code coverage versus native adapter code.**  
  - Evidence: Architecture decision record names which code is shared and why platform-specific code remains separate.
- [ ] **Q4.015 — Create a reversible migration plan for each future module extraction.**  
  - Evidence: Any shared-module migration can be reverted without losing Android application data.

### Q5 — Android Foundation & Multi-Device Compatibility

**Priority:** P0/P1 - primary production target  
**Dependencies:** Q0-Q4.  
**Historical lineage:** Carries v16 device adaptation and v17 Galaxy A53 acceptance tasks.

Move beyond Galaxy A53-only confidence while keeping Android as the first supported product. Validate API levels, CPU ABIs, screen classes, vendor behavior, Play distribution and direct installation.

**Exit gate:** A published Android compatibility matrix is supported by install, startup, feature and recovery evidence on multiple physical or emulated configurations.

**Execution checklist:**

- [ ] **Q5.001 — Treat Galaxy A53 5G as the reference test device, not the only supported device.**  
  - Evidence: Baseline records Android release, API, RAM, SoC/ABI, screen density and OEM build.
- [ ] **Q5.002 — Test the declared minSdk API 26 boundary using a representative emulator or device.**  
  - Evidence: Install, launch, permission and core workflow tests pass at minimum supported API or minSdk is deliberately raised.
- [ ] **Q5.003 — Test at least one recent Pixel/AOSP device and one non-Samsung OEM device.**  
  - Evidence: Compatibility report records manufacturer-specific differences.
- [ ] **Q5.004 — Test phone portrait/landscape, tablet layouts, foldable posture changes and multi-window resizing.**  
  - Evidence: Compose UI tests and physical layout evidence cover each screen class.
- [ ] **Q5.005 — Test Samsung DeX keyboard, pointer, window resize, clipboard and external display behavior.**  
  - Evidence: DeX is labeled supported only for capabilities that pass acceptance.
- [ ] **Q5.006 — Test Android app behavior on at least one supported Chromebook with Google Play.**  
  - Evidence: Record device model/allowlist status, launch, keyboard/mouse, filesystem and window behavior.
- [ ] **Q5.007 — Audit every ABI included in the APK/AAB against required native libraries and feature gates.**  
  - Evidence: On 32-bit ARM, AI inference is disabled or uses a built runtime; no load-time crash occurs.
- [ ] **Q5.008 — Produce APK/AAB variants appropriate for Google Play and direct testing.**  
  - Evidence: Bundletool/package inspection confirms ABI splits and native library placement.
- [ ] **Q5.009 — Verify Android permission behavior for notifications, microphone, storage/SAF and local network access.**  
  - Evidence: Permission denial and revocation do not crash the application or silently weaken security.
- [ ] **Q5.010 — Test SAF grants after process death, reboot, document rename and provider removal.**  
  - Evidence: Revoked or stale URI grants are detected and recovered with a user prompt.
- [ ] **Q5.011 — Run install/upgrade tests from the last known distributed version using the same signing key.**  
  - Evidence: Upgrade preserves app data; signature mismatch and downgrade protections are documented.
- [ ] **Q5.012 — Run cold start, warm start, restore, low-memory and background-kill tests on multiple devices.**  
  - Evidence: Performance and recovery results include device/environment labels.
- [ ] **Q5.013 — Verify Android 14/15/16-era platform behavior as appropriate to the actual target SDK.**  
  - Evidence: Foreground service, background execution and notification restrictions are tested against official platform rules.
- [ ] **Q5.014 — Use device-specific capability detection for local AI rather than generic RAM-only heuristics.**  
  - Evidence: ABI, available RAM, storage, thermal state and runtime load success drive capability status.
- [ ] **Q5.015 — Create a regression device matrix that is updated for each release.**  
  - Evidence: No device is called supported based on a single successful installation.

### Q6 — Windows 11 Native Desktop Product

**Priority:** P1 - first desktop target  
**Dependencies:** Q4 shared contracts and Q2 compatibility decisions.  
**Historical lineage:** Evolves the current Windows platform selector and Windows compatibility aspirations into a real desktop deliverable.

Create a real Windows application. Do not attempt to install the Android APK with Chrome, rely on discontinued WSA or present bridge scripts as a native build.

**Exit gate:** A signed/unsigned-but-installable Windows package launches natively on Windows 11, uses Windows-native paths and terminal backends, and passes a Windows acceptance suite.

**Execution checklist:**

- [ ] **Q6.001 — Create a separate Compose Multiplatform/JVM Windows desktop app entry point.**  
  - Evidence: Windows build launches without Android Activity, manifest or Android SDK runtime.
- [ ] **Q6.002 — Define Windows target architecture initially as x64; assess ARM64 as a separate support target.**  
  - Evidence: Installer metadata and native dependency architecture match the tested machine.
- [ ] **Q6.003 — Create a Windows platform adapter for app data, documents, file pickers, clipboard, notifications and secure storage.**  
  - Evidence: No Android private path or `/data/data` path is exposed in Windows UI.
- [ ] **Q6.004 — Implement a Windows terminal backend using ConPTY where supported, with explicit shell selection.**  
  - Evidence: PTY integration tests cover process startup, input/output, exit code, resize and cancellation.
- [ ] **Q6.005 — Keep PowerShell and `cmd.exe` integration distinct from Linux shell features.**  
  - Evidence: Command catalog marks shell-specific commands and reports unsupported commands accurately.
- [ ] **Q6.006 — Implement Windows path normalization, drive letters, UNC handling, reserved names and symlink/junction containment.**  
  - Evidence: Path tests include spaces, Unicode, drive changes, UNC and traversal attempts.
- [ ] **Q6.007 — Build Windows packages such as MSI/EXE on a supported Windows build host.**  
  - Evidence: A clean Windows CI runner creates the installer and captures hashes/artifacts.
- [ ] **Q6.008 — Add code signing and publisher identity planning for release installers.**  
  - Evidence: Unsigned developer builds are labeled; production installer verification checks signer identity.
- [ ] **Q6.009 — Create Start Menu shortcuts, uninstaller, app data cleanup choices and update behavior.**  
  - Evidence: Install/upgrade/uninstall tests do not delete user projects without explicit consent.
- [ ] **Q6.010 — Implement native window behavior: resize, maximize, minimize, display scaling, keyboard shortcuts and multi-monitor handling.**  
  - Evidence: UI tests and manual acceptance cover common DPI and monitor configurations.
- [ ] **Q6.011 — Port the QAZ desktop shell and Container Explorer without exposing Android-specific features as available.**  
  - Evidence: Feature capability matrix gates JNI, Android SAF and device telemetry features.
- [ ] **Q6.012 — Build the QAZ local AI backend for Windows as a separate native artifact.**  
  - Evidence: GGUF model loads and generates locally without Android JNI or external Termux dependencies.
- [ ] **Q6.013 — Add an offline-only Windows acceptance test.**  
  - Evidence: Network disabled; terminal, local file workspace and local inference work within documented feature limits.
- [ ] **Q6.014 — Publish a Windows compatibility table for Windows 11 editions/architectures tested.**  
  - Evidence: Each listed configuration includes build number, architecture and test evidence.
- [ ] **Q6.015 — Test clean install, update, rollback, data migration and uninstall.**  
  - Evidence: Release candidate passes installer lifecycle acceptance on a clean Windows 11 VM or device.

### Q7 — Linux Native Desktop Product

**Priority:** P1 - first desktop target  
**Dependencies:** Q4 shared contracts and Q2/Q6 platform decisions.  
**Historical lineage:** Evolves the Android Linux app suite and terminal workbench into a real Linux desktop application.

Create a native Linux distribution with Linux-specific paths, process control, terminal/PTY, desktop integration and packaging. Android Linux terminal features are not proof of a Linux desktop build.

**Exit gate:** A native Linux package launches on a documented initial distribution and architecture, with working file, terminal and update paths.

**Execution checklist:**

- [ ] **Q7.001 — Create a separate Compose Multiplatform/JVM Linux desktop entry point.**  
  - Evidence: Desktop app launches on a clean supported Linux installation.
- [ ] **Q7.002 — Choose an initial supported distribution baseline such as Ubuntu LTS x86_64; treat other distributions as experimental until tested.**  
  - Evidence: Release support matrix names distro/version/architecture and actual test status.
- [ ] **Q7.003 — Implement XDG-compliant config, data, cache and state paths.**  
  - Evidence: No Android path assumptions remain in shared services.
- [ ] **Q7.004 — Implement Linux terminal sessions through POSIX PTY with process groups and safe termination.**  
  - Evidence: PTY tests cover input/output, resize, exit status, signals and cancellation.
- [ ] **Q7.005 — Implement user shell selection and shell capability detection without assuming bash exists.**  
  - Evidence: Shell startup gracefully handles missing shells and unsupported builtins.
- [ ] **Q7.006 — Implement Linux file permissions, symlinks, mount boundaries and canonical path checks.**  
  - Evidence: Tests prevent traversal and unauthorized symlink escape.
- [ ] **Q7.007 — Create application desktop entry, icon install, MIME associations and user-level launch integration.**  
  - Evidence: App appears in the desktop application menu with correct identity and icons.
- [ ] **Q7.008 — Package initial Linux release as `.deb`; add `.rpm` only after distribution-specific acceptance.**  
  - Evidence: Package install/upgrade/remove tests run on target distro.
- [ ] **Q7.009 — Evaluate AppImage/Flatpak as additional distribution formats with separate permission and update models.**  
  - Evidence: No format is declared supported until installation and filesystem permission tests pass.
- [ ] **Q7.010 — Build packages on supported Linux hosts; do not assume packaging can cross-build correctly on another OS.**  
  - Evidence: CI uses a Linux runner with pinned JDK, Kotlin, Compose and packaging tools.
- [ ] **Q7.011 — Create Linux-native AI runtime artifacts and detect CPU features conservatively.**  
  - Evidence: CPU fallback works without GPU; unsupported acceleration is disabled with clear status.
- [ ] **Q7.012 — Implement Linux device telemetry only for values that can be read reliably without root.**  
  - Evidence: Metrics are labeled unavailable rather than fabricated or elevated.
- [ ] **Q7.013 — Test X11 and Wayland behavior separately.**  
  - Evidence: Windowing, clipboard, global shortcuts and scaling limitations are documented.
- [ ] **Q7.014 — Run offline-only test with network disabled.**  
  - Evidence: Local terminal, files, plugins and local model work without a remote service.
- [ ] **Q7.015 — Create a distro/architecture acceptance list and packaging support lifecycle.**  
  - Evidence: Each supported item has a tested artifact, checksum and reproducible build record.

### Q8 — Browser Companion, ChromeOS & Samsung DeX

**Priority:** P1/P2 - separate constrained product surfaces  
**Dependencies:** Q2 and Q4; Android and desktop core contracts must be clear.  
**Historical lineage:** New phase consolidating browser and Chromebook aspirations from multi-platform UI records.

Create an honest browser companion and validate Android app use on ChromeOS and DeX. Browser execution is not a full local terminal and must respect browser sandbox constraints.

**Exit gate:** A web companion has a defined feature scope and deployable build; Chromebook/DeX behavior is documented from actual supported hardware tests.

**Execution checklist:**

- [ ] **Q8.001 — Choose the browser companion's first use case: project dashboard, workspace viewer, settings mirror or remote-control client.**  
  - Evidence: Product brief excludes unrestricted browser shell and arbitrary local filesystem access.
- [ ] **Q8.002 — Create a separate web/PWA application target rather than attempting to serve the Android APK in Chrome.**  
  - Evidence: A production web bundle opens in a supported browser and has its own build pipeline.
- [ ] **Q8.003 — Define a browser capability map for storage, downloads, clipboard, microphone, notifications and background work.**  
  - Evidence: Unsupported APIs render disabled states and clear explanations.
- [ ] **Q8.004 — Implement local browser storage with explicit export/import and quota handling.**  
  - Evidence: Data survives reload where supported and export/restore is tested.
- [ ] **Q8.005 — Keep remote desktop access disabled by default and require authenticated, explicit local connector pairing if later implemented.**  
  - Evidence: No unauthenticated local-network endpoint is created.
- [ ] **Q8.006 — Define a signed request protocol for any future browser-to-native QAZ connector.**  
  - Evidence: Origin checks, authentication, narrow capabilities, replay protection and audit events are tested.
- [ ] **Q8.007 — Test ChromeOS Android app installation only on Chromebook models that support Google Play/Android runtime.**  
  - Evidence: Compatibility claim names tested Chromebook models; no universal Chromebook claim.
- [ ] **Q8.008 — Validate ChromeOS keyboard, mouse, resize, file picker, storage and suspend/resume.**  
  - Evidence: Acceptance results are recorded per Chromebook model.
- [ ] **Q8.009 — Validate Samsung DeX as an Android desktop experience.**  
  - Evidence: DeX uses Android app with responsive layout; it is not labeled a Windows/Linux port.
- [ ] **Q8.010 — Create shared navigation and design tokens across Android, desktop and web where practical.**  
  - Evidence: Visual parity test confirms naming and icon mapping without forcing unavailable features.
- [ ] **Q8.011 — Evaluate Kotlin/Wasm or another web target only after browser feature requirements and maturity are reviewed.**  
  - Evidence: Decision record documents browser support matrix and experimental features.
- [ ] **Q8.012 — Keep microphone use optional, permission-gated and local-only for any web Ocarina feature.**  
  - Evidence: No audio is uploaded or retained without separate consent.
- [ ] **Q8.013 — Implement PWA offline caching only for static assets and approved local content.**  
  - Evidence: Service worker never caches secrets, tokens or sensitive workspace data by default.
- [ ] **Q8.014 — Document deployment, HTTPS, browser compatibility and update strategy.**  
  - Evidence: A clean browser setup can deploy and update the companion using documented steps.
- [ ] **Q8.015 — Create a capability parity report across Android, Windows, Linux and browser.**  
  - Evidence: Differences are explicit; the browser is not shown as supporting native PTY/JNI.

### Q9 — Terminal, Shell & Developer Workbench Portability

**Priority:** P1 - core capability  
**Dependencies:** Q3-Q8.  
**Historical lineage:** Consolidates v16 Phases 04/05, v17 language workbench and the Android PTY/terminal history.

Preserve QAZ's terminal identity while implementing native terminal adapters per platform. Keep the QAZ Python-compatible subset distinct from CPython and avoid claiming unsupported language runtimes.

**Exit gate:** Android, Windows and Linux terminal backends pass their own integration tests; shared shell/UI contracts remain common; unsupported browser features are clearly gated.

**Execution checklist:**

- [ ] **Q9.001 — Define a TerminalSession interface independent of Android Process, JNI and Compose.**  
  - Evidence: Common contract includes start, input, resize, signal, output stream, exit and cancellation.
- [ ] **Q9.002 — Implement Android adapter using existing Kotlin shell/optional C++ PTY path.**  
  - Evidence: Android tests cover `/system/bin/sh`, PTY fallback and denied/missing executable behavior.
- [ ] **Q9.003 — Implement Windows ConPTY adapter and Linux POSIX PTY adapter separately.**  
  - Evidence: Native platform tests validate process lifecycle and terminal resize.
- [ ] **Q9.004 — Create a terminal capability registry for shell, PTY, scripting, package manager and filesystem features.**  
  - Evidence: Commands show platform requirements and do not silently fall back to another OS.
- [ ] **Q9.005 — Separate shell builtins from host commands and document each command's platform support.**  
  - Evidence: A generated command catalog is compared with actual registered handlers.
- [ ] **Q9.006 — Improve VT/ANSI rendering, Unicode, line wrapping, selection, clipboard and resize behavior.**  
  - Evidence: Golden terminal fixtures cover color, cursor movement, alternate screen and malformed escape sequences.
- [ ] **Q9.007 — Make process cancellation and app background/foreground handling deterministic.**  
  - Evidence: No orphaned shell or child process remains after session close.
- [ ] **Q9.008 — Document QAZ Python as a Python-compatible subset unless a real CPython runtime is integrated.**  
  - Evidence: About/help and feature catalog accurately list grammar and standard-library coverage.
- [ ] **Q9.009 — Separate Python parser, evaluator, builtins, file APIs and execution budget.**  
  - Evidence: Test suite covers recursion/resource limits, exceptions, cancellation and file boundaries.
- [ ] **Q9.010 — Add cross-platform editor/workbench contracts while allowing native file dialogs and keymaps.**  
  - Evidence: Existing Vim/editor behavior stays intact on Android; desktop keyboard/mouse operations are tested.
- [ ] **Q9.011 — Create language adapters that report toolchain availability rather than pretending every language is bundled.**  
  - Evidence: Compiler/interpreter discovery tests show installed, missing and incompatible states.
- [ ] **Q9.012 — Provide project templates and build/run actions per platform.**  
  - Evidence: Templates generate minimal reproducible projects with correct platform paths.
- [ ] **Q9.013 — Implement terminal working-directory switching without string-building shell commands from untrusted paths.**  
  - Evidence: Space, Unicode, shell metacharacter and traversal tests pass.
- [ ] **Q9.014 — Add output, history and session export with secret redaction.**  
  - Evidence: Logs omit environment secrets and support explicit user export.
- [ ] **Q9.015 — Benchmark shell startup, command latency and scroll rendering on each target.**  
  - Evidence: Measured baselines are stored with hardware/OS details.

### Q10 — Storage, Isolation, Container Explorer & Plugin Governance

**Priority:** P0/P1 - security-critical  
**Dependencies:** Q0, Q3, Q4 and Q9.  
**Historical lineage:** Consolidates v16 Phase 08, v17 Tasks 145-160, Tier 4 Python storage and existing PluginManager work.

Make filesystem and plugins honest, predictable and portable. L1-L4 are QAZ logical workspace boundaries unless an OS-specific sandbox proves stronger isolation; do not market them as kernel-level isolation.

**Exit gate:** All file operations are rooted and tested per platform; the desktop drawer routes to real storage; plugin states reflect live lifecycle; failures roll back accurately.

**Execution checklist:**

- [ ] **Q10.001 — Document the exact security meaning of each L1-L4 tier and its platform enforcement.**  
  - Evidence: Threat model distinguishes application path policy from OS sandbox/container enforcement.
- [ ] **Q10.002 — Create platform-specific storage adapters for Android internal storage/SAF, Windows app data, Linux XDG paths and browser storage.**  
  - Evidence: Common code never hardcodes an Android path.
- [ ] **Q10.003 — Use canonical path containment, traversal rejection and symlink/reparse-point checks on every platform.**  
  - Evidence: Adversarial tests cover `..`, absolute paths, UNC, junctions, symlinks and race conditions.
- [ ] **Q10.004 — Complete QAZ Container Explorer as a desktop drawer over the existing safe file coordinator.**  
  - Evidence: Folder tree, breadcrumbs, recent files, bookmarks and previews operate on real Tier 4 storage.
- [ ] **Q10.005 — Make Run Python an explicit action and never execute code on selection or preview.**  
  - Evidence: UI and integration tests prove preview is read-only and execution requires confirmation/action.
- [ ] **Q10.006 — Handle large directories lazily with paging/search rather than recursive full-tree scans.**  
  - Evidence: Performance test covers a synthetic large directory without UI freeze.
- [ ] **Q10.007 — Separate read, write, execute, delete, import/export and terminal-open capabilities.**  
  - Evidence: Permission checks are applied at the operation boundary, not only the UI.
- [ ] **Q10.008 — Make SAF/desktop document grants revocation-aware and recoverable.**  
  - Evidence: Stale URI/handle errors prompt reauthorization without data loss.
- [ ] **Q10.009 — Connect PluginManager UI to authoritative live runtime snapshots and persisted preferences.**  
  - Evidence: UI distinguishes REGISTERED, LOADED, UNLOADED, EXECUTING, ERROR and DISABLED.
- [ ] **Q10.010 — Commit plugin enabled state only after the runtime lifecycle operation succeeds.**  
  - Evidence: Failure tests verify database rollback and accurate audit outcome.
- [ ] **Q10.011 — Separate manifest fingerprint/integrity check from cryptographic signature verification.**  
  - Evidence: No UI says signature verified unless an actual trusted key signature validates.
- [ ] **Q10.012 — Expose plugin capabilities, dependencies, version, startup behavior and last error.**  
  - Evidence: User can inspect requested permissions before enabling.
- [ ] **Q10.013 — Disallow arbitrary downloaded DEX/JAR/SO/executable plugin loading.**  
  - Evidence: Policy tests block unsafe dynamic executable imports; only approved modules/configuration are permitted.
- [ ] **Q10.014 — Add plugin crash isolation, timeout, cancellation and resource ceilings.**  
  - Evidence: A misbehaving plugin cannot freeze the shell or leave partial state.
- [ ] **Q10.015 — Add export/restore for declarative plugin configuration and workspace bookmarks.**  
  - Evidence: Export contains no credentials and restore validates every referenced capability.

### Q11 — Native Offline AI Inference Runtime

**Priority:** P0/P1 - core AI foundation  
**Dependencies:** Q0-Q4 and target platforms Q5-Q7; Q10 storage boundaries.  
**Historical lineage:** Carries v16 Phase 04 AI bridge, v17 Tasks 047-064 and the current optional llama.cpp CMake/JNI integration.

Make GGUF inference real and self-contained per supported target. Model inspection, registry entries, JSON persona data and loopback HTTP calls do not count as embedded inference.

**Exit gate:** A real locally stored GGUF model loads and generates tokens with network disabled on each claimed target; cancellation, unload, memory, ABI and thermal behavior are verified.

**Execution checklist:**

- [ ] **Q11.001 — Map the current LocalLlmBridge, LoopbackLocalInferenceRuntime, OfflineModelInspector, QazLocalInferenceDriver and CMake llama.cpp path.**  
  - Evidence: Architecture document identifies which path performs actual token generation and which only inspects or proxies.
- [ ] **Q11.002 — Pin llama.cpp to an explicit reviewed commit and retain license/third-party notice.**  
  - Evidence: Build is reproducible from pinned source and the notice matches vendored code.
- [ ] **Q11.003 — Create Android native target for supported ABIs and verify JNI load path.**  
  - Evidence: APK inspection shows correct `.so` per ABI; unsupported ABIs report feature unavailable.
- [ ] **Q11.004 — Create separate Windows and Linux native runtime targets after desktop platform adapters exist.**  
  - Evidence: Each desktop package contains matching native library; no Android JNI dependency leaks into JVM app.
- [ ] **Q11.005 — Implement model load, unload and session lifecycle with deterministic native resource release.**  
  - Evidence: Repeated load/unload cycles do not leak native memory or leave worker threads.
- [ ] **Q11.006 — Implement streaming tokens, stop generation, cancellation and timeout.**  
  - Evidence: User cancellation stops native generation promptly and leaves session usable.
- [ ] **Q11.007 — Implement configurable context length, batch size, thread count and memory ceiling.**  
  - Evidence: Parameters are validated against model metadata and device budget.
- [ ] **Q11.008 — Implement capability detection using ABI, free memory, storage, thermal state and benchmarked model characteristics.**  
  - Evidence: The runtime never promises a model will fit based only on nominal device RAM.
- [ ] **Q11.009 — Start with CPU inference and add acceleration only behind verified capability checks.**  
  - Evidence: CPU fallback works; unsupported GPU/Vulkan/OpenCL paths are not selected.
- [ ] **Q11.010 — Keep loopback service as an optional external backend, separate from embedded runtime.**  
  - Evidence: UI clearly identifies Embedded, Local Service and Unavailable modes.
- [ ] **Q11.011 — Ensure inference works with network disabled after a model is installed.**  
  - Evidence: Airplane-mode generation test succeeds without DNS, cloud keys or remote server.
- [ ] **Q11.012 — Harden JNI boundaries, input size limits, native error propagation and crash diagnostics.**  
  - Evidence: Invalid arguments and malformed model inputs produce controlled errors, not process crashes.
- [ ] **Q11.013 — Redact full private model paths and prompt/token content from default logs.**  
  - Evidence: Debug logs identify model ID and error code without disclosing private user data.
- [ ] **Q11.014 — Add native unit tests, fixture tests and per-platform integration tests.**  
  - Evidence: CI reports host-native tests and Android NDK tests independently; a skipped NDK build is not marked PASS.
- [ ] **Q11.015 — Benchmark tokens/sec, first-token latency, peak RAM and thermal response on the A53 and desktop references.**  
  - Evidence: Metrics include model quantization, context and device temperature; no unsupported performance promise.

### Q12 — QAZ AI Model Foundry & Beginner Model Installer

**Priority:** P1 - after native runtime  
**Dependencies:** Q10 storage and Q11 inference.  
**Historical lineage:** Carries v17 Tasks 065-085 and the previous Starter Model Catalog.

Give new users a simple optional model installer without requiring terminal commands. Downloads are pinned, resumable, license-aware and verified before they become selectable.

**Exit gate:** A beginner can select one approved starter model, download it safely, pass hash/GGUF validation, load it in the native runtime and generate an offline response.

**Execution checklist:**

- [ ] **Q12.001 — Define QAZ AI Model Foundry as an in-app screen, not a shell script or separate Termux workflow.**  
  - Evidence: A first-time user can navigate and install without terminal knowledge.
- [ ] **Q12.002 — Keep SmolLM2 360M Instruct, TinyLlama 1.1B Chat and Phi-3 Mini 4K Instruct as optional choices.**  
  - Evidence: Catalog contains model ID, repository, file, quantization, size estimate, license and tested runtime template.
- [ ] **Q12.003 — Pin each upstream model repository to a reviewed immutable commit/revision.**  
  - Evidence: No download entry is enabled while commit revision is unresolved.
- [ ] **Q12.004 — Pin an independently verified SHA-256 digest and expected file size for every selected GGUF file.**  
  - Evidence: Catalog validation fails closed when digest, revision or size is missing or malformed.
- [ ] **Q12.005 — Record and show license/source attribution before download.**  
  - Evidence: User acceptance is stored per model revision and included in export metadata.
- [ ] **Q12.006 — Check available storage with space for partial download, final model, metadata and safety margin.**  
  - Evidence: Insufficient-space test prevents start and explains required space.
- [ ] **Q12.007 — Check runtime compatibility separately from file download compatibility.**  
  - Evidence: A model may be downloaded but marked not loadable on an unsupported ABI or device budget.
- [ ] **Q12.008 — Use Android DownloadManager or a platform download service with resumable progress.**  
  - Evidence: Pause/resume, network loss, process restart and duplicate taps are tested.
- [ ] **Q12.009 — Write to a temporary staging file and verify digest, size and GGUF header before atomic promotion.**  
  - Evidence: Corrupt/truncated files never appear as installed/selectable.
- [ ] **Q12.010 — Support user-chosen SAF/document storage where appropriate while retaining a reliable application-managed model index.**  
  - Evidence: Storage provider loss is detected and the model is not silently marked ready.
- [ ] **Q12.011 — Separate `DISCOVERED`, `DOWNLOADING`, `VERIFYING`, `INSTALLED`, `LOADABLE`, `LOADED`, `ERROR` and `REMOVED` states.**  
  - Evidence: UI state is derived from actual file and runtime checks, not a single enabled Boolean.
- [ ] **Q12.012 — Use correct prompt templates per model; do not apply one generic chat template to all three.**  
  - Evidence: Golden prompt-format tests cover each catalog entry and unknown templates fail visibly.
- [ ] **Q12.013 — Provide safe delete, keep metadata, re-download and verify actions.**  
  - Evidence: Deletion cannot remove arbitrary files outside the managed model root.
- [ ] **Q12.014 — Make Phi-3 Mini an advanced choice with conservative context and memory gating.**  
  - Evidence: Installer explains resource demands and does not imply A53 will run it smoothly.
- [ ] **Q12.015 — Run first-generation smoke test after installation and offer a clear diagnosis if load or token generation fails.**  
  - Evidence: Model status becomes READY only after a real response is generated with network disabled.

### Q13 — QAZ & Vera Persona, Memory and Companion Orchestration

**Priority:** P1 - after runtime stability  
**Dependencies:** Q11 and Q12; Q0 privacy/log policy.  
**Historical lineage:** Carries v16 Phase 04 AI companion and Beta persona/memory direction.

Bring QAZ and Vera into one predictable local companion architecture while retaining separate personalities, explicit memory boundaries and user control.

**Exit gate:** Both personas can use supported local models, correct prompt formats, bounded local memory and offline tools without sharing unintended state.

**Execution checklist:**

- [ ] **Q13.001 — Create separate versioned persona profiles for QAZ and Vera rather than mixing personality prompts into engine code.**  
  - Evidence: Persona content can be edited/tested independently from inference runtime.
- [ ] **Q13.002 — Preserve QAZ doctrine: concise, factual, direct, evidence-aware, non-biased and no invented personal ego.**  
  - Evidence: Persona regression examples test verbosity, uncertainty and instruction hierarchy.
- [ ] **Q13.003 — Preserve Vera's distinct identity and voice without allowing persona text to override security or system boundaries.**  
  - Evidence: Tests verify safety/policy instructions take precedence over persona prompts.
- [ ] **Q13.004 — Create a model-specific prompt adapter that includes the correct ChatML/Zephyr/Phi-style template.**  
  - Evidence: Prompt adapter chooses based on verified catalog metadata and rejects unknown templates.
- [ ] **Q13.005 — Separate short conversation context from durable user-approved memory.**  
  - Evidence: Memory policy labels retention duration and user control for each data class.
- [ ] **Q13.006 — Make memory opt-in, inspectable, exportable and deletable inside QAZ.**  
  - Evidence: User can review exactly what is stored and clear it without deleting unrelated project files.
- [ ] **Q13.007 — Encrypt sensitive local conversation/memory data using platform-secure key storage where available.**  
  - Evidence: Threat model and recovery design document key loss and backup limitations.
- [ ] **Q13.008 — Keep model-generated memory proposals uncommitted until user or deterministic policy accepts them.**  
  - Evidence: No model can silently rewrite its own durable persona or user memory.
- [ ] **Q13.009 — Separate tool registry and tool permission policy from model text output.**  
  - Evidence: A model cannot invoke file, shell, network or microphone actions solely by emitting arbitrary text.
- [ ] **Q13.010 — Require explicit consent for terminal commands, file writes, downloads and microphone access.**  
  - Evidence: Permission tests verify no side effect happens on preview or suggestion.
- [ ] **Q13.011 — Implement conversation cancellation, model switching and context reset.**  
  - Evidence: Switching models does not leak stale KV cache or incompatible prompt state.
- [ ] **Q13.012 — Add citations/provenance when local documents or project files are used as context.**  
  - Evidence: Responses identify file sources and do not claim unsupported citations.
- [ ] **Q13.013 — Make offline mode enforceable and visible.**  
  - Evidence: Network-disabled integration tests cover conversation, memory and approved local tools.
- [ ] **Q13.014 — Add persona/agent evaluation set with expected behavior and known limitations.**  
  - Evidence: Regression report measures factuality, prompt formatting and memory boundaries without claiming general intelligence.
- [ ] **Q13.015 — Provide a diagnostics export that redacts private conversation contents by default.**  
  - Evidence: User explicitly chooses any private transcript inclusion.

### Q14 — QAZ Visual Identity, Mobile/Desktop Modes & Nebula Glass

**Priority:** P1/P2 - product experience  
**Dependencies:** Q1 doctrine, Q3 architecture, Q4 shared design contracts and Q5-Q8 targets.  
**Historical lineage:** Consolidates v16 Phases 02-04, v17 Phase 7 addendum Tasks 113-144 and asset provenance records.

Unify visual identity while keeping Mobile Mode practical and Desktop Mode customizable. Third-party platform names remain reference language in internal docs only; QAZ ships original naming, art, sounds and assets.

**Exit gate:** Mobile/Desktop boundaries are reliable, desktop icons are movable only in desktop mode (except the QAZ Orb), theme packs are portable and asset provenance is complete.

**Execution checklist:**

- [ ] **Q14.001 — Keep Mobile Mode as the default phone layout and Desktop Mode as an explicit user-selected workspace.**  
  - Evidence: Mode switching and process restart preserve the chosen mode without corrupting navigation.
- [ ] **Q14.002 — Allow movable, snap-to-grid application icons only in Desktop Mode.**  
  - Evidence: Mobile ordinary shortcuts remain in the mobile layout; QAZ Companion Orb remains the defined exception.
- [ ] **Q14.003 — Implement the QAZ Workspace Bar as the original desktop bottom bar.**  
  - Evidence: Bar supports launchers, active tasks, notifications/status and window controls appropriate to QAZ.
- [ ] **Q14.004 — Implement QAZ Orb Folders for categorized app groups.**  
  - Evidence: Folder open/close, keyboard focus, touch and drag operations are tested.
- [ ] **Q14.005 — Retain three distinct selectable layout presets: Neon Canvas, Glass Medallion and Rescue Status.**  
  - Evidence: Each preset has separate saved layout/theme settings and can be reset.
- [ ] **Q14.006 — Retain independent semantic icon packs: Neon Outline Glyphs, Nebula Glass Medallions, Rescue Utility Icons and QAZ Signature Pack.**  
  - Evidence: All packs map to the same app identity registry; appearance changes do not change launch targets.
- [ ] **Q14.007 — Implement animation Stage A as a one-time entrance/light sweep and Stage B as interaction-triggered behavior.**  
  - Evidence: Idle state becomes fully still and does not consume continuous animation resources.
- [ ] **Q14.008 — Improve QAZ Orb physics with bounded movement, damping, edge bounce, interruption and immediate grab control.**  
  - Evidence: User can stop/recapture the orb instantly; it never continues uncontrollably after touch-down.
- [ ] **Q14.009 — Apply edge-hit sparkles and optical flashes only as short event animations.**  
  - Evidence: Reduced-motion mode and battery saver disable or soften effects.
- [ ] **Q14.010 — Use original QAZ naming in product strings; retain PS Vita, Windows, VLC and similar names only in private reference documentation where necessary.**  
  - Evidence: Branding lint detects borrowed platform/brand names in app-facing resources.
- [ ] **Q14.011 — Review copyright/trademark, license and design-similarity risks for every third-party reference asset.**  
  - Evidence: Asset provenance includes author/source, license, permission, modifications and review status.
- [ ] **Q14.012 — Build glass material presets with controlled refraction, specular sheen, inner lens and semantic palette.**  
  - Evidence: Preset previews work across Android/desktop renderers with graceful fallback.
- [ ] **Q14.013 — Support still icons plus optional animated GIF/WebP/vector animation assets with a static default fallback.**  
  - Evidence: Asset loader validates formats, frame rate, dimensions and memory bounds per platform.
- [ ] **Q14.014 — Keep QAZ mood/emoticon text and art state synchronized with actual companion/game state.**  
  - Evidence: Mood is derived from events and never implies hidden health or user data outside the game context.
- [ ] **Q14.015 — Add theme import/export validation and provenance checks.**  
  - Evidence: Malformed or untrusted themes cannot execute code or install fonts/scripts.

### Q15 — System Utilities, Device Telemetry, Power & Accessibility

**Priority:** P1/P2 - device experience  
**Dependencies:** Q5, Q9, Q10, Q14.  
**Historical lineage:** Consolidates v16 Phases 07/09 and early v5.1 HUD/Power Manager.

Provide useful hardware and OS information without root, fake values or unnecessary background activity. Build adaptive behavior that respects device class, power state and accessibility.

**Exit gate:** Telemetry is accurate and permission-aware; power profiles have measurable behavior; accessibility and device-adaptation tests pass.

**Execution checklist:**

- [ ] **Q15.001 — Inventory each displayed telemetry value and identify its authoritative Android/Windows/Linux API.**  
  - Evidence: Each metric is tagged real, estimated, unavailable or unsupported.
- [ ] **Q15.002 — Remove or relabel metrics that cannot be queried without root or platform-specific privilege.**  
  - Evidence: UI never fabricates CPU temperature, network throughput or battery health.
- [ ] **Q15.003 — Implement adaptive refresh intervals based on screen visibility, user request and power mode.**  
  - Evidence: Background polling stops or slows when the screen is not visible.
- [ ] **Q15.004 — Create Balanced, Performance and Battery Saver profiles with documented tradeoffs.**  
  - Evidence: Profile tests verify frame/worker policy changes without disabling core safety operations.
- [ ] **Q15.005 — Ensure model inference obeys thermal throttling and user-set resource budgets.**  
  - Evidence: Hot-device test reduces work or pauses inference gracefully.
- [ ] **Q15.006 — Add reduced-motion, sound-off, haptic-off and high-contrast settings.**  
  - Evidence: Accessibility preferences are honored across mobile and desktop surfaces.
- [ ] **Q15.007 — Test TalkBack and keyboard navigation for all main screens.**  
  - Evidence: Focus order and accessible labels are documented and tested.
- [ ] **Q15.008 — Test touch target size, font scaling, color contrast and window scaling.**  
  - Evidence: Android accessibility scanner/lint plus manual checks record defects.
- [ ] **Q15.009 — Provide device capability profiles without assuming Samsung-specific APIs exist elsewhere.**  
  - Evidence: Fallback profile works on AOSP and non-Samsung devices.
- [ ] **Q15.010 — Use WorkManager or platform scheduling only for user-visible persistent background tasks.**  
  - Evidence: No hidden polling or unnecessary long-running service is added.
- [ ] **Q15.011 — Make soundscape and haptic channels independently configurable.**  
  - Evidence: A user can disable game sounds while keeping important system alerts.
- [ ] **Q15.012 — Measure wake locks, background CPU, network activity and scheduled jobs.**  
  - Evidence: Performance report lists each background component and its reason.
- [ ] **Q15.013 — Provide privacy notices for metrics and allow export/clear of diagnostic history.**  
  - Evidence: Telemetry collection remains app-local unless explicitly shared.
- [ ] **Q15.014 — Create low-memory behavior and bitmap/animation caching budgets.**  
  - Evidence: Stress test confirms graceful reduction rather than process crash.
- [ ] **Q15.015 — Run acceptance on A53 plus a lower-memory Android device and tablet/DeX configuration.**  
  - Evidence: Device report shows measured behavior and any excluded target.

### Q16 — QAZ Companion, Hidden GEMS Arcade & Creative Applications

**Priority:** P2 - after core stability  
**Dependencies:** Q11-Q15; animation/audio engine and persistence must be reliable.  
**Historical lineage:** Carries Beta 1.0 Hidden GEMS, QAZ Mood Icon, Companion Orb, Ocarina and earlier emoticon/sticker/music concepts.

Develop the playful QAZ identity without destabilizing the main workspace or running idle animations continuously. Games and creative tools must be optional, self-contained and accessible.

**Exit gate:** Hidden GEMS runs in an isolated secondary workspace; game state is separate from the real desktop; Ocarina microphone is opt-in; assets have static fallbacks.

**Execution checklist:**

- [ ] **Q16.001 — Keep Hidden GEMS in a separate workspace/scene so gameplay cannot move or corrupt actual home-screen shortcuts.**  
  - Evidence: Entering/exiting game returns the main workspace exactly to its previous saved arrangement.
- [ ] **Q16.002 — Define Shuttle Mode as an explicit four-tap activation sequence with accessible alternative controls.**  
  - Evidence: Accidental activation is prevented; user can cancel and disable the gesture.
- [ ] **Q16.003 — Use stylized bubble/fish alien families with distinct shapes, palette origins and animation signatures.**  
  - Evidence: Four families are visually distinguishable and use original QAZ designs.
- [ ] **Q16.004 — Implement the invasion rule: five enemy captures of one app-planet trigger a rescue mission.**  
  - Evidence: Game-rule unit tests cover capture counts, recovery and edge conditions.
- [ ] **Q16.005 — Give QAZ playful energy-pulse/bubble projectiles, themed glow, cooldowns and upgrade states.**  
  - Evidence: All weapons remain cartoon game effects with no real-world weapon simulation.
- [ ] **Q16.006 — Create rescue missions where QAZ enters the enemy color field and recovers captured app icons.**  
  - Evidence: Mission end restores icon registry; no actual app package is uninstalled or moved.
- [ ] **Q16.007 — Design four distinct alien bosses, including the large jellyfish-like boss, with non-graphic defeat animations.**  
  - Evidence: Boss phases, telegraphs and hit responses are deterministic and testable.
- [ ] **Q16.008 — Create transformable QAZ icon packs: mascot orb, shuttle, shield, powered-up and damaged/mood states.**  
  - Evidence: All variants map to one app identity and maintain readable fallback icon.
- [ ] **Q16.009 — Display in-game HP and SP text bars only while the game is active; keep normal desktop icon mode free of game HUD.**  
  - Evidence: UI tests verify game-only overlays do not leak onto the normal desktop.
- [ ] **Q16.010 — Map actual game events to expressive illustrated mood/emoticon assets.**  
  - Evidence: Hit, shield gain, booster gain/loss, recovery and victory states have explicit mapping.
- [ ] **Q16.011 — Support animated icon/mood packs with frame, memory and decode limits.**  
  - Evidence: Large or malformed GIF/WebP/vector assets fall back to static artwork without crash.
- [ ] **Q16.012 — Improve Companion Orb drag/bounce physics with instant capture, friction, adjustable velocity and optional spark effects.**  
  - Evidence: No delayed recapture; performance test confirms idle state is static.
- [ ] **Q16.013 — Create Bubble Ocarina as a standalone QAZ-style instrument interface with large touch-friendly notes.**  
  - Evidence: Notes produce consistent tones and are testable without microphone.
- [ ] **Q16.014 — Add optional breath detection using microphone input only after explicit toggle and permission.**  
  - Evidence: Mic is off by default; breath envelope is processed locally and raw audio is not recorded or uploaded.
- [ ] **Q16.015 — Create local achievements/GEM Ledger and cosmetic unlocks without pay-to-win mechanics or external accounts.**  
  - Evidence: Achievements persist locally, can be reset/exported, and never modify app functionality or user files.

### Q17 — Measured Performance, Script Hardening, Latency & Battery Longevity

**Priority:** P1 - after scope stabilizes  
**Dependencies:** Q3-Q16; do not begin broad optimization before feature boundaries and baselines are stable.  
**Historical lineage:** Consolidates v16 Phase 09, v17 performance/thermal tasks and the user's requested final hardening stage.

Harden and simplify the evolved system after architecture and product features settle. Optimize measured bottlenecks, reduce duplicate code, split responsibilities, lower latency and protect battery longevity without sacrificing reliability.

**Exit gate:** Performance budgets are based on measured baselines; refactoring reduces duplication/coupling; regression and battery tests show no critical regressions.

**Execution checklist:**

- [ ] **Q17.001 — Establish repeatable baseline benchmarks before changing code.**  
  - Evidence: Benchmarks record device/OS/build/model/workload, startup, frame timing, memory, CPU, I/O, battery and thermal state.
- [ ] **Q17.002 — Profile the largest and hottest source components after Q3 decomposition.**  
  - Evidence: Profiler evidence identifies functions/classes responsible for latency or memory pressure.
- [ ] **Q17.003 — Remove duplicated logic only after identifying equivalence and ownership.**  
  - Evidence: Shared helpers have tests and no behavior change is unreviewed.
- [ ] **Q17.004 — Shrink scripts by extracting reusable responsibilities, not minifying source or compressing names.**  
  - Evidence: Scripts have clear CLI contracts, small modules and unit tests.
- [ ] **Q17.005 — Remove dead code, unreachable branches and stale compatibility shims after usage audit.**  
  - Evidence: Coverage/reference report demonstrates code is unused before deletion.
- [ ] **Q17.006 — Reduce unnecessary Compose recomposition and stabilize state ownership.**  
  - Evidence: Macrobenchmark/frame traces show improvements on target devices.
- [ ] **Q17.007 — Cache decoded assets and previews with bounded memory and eviction.**  
  - Evidence: Stress tests show cache stays within configured budget.
- [ ] **Q17.008 — Avoid continuous idle animation for icons, Orb, stickers and desktop elements.**  
  - Evidence: Idle animation tracing shows near-zero frame work when no interaction occurs.
- [ ] **Q17.009 — Optimize terminal output batching and large-file/directory rendering.**  
  - Evidence: Large output/file tests remain responsive without unbounded memory growth.
- [ ] **Q17.010 — Use adaptive concurrency and cancellation for downloads, hashing, file indexing and inference.**  
  - Evidence: Background tasks stop when cancelled and do not starve UI thread.
- [ ] **Q17.011 — Reduce battery use from timers, telemetry, haptics, audio, wake locks and background jobs.**  
  - Evidence: Battery tests compare a repeatable idle/active workload against Q0 baseline.
- [ ] **Q17.012 — Apply thermal-aware model inference and animation scaling.**  
  - Evidence: Thermal stress test lowers work without corrupting session or model state.
- [ ] **Q17.013 — Audit APK/AAB size, native ABI splits, unused resources and R8 rules.**  
  - Evidence: Package analysis proves which optimizations are safe; reflection/JNI entry points are preserved.
- [ ] **Q17.014 — Harden release scripts with strict mode, typed arguments, safe temporary directories and clear exit codes.**  
  - Evidence: Shell/Python tests include missing inputs, invalid paths, interrupted tasks and permission errors.
- [ ] **Q17.015 — Run regression suite on Android, Windows, Linux and web targets after shared-code changes.**  
  - Evidence: Target-specific CI matrix reports actual pass/skip/fail states.
- [ ] **Q17.016 — Compare before/after performance and battery measurements; revert optimizations with no meaningful benefit or new instability.**  
  - Evidence: Change log includes measured delta, confidence and test conditions.

### Q18 — Release, Distribution, Documentation & Long-Term Maintenance

**Priority:** P0 - final release gate  
**Dependencies:** Q0-Q17.  
**Historical lineage:** Carries v16 Phase 10, v17 release readiness and Beta 1.0 version policy.

Ship each QAZ target as the right product with the correct package, version, signature, notices, installation instructions, support bundle and rollback path. Maintain historical continuity and accurate completion claims.

**Exit gate:** Every released target has a reproducible artifact, checksum, version/signature record, installation/update guide, test evidence, third-party notices and recovery plan.

**Execution checklist:**

- [ ] **Q18.001 — Maintain a release manifest per platform rather than one Android-centric manifest for all targets.**  
  - Evidence: Manifest records OS, architecture, package format, version, code/revision, signer and checksum.
- [ ] **Q18.002 — Keep beta display version and monotonically increasing Android versionCode separate.**  
  - Evidence: Automated test blocks Android code downgrade and version metadata mismatch.
- [ ] **Q18.003 — Generate Windows/Linux/web build identifiers from the same release source while preserving platform-native version requirements.**  
  - Evidence: Cross-platform version checker compares canonical values and target metadata.
- [ ] **Q18.004 — Produce Android APK/AAB with verified signing configuration and ABI coverage.**  
  - Evidence: Artifact signature and package identity are checked after build.
- [ ] **Q18.005 — Produce Windows installer on Windows CI and Linux packages on Linux CI.**  
  - Evidence: Artifacts install in clean target VMs and pass launch smoke tests.
- [ ] **Q18.006 — Publish browser companion through a documented HTTPS deployment pipeline.**  
  - Evidence: Production URL, service-worker behavior and rollback are verified.
- [ ] **Q18.007 — Generate SBOM or dependency inventory for Kotlin, native, model and packaged resources.**  
  - Evidence: Third-party notices and licenses are complete for shipped artifacts.
- [ ] **Q18.008 — Track model weights and model metadata as separately licensed assets; do not bundle without approval.**  
  - Evidence: Each model has upstream source, revision, checksum, license and user download consent.
- [ ] **Q18.009 — Create installation, update, uninstall, migration and rollback documentation for each platform.**  
  - Evidence: A tester unfamiliar with the project can follow the guide successfully.
- [ ] **Q18.010 — Create a user-safe diagnostic bundle with default redaction.**  
  - Evidence: Support export omits secrets, private conversation content, full path names and authentication data.
- [ ] **Q18.011 — Define beta release channels, changelog policy and feedback capture.**  
  - Evidence: Release notes distinguish new, changed, fixed, known limitation and not-yet-tested features.
- [ ] **Q18.012 — Preserve historical roadmap and version archives; add Q-Phase mapping as a new active layer.**  
  - Evidence: Archive checksums confirm no historical documents were silently rewritten.
- [ ] **Q18.013 — Create maintenance cadence for dependency security, OS compatibility, native libraries and model catalog revisions.**  
  - Evidence: Maintenance schedule has owners, severity definitions and end-of-support rules.
- [ ] **Q18.014 — Run final acceptance matrix for every platform claimed as supported.**  
  - Evidence: No platform is promoted from experimental to supported without install, update, feature and recovery evidence.
- [ ] **Q18.015 — Produce a final release evidence pack with exact build commands, environment, test results, artifact hashes and known issues.**  
  - Evidence: Release is blocked if required evidence is absent or a critical test is only assumed.

## Cross-phase gates

### Security and privacy
- Every phase must identify data collected, permission used, local/network boundary, threat model, log redaction and recovery behavior.
- Do not claim L1-L4 is OS/kernel isolation unless the relevant platform implementation proves it.
- Never load arbitrary executable plugins or model-supplied commands without a trusted capability gate.

### Testing and completion evidence
- Every changed class/function gets direct tests for normal, boundary and failure cases.
- A source audit, unit test, integration test, package test and physical-device test are different evidence types.
- Record exact commands, tool versions, OS/device, commit ID, exit code and artifacts.
- A skipped native build or emulator-only test must remain visibly skipped/not tested.

### Rollback and data safety
- Backup before schema, signing, version, package, filesystem or platform migration.
- One subsystem per change set; preserve a known-good branch/tag.
- Do not delete historic files or move user workspaces automatically.

## Target architecture at maturity

```text
QAZ GEMSTONE Product Family
|-- Android App (mobile, tablet, DeX, supported ChromeOS)
|-- Windows Desktop App (native installer + ConPTY + Windows adapters)
|-- Linux Desktop App (native packages + POSIX PTY + XDG adapters)
|-- Browser Companion (PWA/web; deliberately constrained capabilities)
|
|-- Shared Kotlin/domain contracts and portable UI modules
|-- Platform adapters (storage, terminal, permissions, media, telemetry, secure storage)
|-- Native runtimes (Android JNI, Windows/Linux native AI/PTY as required)
|-- QAZ/Vera AI orchestration and Model Foundry
|-- Visual identity, desktop, companion and creative feature systems
|-- Tests, build/release, docs, provenance and recovery
```

## Historical source files used

- `docs/CHANGELOG.md`
- `docs/MASTER_PLAN.md`
- `docs/HISTORICAL_BACKLOG_MAPPING.md`
- `docs/old_version_records/v16.0_vc16/`
- `docs/old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md`
- `docs/old_version_records/v16.0_vc16/FUTURE_UPGRADES_500_v7.0_archive.md`
- `docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md`
- `docs/QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md`
- `docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json`
- `docs/current_beta/02_QAZ_BETA_1_PHASE9_MASTER_CHECKLIST.md` and `08_PREVIOUS_ROADMAP_CARRY_FORWARD_AUDIT.md` where present in the active archive.

## Disclaimer on optional code from Freebuff/Codebuff or other agents

Any generated script, patch, class or architecture suggestion is an optional proposal, not an instruction to paste blindly. Inspect its source, license, security, dependency footprint, secrets handling, tests and platform compatibility. Use a separate branch/worktree, apply a small diff, run the full relevant tests and revert anything that weakens QAZ doctrine or existing guarantees.