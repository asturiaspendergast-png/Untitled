# QAZ GEMSTONE — Target Repository Hierarchy & Modularization Blueprint

## 1. Current measured source footprint

Latest supplied source archive inventory:

- 152 production Kotlin files; approximately 92,456 Kotlin source lines.
- 45 test source files; approximately 16,831 test lines.
- 8 C/C++ source/build files; approximately 871 lines.
- 8 scripts; approximately 1,231 lines.
- 30 documentation files; approximately 3,785 lines.
- Gradle currently includes only `:app`; there are not yet shared KMP, desktop or web app modules.

Largest Kotlin files from the source inventory include:

| File | Approx. lines | Suggested responsibility split |
|---|---:|---|
| `QazDesktopViewModel.kt` | 6,801 | desktop state/navigation, terminal lifecycle, files, plugins, themes, recovery |
| `QazTerminalBuiltins.kt` | 2,541 | command registry, filesystem, diagnostics, network, AI, project and media groups |
| `QazCompanionCoordinator.kt` | 2,179 | inference session, conversation, persona/memory and model lifecycle |
| `PythonContainerEngine.kt` | 2,062 | lexer/parser, evaluator, runtime state, builtins and resource limits |
| `TerminalWorkspaceScreen.kt` | 2,059 | output renderer, tabs, keyboard, history and side panels |
| `QazBetaPhase9Suite.kt` | 1,866 | domain rules, game state, rendering, persistence and input |
| `OfflineModelInspector.kt` | 1,563 | GGUF reader, digest, metadata, license and prompt-template mapping |
| `DualFilesScreen.kt` | 1,475 | navigation, tree, dual pane, previews and file actions |
| `QazCompanionOverlay.kt` | 1,405 | overlay shell, companion state, controls and accessibility |
| `DesktopShellScreen.kt` | 1,383 | shell scaffold, mode-specific content, bars, overlays and navigation |
| `QazFileOperationsEngine.kt` | 1,274 | operation service, adapters, validation, progress and recovery |
| `QazDesktopRoot.kt` | 1,265 | app root, route graph, mode selection and dependency wiring |

The script directory is not dominated by very large files; the largest listed script is the approximately 403-line handoff builder. The problem to solve is mixed responsibility and tight coupling, not source-code minification.

## 2. Proposed top-level hierarchy

```text
qaz-gemstone/
|-- apps/
|   |-- androidApp/                 # existing Android application, migrated gradually
|   |-- desktopApp/                 # Windows + Linux Compose Desktop entry point
|   |-- webCompanion/               # constrained PWA/web application
|-- shared/
|   |-- core/
|   |   |-- domain/                 # platform-neutral entities and business rules
|   |   |-- contracts/              # interfaces for platform services
|   |   |-- versioning/             # beta ordinal and release metadata rules
|   |   |-- diagnostics/            # typed events and redaction policy
|   |-- designSystem/               # tokens, semantic colors, shared components
|   |-- features/
|       |-- terminal/
|       |-- files/
|       |-- plugins/
|       |-- companion/
|       |-- media/
|       |-- desktop/
|       |-- telemetry/
|       |-- creative/
|-- platform/
|   |-- android/
|   |   |-- storage/                # SAF, app-private roots, Room
|   |   |-- terminal/               # /system shell, JNI PTY
|   |   |-- permissions/
|   |   |-- secureStorage/
|   |   |-- distribution/
|   |-- windows/
|   |   |-- filesystem/             # drive, UNC, ACL, reparse points
|   |   |-- terminal/                # ConPTY, PowerShell/cmd
|   |   |-- secureStorage/
|   |   |-- packaging/
|   |-- linux/
|   |   |-- filesystem/             # XDG, permissions, symlinks
|   |   |-- terminal/                # POSIX PTY, signals
|   |   |-- secureStorage/
|   |   |-- packaging/
|   |-- web/
|       |-- storage/                 # browser storage and import/export
|       |-- permissions/
|       |-- serviceWorker/
|-- native/
|   |-- common/                      # shared native utilities only when justified
|   |-- android/                     # JNI entry points and Android CMake
|   |-- windows/                     # desktop native adapters if required
|   |-- linux/                       # desktop native adapters if required
|-- assets/
|   |-- brand/
|   |-- icons/packs/
|   |-- wallpapers/
|   |-- audio/
|   |-- fonts/
|   |-- animation/
|-- config/
|   |-- version/
|   |-- models/
|   |-- featureCapabilities/
|-- docs/
|   |-- active/                      # Q-Phase plans and current product docs
|   |-- architecture/
|   |-- platforms/
|   |-- release/
|   |-- research/
|   |-- history/                     # immutable copies/indexes; preserve old_version_records
|-- scripts/
|   |-- audit/
|   |-- build/
|   |-- release/
|   |-- docs/
|   |-- assets/
|-- tests/
    |-- common/
    |-- android/
    |-- windows/
    |-- linux/
    |-- web/
    |-- integration/
    |-- fixtures/
```

This is a **target hierarchy**, not a request to move all files in one operation. Keep the current repository paths until a particular migration is approved and tested. Avoid adding empty folders just to mimic this diagram.

## 3. Migration sequence

1. Generate a source/import/dependency map and mark Android-specific APIs.
2. Add architecture tests and focused unit tests before moving code.
3. Introduce small pure-domain packages inside the current app before extracting Gradle modules.
4. Extract one domain library with no Android dependencies.
5. Add a separate KMP shared library; keep `:app` as `com.android.application`.
6. Add Android adapters around existing Room, SAF, PTY/JNI and permissions.
7. Add desktop app module and platform adapters.
8. Move one feature at a time behind stable interfaces.
9. Add web companion only after capability boundaries are defined.
10. Retire old code only after dependency scans, tests and release rollback are proven.

## 4. File and class decomposition rules

- Consider splitting files over 800-1,000 lines when they have multiple responsibilities, complicated state ownership or poor test isolation.
- Do not split short cohesive files merely to hit a line count.
- Preserve public facade names where that prevents breaking UI/navigation; move implementation behind collaborators.
- One extraction per focused change set. Do not combine architecture rewrite, feature expansion and performance optimization in one patch.
- Every extracted component gets its own tests, dependency boundary and error contract.
- Avoid circular imports and service-locator growth; use explicit dependency construction.
- Keep Compose screens as presentation/state adapters, not owners of business rules and filesystem policy.

## 5. Script modularization rules

Organize scripts by responsibility: `audit`, `build`, `release`, `docs`, `assets`. Keep a thin CLI entry point and move reusable logic into typed modules. Add `--dry-run`, explicit paths, validation, useful error codes and tests where appropriate. Avoid shell commands assembled from untrusted paths. Avoid silent `except: pass`, broad catch-all success, hidden network calls and unpinned remote downloads. Do not minify scripts; readability and reliable diagnostics are more valuable than a few lines saved.

## 6. Suggested modular splits

### QazDesktopViewModel
- `DesktopNavigationState` / reducer
- `DesktopTerminalCoordinator`
- `DesktopFilesCoordinator`
- `DesktopPluginActions`
- `DesktopThemeAndLayoutCoordinator`
- `DesktopRecoveryCoordinator`
- keep `QazDesktopViewModel` as facade until migration is complete

### QazTerminalBuiltins
- command registry and parser
- filesystem commands
- system/diagnostic commands
- project/development commands
- AI/model commands
- media commands
- per-platform capability descriptors

### QazCompanionCoordinator
- inference session state
- conversation context builder
- persona profile loader
- durable memory controller
- tool permission gateway
- model lifecycle/selector

### PythonContainerEngine
- lexer/parser
- AST and evaluator
- runtime/environment
- builtins and supported standard subset
- execution budgets, cancellation and trace hooks

### OfflineModelInspector
- GGUF header parser
- metadata reader
- SHA-256 verification
- license/provenance reader
- prompt template resolver
- malformed fixture tests

### UI-heavy files
- separate state holders, reusable widgets, panels and navigation routes
- keep UI composables small and testable
- do not duplicate filesystem, plugin or game rules in UI callbacks

## 7. Required metrics before declaring modularization successful

- number of dependencies between modules
- cyclic dependency count (target zero)
- duplicate implementation count
- public API surface size
- largest file size and reason for any exception
- unit/integration test count and coverage of failure paths
- build time and incremental build time
- runtime latency and memory before/after

## 8. Optional external code contributions

Code from Freebuff/Codebuff, Gemini, other agents or repositories must be reviewed as third-party candidate input. Check license, source origin, dependencies, secret handling, malware/security risk, platform applicability and compatibility with QAZ doctrine. Apply one small patch in a separate branch/worktree, inspect the diff, test and retain provenance. Never paste an entire generated rewrite without review.
