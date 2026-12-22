# QAZ GEMSTONE — Remaster Specification v2.0
## Cross-platform cyberdeck, Python workstation, AI/persona platform, and avatar system

**Revision date:** 12 December 2026  
**Source archive inspected:** `qaz-gemstone (2).zip`  
**Primary product targets:** Android, Windows 11, and Linux desktop  
**Optional later targets:** macOS, ChromeOS/DeX refinements, and a limited Web/PWA companion  
**Product principle:** one coherent product and shared project format, with native platform adapters and separately verified installers—not one binary expected to run everywhere.

---

# 0. Executive outcome

QAZ GEMSTONE should become a **cross-platform, offline-first developer cyberdeck and AI companion workstation**. It should preserve the existing QAZ identity, four logical workspace tiers, terminal experience, local model system, persona research, atlas/mascot art, and the user's preference for a rootless, self-contained installation. It should no longer be architecturally constrained to Android.

The desired experience is:

- **Android:** an adaptable phone/tablet cyberdeck with a complete programmer keyboard, a true terminal session layer, real CPython where Android wheels exist, compact AI inference, and a low-resource avatar mode plus a selectable 3D mode.
- **Windows 11:** a native desktop application with a full multi-pane workbench, ConPTY terminal, PowerShell 7/CMD support, managed CPython environments, local model acceleration, and high-quality avatar rendering.
- **Linux:** a native desktop application with POSIX PTY support, Bash/Zsh/Fish discovery, XDG-compliant storage, managed CPython environments, local model acceleration, and the same persona/avatar interface.
- **All platforms:** the same QAZ project format, persona contracts, model catalog schema, settings schema, command concepts, and capability reporting. Platform-specific tools must be clearly identified instead of pretending that Windows, Linux and Android shells are identical.

The application must make a strict distinction between **shared product behavior** and **platform-native implementation**. Python on Android and Python on desktop can expose the same QAZ service contract while using different packaging/runtime adapters. Likewise, Android's process/PTY implementation, Linux's POSIX PTY, and Windows ConPTY can implement one terminal-session contract without pretending they use the same operating-system API.

## 0.1 Key architecture decisions

| Area | v2 decision | Reason |
|---|---|---|
| Application architecture | Kotlin Multiplatform + Compose Multiplatform, migrated incrementally | The project is already Kotlin/Compose; preserve that investment and extract shared logic instead of rewriting the whole app. |
| Android edition | Keep the existing Android application as the first-class mobile host | Preserve package identity, signing continuity, Room data, Android permissions and current offline-first behavior. |
| Windows/Linux desktop | Add a shared JVM desktop host using Compose Multiplatform | One desktop UI build can run on Windows and Linux, while native process, filesystem and packaging integrations stay platform-specific. |
| Python | CPython 3.12 as the first cross-platform compatibility baseline; platform-specific runtime providers | Chaquopy supports Python 3.12 on Android; current TensorFlow installation documentation lists Python 3.9–3.12. Validate each package/ABI before advertising support. |
| Terminal | One terminal session API; Android, POSIX and ConPTY process adapters | The terminal renderer and session UX should be shared, but process creation and PTY APIs must be native. |
| Persona | Restore the original `vera_bishop` package tree from its manifest and use it as a separately testable Python component | Do not translate or duplicate its cognition modules in Kotlin as a substitute for real Python imports. |
| Avatar | Recover and validate the documented Godot avatar project first; compare Godot embedding with Filament before committing to one renderer | The persona README describes an existing Godot bridge, but the supplied ZIP does not include the referenced Godot project/model assets. |
| Local LLM | Keep llama.cpp as the GGUF provider; build and verify a native backend per platform/ABI | llama.cpp provides Android, Windows and Linux build targets, with CPU and optional accelerator variants. |
| Specialist ML | LiteRT on Android; ONNX Runtime and/or native TensorFlow/PyTorch packages on desktop | A mobile inference runtime is not the same thing as full desktop TensorFlow/PyTorch. |
| Offline behavior | Offline-first remains the default; network services are opt-in | Preserve the existing project's strongest product boundary. |
| Plugins | Declarative manifests and sandboxed extension runtimes; no arbitrary native-code loading from user storage | Retain the project's no-dynamic-Dex/JAR/SO policy while making extension points more useful. |

## 0.2 What “cross-platform” means

Cross-platform does **not** mean that an APK can be installed on Windows or Linux, or that every feature has identical implementation details on every device. It means:

1. Each supported OS receives its own native installer/package.
2. Shared application logic and common UI behavior are reused where appropriate.
3. Each OS receives a real native terminal/process adapter and file-system adapter.
4. The Python and AI subsystems negotiate capabilities based on runtime, ABI, hardware and package support.
5. Shared projects and user data can move between devices through a versioned portable format.
6. Features are labelled `SUPPORTED`, `VERIFIED`, `EXPERIMENTAL`, `NOT BUILT`, `BLOCKED` or `UNSUPPORTED` using source-backed evidence.

A desktop UI screenshot or a platform selector does not count as a Windows/Linux application. A manifest that describes an MSI or DEB does not count as a built installer. A test of path-normalization rules does not count as a native OS process test.

---

# 1. Ground-truth audit of the supplied archive

This section records what is actually in the supplied archive, separate from the new design recommendations.

## 1.1 Source inventory and Android build boundary

The archive contains a substantial Android/Kotlin codebase and multiple platform-planning components. A direct archive count found approximately:

| Archive content | Count in the supplied ZIP | Notes |
|---|---:|---|
| Main-source Kotlin files under `app/src/main` | 337 | Android application source tree. |
| Kotlin test-source files under `app/src/test` | 82 | Presence is not proof that the full suite was executed in this audit. |
| Python files under `app/src/main` | 19 | Includes application/runtime-side Python assets or scripts. |
| Python files under `public/assets/aistudio` | 137 | Persona, cognition, tests, manifest/readme and related repository files. |
| Files under `app/src/main/cpp` | 11 | CMake/C++ native terminal and model-related sources. |

The Android build is still the only configured application build:

- `settings.gradle.kts` includes only `:app`.
- `app/build.gradle.kts` applies the Android application plugin, not the Kotlin Multiplatform or Compose Multiplatform plugins.
- `app/src/main/AndroidManifest.xml` and Android-specific dependencies define the current host.
- `app/src/main/cpp/CMakeLists.txt` has an Android PTY shared-library path and a non-Android POSIX host-smoke path, but does not have a complete Windows ConPTY implementation branch.

**Conclusion:** this is an Android-first project containing cross-platform contracts and planning/audit engines. It is not currently a multi-target KMP application and does not currently build Windows/Linux desktop installers.

## 1.2 Existing cross-platform groundwork—keep it

The project already contains useful material that should be reused:

- `QazMultiPlatformSupportEngine.kt` models Android, ChromeOS/DeX, Windows 11, Linux, macOS and Web/PWA surfaces.
- Its own current status table marks Android as `SUPPORTED` / `PACKAGED`, ChromeOS/DeX as `EXPERIMENTAL`, and Windows/Linux/macOS/Web as `NOT BUILT` with maturity `PRESENT IN SOURCE`.
- `QazPlatformNeutralContracts.kt` defines platform-neutral identities, terminal-session contracts, model metadata, path contracts, capability decisions and plugin descriptors. Its comments explicitly prohibit Android/Compose imports in that contract package.
- `QazKmpPureContractsAuditEngine.kt` checks the purity/boundaries of those contract models. This is a useful extraction starting point, but it is not itself a KMP build target.
- `QazWindows11SupportEngine.kt`, `QazWin11ConPtyShellEngine.kt`, `QazWin11PathMsiPkgEngine.kt`, `QazLinuxPosixPtyShellEngine.kt` and `QazLinuxXdgDebPkgEngine.kt` model or audit desktop behavior.
- `QazDesktopPackagingSpecGenerator.kt` creates JSON packaging specifications and a DEBIAN control-text artifact. It does **not** build an MSI, MSIX, DEB, RPM or AppImage installer.
- `QazCrossPlatformParityMatrixEngine.kt` provides a parity-audit direction that can be upgraded into a real build/test matrix.
- `QazLinuxPosixPtyShellEngine` uses modeled shell-discovery inputs to test contract behavior. It does not launch and verify a live Linux PTY session on a Linux host.
- `QazWin11ConPtyShellEngine` validates ConPTY naming/dispatch contracts and command classifications. It does not call `CreatePseudoConsole` and prove a live Windows terminal process.
- Existing tier-path validation and platform-specific path checks are valuable security work. They should become shared contracts backed by real filesystem tests on each OS.

**Important:** do not delete these engines simply because their names contain “Windows,” “Linux” or “KMP.” Promote their verified contracts into real modules, and keep their audit/report behavior where useful. Re-label pure contract checks so they cannot be confused with native integration tests.

## 1.3 Native CMake boundary

`app/src/main/cpp/CMakeLists.txt` currently does the following:

- Under `if(ANDROID)`, builds the `qazpty` shared library from the PTY core/JNI sources.
- Under `else()`, builds a static POSIX `qaz_pty_core` library linked to `util`, plus a host smoke executable and a llama smoke executable.
- The non-Android branch is therefore a POSIX-oriented host branch, not a Windows implementation.
- The llama JNI target is explicitly Android-only in the current CMake configuration and only selected Android ABIs are eligible.

**Required change:** split native builds by operating system (`ANDROID`, `WIN32`, `UNIX`) and by ABI. Do not let Windows inherit a POSIX `libutil` dependency or POSIX process code. Create separate native target tests for Android PTY, Linux PTY and Windows ConPTY.

## 1.4 Python reality

`PythonContainerEngine.kt` explicitly labels itself:

`QAZ Python-Compatible Subset (Not CPython)`

It is a bounded Kotlin interpreter for a subset of Python syntax and selected standard-library-like functions. `PythonStdlibModules.kt` and the QAZ module catalog do not make the app a complete Python installation. The dependency graph explicitly identifies important packages—including NumPy, SciPy, pandas, PyTorch and TensorFlow—as unsupported by that subset runtime.

The subset interpreter remains useful for a small, deterministic, restricted task mode, but it must no longer be presented as the normal Python environment. It should be renamed in the UI to something honest such as **QAZ Safe Script Subset** and kept separate from **CPython 3.12**.

## 1.5 Existing terminal and keyboard reality

`TerminalWorkspaceScreen.kt` is more advanced than a plain text terminal. It already has:

- Tabs and tab/session controls.
- ANSI output parsing and a custom terminal workspace presentation.
- A collapsible programmer/hacker key deck.
- ESC, TAB, CTRL+C, CTRL+D, cursor left/right, HOME, END, symbols and QAZ action chips.
- Custom programmer-symbol configuration and physical keyboard shortcut handling.

It is not yet the full independent virtual keyboard requested. The current key deck is a useful partial component. Keep it, extract the keymap model, and extend it into a proper keyboard surface with layers and layout profiles.

`QazPtySession.kt` and the current Android shell flow must be audited independently for true PTY behavior versus pipe-backed process I/O. Do not label a pipe stream a PTY. The native library must be built and tested before the UI reports native PTY support as available.

## 1.6 Persona repository and avatar facts

The archive contains 137 Python files under `public/assets/aistudio`, including a Vera README, a module manifest and many cognition/perception/memory/expression modules. The persona README describes a versioned `vera_bishop` package tree with `root`, `bark`, `trunk`, `branches`, `limbs`, `leaves`, `sandbox`, `tools` and tests. Its `manifest.py` defines an import graph and verifies that declared modules are importable.

However, the supplied ZIP stores many of these Python files as flat, hash-suffixed assets such as `rig_a36875e9.py` and `face_f2520031.py`; the conventional nested `vera_bishop/...` package layout is not present as a normal directory tree in the archive. A rehydration step is needed. It must use the manifest and package/tree docs rather than blindly strip hashes or rename files.

The persona README also makes several important claims and limitations:

- It describes a deterministic perception/cognition/memory/action tick and a Godot avatar bridge.
- It describes 39 rig bone rotations plus seven facial channels, with 17 FACS action units in the face module.
- It says the Godot 4.3 project was run headlessly against the agent loop and that motion/bridge checks passed in the author's workspace.
- It explicitly says **no rendered frame was visually verified** in that workspace; materials, lighting, shadows and cloth intersections were not visually checked.
- It documents approximate facial behavior, absent eyelid geometry, limited finger articulation, no IK and no cloth simulation.
- It explicitly says the persona tree itself is standard-library-only, has no LLM, has no code-execution sandbox, and returns unavailable for its language/route features rather than pretending those capabilities exist.

The uploaded ZIP does **not** contain the Godot project files or model assets referenced in the persona README: there are no `.gd`, `.tscn`, `.glb`, `.gltf`, `.blend` or `.godot` project files in the archive. The README is evidence of a described/previously exercised upstream workspace, not delivery of those renderable assets in this ZIP.

`QazRpgCharacterSculptAndRigEngine.kt` supplies a 39-bone canonical rig schema, joint limits, pose data and a forward-kinematics solver. It is rig/pose logic—not proof of a skinned mesh, face mesh, renderer, materials or photorealistic avatar.

**Required change:** recover the actual persona source tree and actual Godot project/model assets as versioned source inputs. Preserve their source hashes, run their import/test tools, and then verify a real rendered frame on Android, Windows and Linux. Treat visual quality as unverified until there is a capture from the real renderer.

## 1.7 Build metadata drift that must be fixed first

The supplied archive has conflicting version values:

- `app/build.gradle.kts` declares `versionCode = 27` and `versionName = "27.0"`.
- `config/qaz-version.properties` declares Android version code/name 26 / 26.0 and a minimum observed version code of 26.
- The root `README.md` describes version code 24 / version 24.0.
- `docs/MASTER_PLAN.md` also describes version code 24.

This is a P0 release-integrity issue. Before producing a new installer, decide which version source is canonical and have Gradle, configuration, README, release manifest, migration docs and CI all derive from or verify it. Do not silently pick one value or lower an already-published Android version code.

The root README also records important product constraints worth retaining: no Termux/tmux dependency, no root/su requirement, offline-first core features, optional networking only for user-authorized features/loopback/model download, and the Galaxy A53 5G as the named physical acceptance device. Physical device gates must remain `NOT TESTED` until actually executed.

---

# 2. Product architecture

## 2.1 Proposed logical architecture

```mermaid
flowchart TB
  UX[Shared Compose UI and Design System]
  APP[Application Coordinators / State / Event Contracts]
  DOMAIN[Shared Domain: Projects, Sessions, Persona, Models, Avatar]
  DATA[Portable Persistence and Workspace Format]
  TERM[Terminal Service API]
  PY[Python Runtime API]
  AI[Inference and Model Provider API]
  PERSONA[Persona Runtime API]
  AV[Avatar State and Renderer API]
  PLUG[Plugin and Connector API]

  AND[Android Host]
  WIN[Windows 11 Host]
  LNX[Linux Host]
  APT[Android Process / PTY / Storage / Chaquopy]
  WPT[ConPTY / Win32 / Desktop CPython]
  LPT[POSIX PTY / XDG / Desktop CPython]

  UX --> APP --> DOMAIN
  APP --> DATA
  APP --> TERM
  APP --> PY
  APP --> AI
  APP --> PERSONA
  APP --> AV
  APP --> PLUG
  AND --> APT
  WIN --> WPT
  LNX --> LPT
  APP --> AND
  APP --> WIN
  APP --> LNX
```

The diagram is a target, not a claim that these modules already exist.

## 2.2 Recommended source layout

Use a gradual KMP extraction. Do not move all 337 Kotlin files in one change.

```text
QAZ-GEMSTONE/
├── app-android/                    # existing Android application host (preserve identity)
├── desktop-app/                    # Compose Multiplatform JVM host (Windows + Linux)
├── shared/
│   ├── contracts/                  # pure contracts; grow from QazPlatformNeutralContracts
│   ├── domain/                     # platform-neutral entities and rules
│   ├── application/                # coordinators, use-cases, state machines
│   ├── serialization/              # versioned JSON / portable schemas
│   ├── design-system/              # shared Compose components/tokens
│   └── features/
│       ├── terminal-ui/
│       ├── python-workbench/
│       ├── persona-studio/
│       ├── avatar-studio/
│       ├── model-foundry/
│       ├── project-explorer/
│       └── diagnostics/
├── platform/
│   ├── android/                    # SAF, Android lifecycle, Chaquopy, Android PTY, Keystore
│   ├── desktop-jvm/                # common desktop adapters and JVM process supervision
│   ├── windows/                    # ConPTY, Windows paths, DPAPI, installer integration
│   └── linux/                      # POSIX PTY, XDG, secret-service integration, packages
├── runtimes/
│   ├── python/                     # pinned Python version and compatibility manifests
│   ├── llama/                      # pinned llama.cpp build recipes and binaries per target
│   ├── ml/                         # LiteRT / ONNX / TensorFlow capability adapters
│   └── avatar/                     # Godot and/or Filament renderer implementations
├── native/
│   ├── pty/android/
│   ├── pty/linux/
│   ├── pty/windows/
│   └── inference/                  # only the native backends actually built for each target
├── persona/
│   └── vera_bishop/                # restored canonical Python package tree
├── assets/
│   ├── avatar/                     # licensed source model and optimized LOD variants
│   ├── sprites/                    # pixel/atlas fallback
│   ├── themes/
│   └── icons/
├── packaging/
│   ├── android/
│   ├── windows/
│   └── linux/
├── tools/
├── docs/
└── .github/workflows/
```

The exact Gradle module names may change during the migration, but the separation must remain.

## 2.3 KMP extraction rules

1. Begin with `QazPlatformNeutralContracts.kt` and other pure data/domain packages.
2. Make `shared/contracts` compile without `android.*`, `androidx.*`, `Context`, `Activity`, `DocumentFile`, Compose platform APIs or Android-only JSON/SQLite classes.
3. Use Kotlin interfaces plus dependency injection for runtime services. Use `expect`/`actual` only for small platform primitives that genuinely benefit from that mechanism.
4. Keep Android APIs and lifecycle code in `androidMain` or the Android host.
5. Put Windows/Linux process, path, clipboard, windowing and key-store adapters in desktop-specific code.
6. Share Compose components only after their dependencies have been checked for Android + desktop compatibility.
7. Keep Room as the Android persistence adapter initially. Add a desktop SQLite adapter and keep schema/migrations portable. Consider a multiplatform database only after a data-layer proof; do not rewrite persistence unnecessarily.
8. Add a build target for the desktop host early, before moving feature logic, so platform boundaries are compile-tested rather than merely described.

Compose Multiplatform's official compatibility documentation lists stable Android and desktop support. Its 1.13.0 platform table lists Windows 10+ (x86-64 and ARM64) and Ubuntu 20.04+ (x86-64 and ARM64), along with Android. QAZ should initially test a narrower, maintained Linux baseline such as Ubuntu 22.04/24.04 rather than claim every distribution is supported.

## 2.4 Platform adapter contracts

Create typed contracts and concrete adapters for the following services:

| Shared contract | Android adapter | Windows adapter | Linux adapter |
|---|---|---|---|
| `TerminalProcessProvider` | Android process/PTY; `/system/bin/sh` fallback clearly marked | ConPTY + PowerShell 7, CMD optional | POSIX PTY + discovered Bash/Zsh/Fish/SH |
| `WorkspaceFileSystem` | App-private files + Storage Access Framework | Win32/JVM filesystem; Known Folders | POSIX filesystem; XDG directories |
| `PythonRuntimeProvider` | Chaquopy CPython | Managed/native CPython 3.12 environment | Managed/native CPython 3.12 environment |
| `SecretStore` | Android Keystore | DPAPI/Credential Manager-backed protected store | Secret Service/libsecret where available, encrypted fallback |
| `ModelRuntimeProvider` | llama.cpp, LiteRT, ONNX where verified | llama.cpp, ONNX Runtime, desktop ML packages | llama.cpp, ONNX Runtime, desktop ML packages |
| `AvatarRendererProvider` | Godot embedded proof or Filament | Godot host/embedded proof or Filament | Godot host/embedded proof or Filament |
| `SystemCapabilityProbe` | Android SDK/ABI/RAM/GPU/thermal | OS build/CPU/GPU/driver/RAM | distro/kernel/CPU/GPU/driver/RAM |
| `NotificationProvider` | Android notification APIs with permission | Windows notification platform | Desktop portal/notification daemon |
| `ClipboardProvider` | Android clipboard | Windows clipboard | Wayland/X11 clipboard adapter |

All adapters must return structured capability and failure information. Avoid a single boolean called `supported` when availability depends on runtime versions, ABIs, drivers or OS permissions.

---

# 3. Supported platforms and release targets

## 3.1 Launch platform matrix

| Platform | Initial supported target | Architecture plan | Shell | Installer/artifact | Initial maturity goal |
|---|---|---|---|---|---|
| Android phone/tablet | Existing `minSdk 26` baseline | ARM64 device build; x86-64 emulator build; test 32-bit only if kept intentionally | Android shell + verified native PTY | APK for testing, AAB for Play distribution | Preserve current release, then verify on physical Galaxy A53 5G and at least one newer device |
| Windows 11 | Windows 11 x64 | x64 first; ARM64 separate build and separate acceptance row | PowerShell 7 default, CMD compatibility; WSL2 optional | MSI first; MSIX/Store package later | Actual installed desktop build, live ConPTY, native filesystem and Python tests |
| Linux desktop | Ubuntu 22.04/24.04 LTS first; Debian baseline only after CI validation | x86-64 first; ARM64 separate | Bash preferred, then Zsh/Fish/SH discovery | DEB first; AppImage/Flatpak/RPM after tested | Actual installed desktop build, live POSIX PTY, XDG paths and Python tests |

Do not market Ubuntu support as universal Linux support. Publish a distribution/architecture table and test each package. The application may run on additional distributions, but label them experimental until tested.

## 3.2 Later targets (not blockers for launch)

- **macOS:** Compose Multiplatform supports macOS, but a dedicated native backend, signing/notarization, keychain integration and hardware testing are still required. Add after Windows/Linux are stable.
- **ChromeOS/DeX:** Continue improving the Android tablet/desktop-windowing experience. It is not a substitute for the native Linux desktop application.
- **Web/PWA companion:** A companion for workspace viewing, notes, settings and authenticated remote-session control. Browser sandboxing means no direct arbitrary shell or unrestricted local filesystem. It must not claim full terminal parity without a paired local host service.
- **Remote QAZ host:** A paired desktop can provide compute/model/Python services to an Android client. This is an explicit remote mode, not a hidden dependency.

## 3.3 Package strategy

- Android: retain the current immutable application ID and signing continuity. Verify all upgrades against existing user data before release.
- Windows: build a signed MSI installer first. Add MSIX only when package identity, auto-update and signing policy are defined. Provide a portable ZIP build for testing only if it is clearly labelled.
- Linux: build a DEB for the tested Ubuntu/Debian baseline first. Consider Flatpak for sandboxed distribution and AppImage for portability only after runtime dependencies, file access and graphics drivers are tested. RPM is a later distro-specific package, not a checkbox.
- Every installer needs a clean install, upgrade install, uninstall, data-preservation and rollback test.
- Installer files must contain no model weights by default. Models and large avatar content are optional downloads/imports with licenses and hashes.

---

# 4. Terminal workbench: real host processes, not command theatre

## 4.1 Terminal architecture

Separate four layers:

1. **Terminal UI/renderer:** ANSI/VT escape parsing, rendering, text selection, scrollback, cursor, color themes and mouse interaction.
2. **Session manager:** tab/split lifecycle, session metadata, resize events, input routing, transcript export and state restore.
3. **PTY/process adapter:** create process, create PTY, connect streams, resize terminal, send signals/control events, wait for exit and clean up children.
4. **Command integration:** QAZ built-ins, host shell dispatch, Python launch, project tasks and safety prompts.

A shell process connected to stdin/stdout pipes is not automatically a PTY. The status panel must identify `PTY`, `PIPE SHELL` or `BUILT-IN SAFE MODE` as separate modes.

## 4.2 Native process adapters

**Android**
- Build the existing C++ PTY target via the NDK for ARM64 and x86-64 emulator as appropriate.
- Verify `libqazpty.so` is packaged in the APK/AAB for the selected ABI.
- Preserve `/system/bin/sh` as a fallback, but label it as fallback and test what interactive behavior is unavailable.
- Optional Android PRoot rootfs mode may provide a rootless userland, but it must not require Termux, tmux, `su`, Magisk or root.

**Linux**
- Implement a native POSIX PTY using `openpty`/`forkpty` or a well-maintained library, `termios`, `TIOCSWINSZ`, `SIGWINCH`, child-process supervision and correct file-descriptor cleanup.
- Discover shell executables rather than hard-code `/bin/bash`.
- Honor `$SHELL` only after verifying the executable; fall back to `/bin/sh` or an explicit safe built-in mode.
- Test Wayland and X11 environments for window/clipboard behavior, but do not couple PTY creation to an X server.

**Windows 11**
- Implement ConPTY using `CreatePseudoConsole`, input/output pipes, console resize, process attribute lists and handle cleanup.
- Default to PowerShell 7 if installed, with Windows PowerShell 5.1 and `cmd.exe` as selectable compatibility shells.
- Use the Win32 process/console API; do not reuse Linux `forkpty` code.
- WSL2 is an optional user-installed Linux environment integration. QAZ's native Windows terminal must work without WSL2.

## 4.3 Terminal feature requirements

| Feature | Required behavior |
|---|---|
| Multiple tabs | Independent processes, cwd, exit code, history and state per tab |
| Split panes | Horizontal and vertical splits; resize without losing sessions |
| Session lifecycle | New, close, restart, detach/reattach when safe, restore metadata on launch |
| VT/ANSI | SGR colors, truecolor, cursor movement, alternate screen, erase modes, scroll regions, Unicode and wide characters |
| Input | UTF-8, paste, bracketed paste, control characters, Home/End/arrows, function keys |
| Scrollback | Bounded memory, configurable history, search, copy and export |
| Mouse | Text selection; optional mouse reporting for full-screen terminal apps |
| Completion | Shell-native completion where available; QAZ command completion and history |
| Environment | Explicit environment variables, working directory, PATH preview and per-project environment |
| Process safety | Kill/terminate/interrupt, process tree cleanup, no orphaned child processes |
| Resize | PTY window-size propagation and SIGWINCH/ConPTY resize |
| Themes | Per-terminal profile, font, cursor style, opacity, palette and contrast |
| Commands | QAZ built-ins clearly namespaced; host commands dispatched only to compatible shells |
| Session persistence | Persist metadata and optional transcripts, never pretend a dead process can be resumed |
| Diagnostics | Live PTY state, process PID, shell path, runtime mode, exit code and last error |

Continue evolving the existing tab, split, ANSI, Vim and `QazTerminalMuxSessionEngine` work. Do not replace a working terminal UI just to install a new renderer. Evaluate a terminal library only if it materially improves Unicode/VT correctness and can be embedded on all three hosts.

## 4.4 Programmer/hacker keyboard

Create a dedicated `QazProgrammerKeyboard` component with a real keymap model—not a row of decorative shortcut chips.

**Layouts**
- Full QWERTY mode.
- Compact one-hand mode.
- Programmer-symbol mode.
- Navigation/function mode.
- Floating/resizable mode on tablets and foldables.
- Accessibility mode with larger keys and stronger contrast.

**Key groups**
- Standard QWERTY characters, numbers and punctuation.
- ESC, TAB, CTRL, ALT, SHIFT, FN, CAPS, BACKSPACE, ENTER and SPACE.
- Arrows, HOME, END, PAGE UP/DOWN, INSERT, DELETE.
- F1–F12.
- Brackets, braces, parentheses, slash, backslash, pipe, ampersand, semicolon, quote, backtick, tilde and other common programming characters.
- Configurable macros and command snippets.

**Behavior**
- Sticky modifiers with visible state and automatic release rules.
- Long-press alternatives and key-repeat controls.
- Multi-key chords, e.g. CTRL+C, CTRL+D, CTRL+Z, CTRL+L, ALT+arrows.
- Haptics optional and disabled when unsupported or user-disabled.
- Keyboard dock can coexist with terminal input and adjust to IME insets.
- Physical keyboard is first-class on desktop; the virtual keyboard remains an optional accessibility/touch tool.
- Persist layout settings per platform and user profile.

Acceptance test: a user can complete a basic terminal/Python workflow on a phone without a physical keyboard, including indentation, brackets, quotes, escape, tab completion, arrow-history navigation and interrupt.

---

# 5. Real Python platform and package ecosystem

## 5.1 Stop treating the subset engine as CPython

Retain `PythonContainerEngine.kt` only as a separately labelled restricted evaluator if it still has value. Normal coding should use real CPython. UI should show:

- **CPython 3.12 — Native/Embedded** when the actual runtime is initialized.
- **QAZ Safe Script Subset** when the restricted Kotlin evaluator is selected.
- **Unavailable** when the required runtime is missing.

Never silently execute a script in the subset engine after a CPython import or package failure.

## 5.2 Python version decision: 3.12 first

Use **Python 3.12** as the first cross-platform baseline. This is a compatibility decision, not a claim that 3.12 is the newest Python.

- Chaquopy 17.2 currently lists Python 3.10–3.15 and supports Android Gradle Plugin 7.3–9.5 with minimum Android API 24. The project's Android minSdk 26 is above that minimum, and the configured AGP 9.1.1 is inside the documented range.
- TensorFlow's current pip installation page lists Python 3.9–3.12. That makes 3.12 a safer initial intersection for Android packaging and desktop TensorFlow tests than choosing 3.13 solely because it is newer.
- Re-evaluate this baseline only through a tested dependency matrix. Do not upgrade Python minor versions just because they are available.

## 5.3 Per-platform Python runtime

| Target | Runtime approach | Package installation strategy |
|---|---|---|
| Android | Chaquopy embedded CPython 3.12 | Build-time pinned packages from Android-compatible wheels; optional in-app package catalog only for curated, signature/hash-verified Android wheels or app updates. |
| Windows 11 | Managed/native CPython 3.12, isolated per-project venv | Desktop package manager using a locked resolver; `uv` may be evaluated as the fast environment/package manager. |
| Linux | Managed/native CPython 3.12, isolated per-project venv | Desktop package manager using a locked resolver; respect distro Python externally-managed-environment policy and use project venvs. |

Do not use Chaquopy on Windows/Linux. Do not use the Windows embedded Python ZIP as if it were a complete pip-ready user installation: Python's Windows documentation says that distribution is intended for embedding and does not include pip or documentation. For QAZ desktop, use a controlled full runtime/venv or a supported managed distribution.

## 5.4 Package support tiers

The app should show a real compatibility table generated from build/test evidence.

| Package family | Android | Windows 11 | Linux |
|---|---|---|---|
| `numpy` | Target supported if pinned Android wheel passes ABI/device tests | Standard CPython wheel | Standard CPython wheel |
| `scipy` | Android wheel/build must be verified for Python/ABI | Standard CPython wheels where supported | Standard CPython wheels where supported |
| `pandas` | Verify wheel and transitive native dependencies | Standard CPython wheels | Standard CPython wheels |
| `Pillow` | Verify Android wheel | Standard CPython wheels | Standard CPython wheels |
| `matplotlib` | Validate backend/rendering and wheel size; consider noninteractive plotting first | Supported with desktop GUI/backend choices | Supported with desktop GUI/backend choices |
| `sympy` | Pure Python package path is a strong candidate; verify | Supported | Supported |
| `scikit-learn` | Native dependency and wheel constraints; likely a later mobile tier | Supported where wheels match | Supported where wheels match |
| `tensorflow` | Do not promise full `pip install tensorflow`; use LiteRT for supported on-device inference | Native Windows CPU and WSL2 GPU distinctions apply; verify exact package/version | Native TensorFlow CPU/GPU according to official supported environment matrix |
| `torch` | Do not promise full desktop PyTorch training runtime; evaluate ExecuTorch/ONNX or model-specific inference | Native desktop builds, accelerator-dependent | Native desktop builds, accelerator-dependent |
| `onnxruntime` | Android package/runtime if ABI and provider are verified | Desktop CPU plus supported GPU/DirectML providers | Desktop CPU plus supported GPU providers |
| `jupyter` | QAZ notebook cell UI first; avoid requiring a heavy Jupyter server on phone | Full optional Jupyter kernel/server | Full optional Jupyter kernel/server |

The user-facing package screen must distinguish these states:

- `SUPPORTED` — a package/version/ABI build is present and tests pass.
- `AVAILABLE_FROM_INDEX` — a compatible wheel is visible, but not installed.
- `BUILD_REQUIRED` — source build needed; no promise until build pipeline exists.
- `INCOMPATIBLE_ABI` — wheel does not match OS/Python/architecture.
- `NOT_SUPPORTED_ON_DEVICE` — package requires resources or runtime unavailable on that device.
- `INFERENCE_ADAPTER_ONLY` — model inference exists through LiteRT/ONNX/etc., but the matching Python framework is not installed.

## 5.5 TensorFlow requirements—be precise

- On Android, use Google's LiteRT Android runtime for supported model inference. LiteRT's `CompiledModel` API provides CPU/GPU/NPU-oriented acceleration paths where hardware/runtime permits. This does not provide the full desktop `tensorflow` Python API or a general TensorFlow training stack.
- On Linux, package TensorFlow through the desktop CPython environment and verify the official OS/Python/CUDA requirements.
- On Windows 11, document the important distinction in TensorFlow's current install guide: modern TensorFlow GPU use is directed to WSL2; native Windows GPU support ended after TensorFlow 2.10. Native CPU package support has its own distribution caveats. Do not advertise “Windows TensorFlow GPU” without testing the user's selected driver/toolchain path.
- Use ONNX Runtime as a cross-platform model format option with execution providers selected by platform. Its provider matrix includes CPU, CUDA, DirectML, Android NNAPI/XNNPACK and other hardware-specific options; availability still depends on the exact binary and device.

## 5.6 Python workbench features

- Persistent REPL with restart and kernel status.
- Run file, selection, cell and project test commands.
- `pyproject.toml` and lockfile support.
- Create/delete/list isolated environments; avoid modifying system Python.
- `pip`/resolver logs, dependency tree and conflict explanation.
- Import inspector and module path view.
- Python tracebacks linked to file/line.
- `pytest`/`unittest` test explorer.
- Formatter/linter integration (Ruff first; additional tools optional).
- Type checking (Pyright or basedpyright as desktop optional; lighter checks on Android).
- Language Server Protocol (LSP) adapter and code navigation.
- Debug Adapter Protocol (DAP) integration where a supported debugger is present.
- Notebook import/export for `.ipynb`; QAZ notebook state with cell execution, outputs, tables and plots.
- Optional DataFrame and NumPy inspectors.
- Plot viewer with image export.
- Package compatibility doctor: Python version, ABI, wheel tags, shared-library dependencies and runtime provider.

## 5.7 Safe execution model

A terminal and a Python interpreter are powerful by design. QAZ must distinguish:

1. App-owned trusted modules.
2. User scripts run in the user's own workspace.
3. Third-party packages installed into a project environment.
4. Untrusted imported scripts or plugins.

Android app sandboxing is not the same as desktop process isolation. On Windows/Linux, user code launched as the logged-in user may access files and processes available to that user unless an OS sandbox is added. Provide a restricted run mode with explicit limits where possible, and label it honestly. Do not call the existing four logical QAZ tiers OS-level virtual machines, containers or security boundaries.

---

# 6. Vera Bishop and QAZ persona integration

## 6.1 One canonical Python package, no duplicate persona brain

Restore the package described by the persona manifest into a normal importable source tree:

```text
persona/
└── vera_bishop/
    ├── root/
    ├── bark/
    ├── trunk/
    ├── branches/
    │   ├── perception/
    │   ├── cognition/
    │   ├── memory/
    │   ├── affect/
    │   ├── learning/
    │   ├── expression/
    │   └── action/
    ├── sandbox/
    ├── limbs/
    ├── leaves/
    ├── tools/
    └── tests/
```

Use the existing manifest mapping as the authoritative list of modules. Build a deterministic rehydration tool which:

- Maps each hashed asset file to the manifest-declared dotted module path.
- Restores package `__init__.py` files and package directories.
- Verifies every manifest node imports.
- Compares file hashes with the supplied source assets.
- Reports missing, duplicate, ambiguous and unreferenced files.
- Preserves versioned source history instead of overwriting older snapshots.
- Does not edit the original asset archive in place.

Do not infer module identity only from filename prefixes. Make the manifest the source of truth.

## 6.2 Keep persona logic and LLM separate

The Vera repository README describes a deterministic tick-based persona and says it contains no LLM. It explicitly reports some routes as unavailable rather than inventing responses. Preserve that honesty.

Use this flow:

```text
User / World / UI Event
        ↓
Persona input contract
        ↓
Vera cognition + memory + affect + intent
        ↓
Typed response/intent request
        ↓
Optional LLM provider (local llama.cpp or opt-in Gemini)
        ↓
Policy / provenance / tool-approval check
        ↓
Vera expression + avatar state + UI response
```

The LLM may generate language, explanations or proposed actions, but it must not silently rewrite the persona's identity, memory invariants, safety rules or accepted intent. A model-generated response is not an observation or a verified memory until the persona layer explicitly accepts it under its own provenance rules.

Keep QAZ and Vera as distinct persona identities with distinct memory scopes, as the existing app intends. Use typed persona IDs and separate stores; no accidental shared memory.

## 6.3 Kotlin/Python bridge

Define a small, versioned JSON or typed-message boundary. It should include:

- `persona_id`, `persona_version`, `contract_version`, `session_id`.
- `event_id`, event type, timestamp and provenance.
- User input or model output with source labels.
- Current affect/expression summary.
- Accepted intent and tool-approval state.
- Memory writes as separate proposed/accepted records.
- Avatar body frame, bone rotations and facial channels.
- Structured errors and latency information.

The bridge must support request/reply, event streaming and cancellation. It must not expose Android `Context`, Compose state, Win32 objects or Linux file descriptors to Python.

## 6.4 Persona acceptance suite

- All modules in the manifest import on CPython 3.12 desktop.
- The same deterministic test vectors pass on Android Chaquopy where supported.
- The full available unittest suite is run from the restored package tree; the README's stated test count is treated as a claim to reproduce, not as a current verified result.
- Memory store restore, append-only/provenance policy and crash recovery tests pass.
- LLM disconnected mode still runs the deterministic persona loop.
- LLM provider failures do not corrupt persona state.
- QAZ and Vera memories remain isolated.
- Tool calls requiring permission cannot execute without an explicit approval event.

---

# 7. Avatar and graphics remaster

## 7.1 Use the existing avatar work before replacing it

There are three layers already present in the materials:

1. Kotlin's `QazRpgCharacterSculptAndRigEngine.kt`, with a 39-bone schema, joint ranges, pose data and a forward-kinematics solver.
2. The Vera Python package documentation, describing 39 bone rotations plus seven face channels, FACS-derived expression, and a Godot bridge.
3. The current Android companion portrait/atlas presentation.

These are useful inputs, but they are not interchangeable. A bone schema is not a skinned mesh; a headless Godot bridge test is not a rendered screenshot; a static portrait is not a live avatar.

## 7.2 Restore the missing renderer assets

Before writing more avatar code, recover and add to versioned source:

- The actual `limbs/godot_project` project folder.
- `vera_avatar.gd` and the bridge scripts.
- The referenced `.glb` character asset and required textures/material resources.
- Export presets for Android, Windows and Linux.
- The exact Godot version used by the source project.
- Test fixtures and the existing rig/scene verification scripts.

The current archive contains README/tests describing these pieces but does not contain the referenced Godot scene/model assets. Do not invent or regenerate them without retaining a clear asset provenance record.

## 7.3 Renderer decision gate: Godot first, Filament comparison second

The persona repository already describes a Godot runtime bridge. Godot's official documentation says its Android engine library can be embedded inside an existing Android application, and its current documentation describes glTF 2.0 as the recommended 3D scene import format. It also supports exported projects on Windows, Linux and Android.

Therefore:

**Prototype A — Godot host**
- Rehydrate the existing project and verify import on a pinned stable Godot release.
- Render a real character frame, not only run headless tests.
- Test embedded Godot Android library lifecycle and Compose hosting.
- Test desktop host integration on Windows/Linux. A separate renderer window connected by authenticated local IPC is an acceptable first milestone if embedded desktop rendering is too invasive.
- Measure memory, startup, APK/installer size, frame pacing and orientation/window resize behavior.

**Prototype B — Filament embedded renderer**
- Load a licensed glTF character with skinning and facial morph channels.
- Embed its rendering surface in Compose on Android and desktop.
- Verify the same avatar-state contract maps to the Filament model.
- Measure integration complexity and memory against Godot.

**Decision rule:** select one primary production renderer after a real on-device and desktop comparison. Do not permanently ship two heavy rendering engines unless a measured use case justifies the extra package size and maintenance.

Godot's Android embedding docs warn that only one engine instance is supported per Android process and that certain automatic resize/orientation events can cause crashes if host lifecycle/configuration handling is not planned. This must be a specific integration test, not ignored.

## 7.4 Character-authoring pipeline and target visual quality

Use Unreal Engine/MetaHuman-quality references as a **desktop authoring target**, not as an assumption that the UE5 runtime should be embedded into the Android app.

Recommended source-to-runtime pipeline:

```text
Character concept / approved reference
        ↓
Desktop authoring (Unreal / MetaHuman where licensed, Blender, sculpting tools)
        ↓
Clean topology, UVs, normals, rig and facial controls
        ↓
Export source asset (prefer glTF 2.0/GLB for portable delivery)
        ↓
Asset validation + skeleton/face mapping + license/provenance check
        ↓
LOD generation + texture/mesh optimization + platform material variants
        ↓
Godot or Filament renderer adapter
        ↓
Android / Windows / Linux runtime profiles
```

The art target should explicitly describe:

- Physically based skin material with albedo, roughness, normal and subsurface/scattering approximation appropriate to the renderer.
- Realistic eyes with cornea/iris depth, wetline, tear duct and controlled catchlights.
- Hair geometry or optimized hair cards with layered strand breakup and shadow behavior appropriate to the platform.
- Fabric/leather/metal materials with different roughness and normal response; no single glossy shader for all surfaces.
- Facial topology suitable for expression deformation, with actual eyelid geometry and mouth/jaw/tongue geometry where required.
- Key/fill/rim lighting, environment lighting, tone mapping and stable shadow settings.
- Camera framing, focal length and exposure settings that remain consistent between test captures.
- Correct skinning weights, bind pose, normal/tangent data, UVs and coordinate-system conversion.
- LODs for body/head/hair/clothing, texture mipmaps and GPU-memory budgets.

A MetaHuman-like visual target does not mean the same geometry, facial rig and texture resolution will fit the Galaxy A53. Use a high-quality desktop source asset, then produce optimized lower-cost variants.

## 7.5 Rig and face contract

Define a versioned `AvatarRigContract` containing:

- Canonical skeleton bone names and parent relationships.
- Explicit bone alias mapping from the Kotlin 39-bone rig to the Python/Godot skeleton.
- Coordinate handedness and up-axis conversion (the persona README documents a Z-up/Y-up mapping).
- Bind pose and inverse-bind matrices.
- Per-joint motion limits and clamp behavior.
- Facial channel names and semantics.
- Expression blend weights and neutral values.
- Jaw, eye, brow, lip and blink behavior.
- Viseme map for speech/lip-sync.
- Asset version, renderer version and contract version.

The persona README documents 17 FACS action units and seven facial channels. The current model's missing eyelid geometry and limited finger articulation are explicitly documented. Fix these at the actual asset/rig level; do not hide them with larger animation values.

## 7.6 Avatar modes

| Mode | Target | Features |
|---|---|---|
| Pixel companion | Older Android and low-power mode | Sprite atlas, palette swaps, idle/listening/thinking/speaking states, simple expression animation |
| 2.5D portrait | Mid-tier mobile | Layered portrait, head/eye shifts, blink sprites, mouth frames and parallax |
| Mobile 3D | Supported Android device | Optimized skinned mesh, PBR materials, LODs, expressions, gaze, lip-sync and capped frame rate |
| Desktop 3D | Windows/Linux | Higher-resolution textures, more geometry, improved shadows, facial detail and optional cinematic lighting |

Every mode consumes the same renderer-neutral state stream. The persona must not need to know whether it is speaking to a pixel sprite, 2.5D portrait or 3D renderer.

## 7.7 Avatar animation and interaction roadmap

- Idle breathing and subtle posture shifts.
- Gaze targets and smooth eye/head movement.
- Deterministic blink with real eyelid mesh where available.
- Listening, thinking, waiting, speaking, explaining, celebrating and error states.
- Facial expression blending with limits and smooth transitions.
- Viseme-driven lip synchronization from TTS output.
- Gesture/pose library mapped to the existing rig.
- Foot/hand IK and foot planting when the chosen renderer and asset support it.
- Cloth/hair secondary motion only after the basic frame rate and thermal envelope are stable.
- Renderer can pause or reduce frame rate when hidden/backgrounded.
- Screenshot capture from the real renderer as a visual acceptance artifact.

## 7.8 Niagara-like visual effects

Create an optional QAZ VFX layer with:

- Particle systems for ambient dust, energy motes, magical/technological glows and small impact pulses.
- Procedural shader effects for holographic scan, signal interference, data ribbons and glitch transitions.
- Controlled bloom, chromatic aberration and screen-space effects.
- Effect quality presets (Off/Low/Balanced/High) and a global motion-reduction setting.

Do not let persistent bloom, scanlines, glitch or transparent overlays reduce text readability or make UI controls difficult to see. VFX are optional and budgeted separately from avatar rendering.

---

# 8. AI and local model platform

## 8.1 Preserve the offline-first model path

Keep the existing GGUF catalog, local model inspection, integrity checks, model installation and llama.cpp integration approach. Improve the model registry so each entry stores:

- Model ID, title, publisher and license.
- Repository/source URL only when user-authorized.
- Pinned revision/commit and verified file SHA-256.
- Model format, quantization, context size and expected disk size.
- Supported OS/ABI and provider.
- CPU/GPU/NPU requirements.
- Minimum RAM recommendation and runtime memory estimate.
- Prompt template/chat format and tokenizer metadata.
- Whether tool calling, vision, audio or embeddings are supported.

Never list an upstream model as install-ready when its revision/hash is unresolved. Downloaded content must be integrity-checked before it is activated.

## 8.2 Native LLM backends

Use llama.cpp as the first common GGUF runtime, with distinct native builds and tests for:

- Android ARM64.
- Windows x64 and, separately, Windows ARM64.
- Linux x86-64 and, separately, Linux ARM64.

Keep CPU as the universal fallback. Add optional Vulkan, CUDA, OpenCL/other hardware providers only where the exact binary, driver and target device are tested. Do not infer that a GPU exists just because a platform supports a provider.

The current llama.cpp release matrix lists Android ARM64, Windows x64/ARM64 and Linux x64/ARM64 builds, including CPU and selected accelerator variants. Build from a pinned upstream commit and keep the source/notice/SBOM record with each shipped native library.

## 8.3 Specialist model runtimes

- Android: LiteRT for supported `.tflite` inference, ONNX Runtime where an Android package/provider is available and tested.
- Windows: ONNX Runtime CPU and supported providers such as DirectML/CUDA where compatible; TensorFlow/PyTorch as normal desktop Python packages with version and accelerator checks.
- Linux: ONNX Runtime CPU/GPU providers and native desktop framework packages.
- Maintain a `ModelRuntimeProvider` interface with explicit model format and task support. Never treat every model format as interchangeable.

## 8.4 Model Foundry and runtime UX

- Separate catalog, download, hash verification, installation, indexing, loading, ready, generating, unloading and deletion states.
- Show model size, estimated RAM/VRAM, context, provider, backend and estimated load requirements.
- Support cancel/resume where the download system allows it.
- Provide a “small model/mobile” preset and a “desktop/high capability” preset, but never install large models without clear user choice.
- Model import supports user-selected local files with read-only validation before copying.
- Provide quantization explanation without recommending a particular model as universally best.
- A benchmark screen must report actual measurements and hardware; synthetic projections must be labelled estimates.

## 8.5 AI safety and tool approval

- Local AI remains usable without login or network.
- Gemini/cloud providers are optional and clearly labelled.
- API keys are stored in the platform secret store, never committed or embedded in APK/installer assets.
- Commands suggested by the model are proposals. The user sees target shell, working directory and command text before execution unless an explicitly configured trusted automation permits it.
- File writes, network requests, installs and tool execution have separate approval scopes.
- AI-generated summaries are not automatically written into persona memory as verified facts.
- Maintain model provenance, prompt template versions and optional redacted diagnostics.

---

# 9. UI/UX remaster: “QAZ Neural Cyberdeck”

## 9.1 Visual system

Visual direction: a professional, high-end cyberdeck rather than a neon-heavy game menu.

- Graphite/near-black foundation, restrained cyan/violet/magenta signal accents, and amber/coral/green only for meaningful status.
- Layered glass surfaces used sparingly; blur and translucency must not reduce legibility.
- Clear hierarchy between navigation, workbench content, terminal output and telemetry.
- Monospace typography for code/terminal; readable proportional typography for settings, prose and documentation.
- Proper spacing, alignment, hit targets, panel resizing and responsive reflow.
- One coherent icon language with preserved QAZ atlas and provenance metadata.
- Subtle transitions tied to actual system state; no idle animations that drain battery or distract from code.

Do not describe a static generated image as an implemented UI. Every button and status panel must be wired to state and actual subsystem outputs.

## 9.2 Workspace layout

**Mobile:** bottom workspace bar, compact navigation, terminal/keyboard priority, optional avatar dock, drawers/sheets that respect IME and safe-area insets.

**Tablet/foldable/DeX:** navigation rail, multi-pane file/project explorer, terminal + editor split, resizable avatar panel and pointer/keyboard support.

**Desktop:** left project/navigation rail, central multi-tab editor/terminal, right inspector/AI/avatar panel, bottom build/test/output panel, command palette and multi-window support.

## 9.3 Core workspaces

1. **Home / Deck:** project launcher, recent work, system status and companion presence.
2. **Terminal Studio:** terminal tabs/splits, profile picker, keyboard map, session manager.
3. **Python Lab:** interpreter selection, environments, packages, REPL, editor, tests and notebooks.
4. **Persona Studio:** package tree, manifest/import status, tick inspector, memory/provenance explorer and model provider selection.
5. **Avatar Lab:** asset import, rig map, expression preview, animation control, renderer quality and screenshot capture.
6. **AI Model Foundry:** local models, runtime providers, integrity status, downloads and benchmarks.
7. **Project Explorer:** portable QAZ projects, files, Git status and workspace tier.
8. **Plugin/Extension Manager:** manifests, permissions, source, signature and compatibility.
9. **Diagnostics / Rescue:** platform capabilities, logs, checksums, backup/restore and support bundle.
10. **Settings:** appearance, input devices, security, offline/network, sync and accessibility.

## 9.4 Modern developer UX features

- Global command palette with fuzzy search.
- Keyboard-first navigation and configurable shortcut profiles.
- Drag/drop files into editor/terminal/project explorer.
- Search across project and documentation.
- Split diff viewer and structured JSON viewer.
- Log viewer with filters and copy/export.
- Build/test task runner with real process output.
- File watcher that handles OS differences and does not duplicate events.
- Editor tabs, breadcrumbs, quick open and symbol search.
- Integrated Git view with branch/status/diff/commit support.
- LSP diagnostics and code navigation.
- Notebook cell execution and data/plot viewers.
- Project templates for Python, Kotlin, C++, persona modules and model adapters.

## 9.5 Accessibility and internationalization

- Screen reader labels and semantics for all controls.
- Full keyboard navigation and focus restoration.
- Minimum touch target sizing on Android.
- Font scaling and display zoom.
- High contrast palette and color-independent status indicators.
- Reduced motion and VFX-off mode.
- Avoid color-only terminal diagnostics.
- Localization-ready strings and date/number formatting.
- Captions/transcripts for spoken avatar output.

---

# 10. Extra capabilities worth adding

These are not required for the first cross-platform release, but they would make QAZ materially more useful. They are deliberately separated from P0 infrastructure so they do not delay the foundations.

## 10.1 QAZ Link — secure phone-to-desktop pairing

A high-value feature is to let the Android device use a more powerful Windows/Linux host without making cloud services mandatory.

- Pair devices with an explicit QR-code exchange.
- Use mutually authenticated, encrypted local network connections.
- Give each pairing a revocable identity and a capability list.
- Allow the phone to request a desktop Python kernel, model inference, file operation or avatar render only when enabled by the user.
- Show whether the result is local or remote.
- Do not expose a public unauthenticated HTTP/PTY port.
- Default to LAN-only and loopback; internet relay is a separate future opt-in feature.
- Include pairing revoke, session expiry, audit log and per-tool approval.

This turns a phone into a practical front-end for the user's more powerful desktop workstation while preserving a usable offline/mobile mode.

## 10.2 Encrypted optional workspace sync

- Keep local storage authoritative when offline.
- Sync portable project metadata, source files, settings and selected persona configuration only when the user enables it.
- Encrypt content end-to-end before upload; keys remain under user control.
- Do not sync API keys, private SSH keys, caches, venvs, model weights or huge avatar binaries by default.
- Use content hashes, immutable object versions and explicit conflict resolution.
- Provide full export/import independent of any cloud provider.
- Support local LAN transfer and removable-storage export as alternatives.

## 10.3 Extension SDK without arbitrary native code loading

Create a signed `.qazplugin` manifest with:

- Plugin ID, version, author, license, source and compatibility range.
- Requested capabilities (`filesystem.read`, `terminal.command`, `model.inference`, etc.).
- Data schema and UI contribution points.
- Resource quotas and optional network domains.
- Signature and package hash.

Preferred extension tiers:

1. Declarative metadata/UI panels.
2. WASM plugins with a defined host API and resource limits.
3. Trusted Python extensions installed into a named environment, with explicit user approval.

Do not load arbitrary `.dex`, `.jar`, `.so`, `.dll` or unsigned executable plugins from workspace storage. Native provider libraries should be part of a signed app update/build, not discovered from random folders.

## 10.4 Remote development connectors

- Optional SSH terminal and SFTP file browsing.
- Remote project access with separate credentials and known-host verification.
- Remote Python kernel/provider selection.
- Optional WSL2 connector for Windows users who want a native Linux toolchain.
- Optional Docker/Podman connector on desktop for users who already run containers.
- Keep these connectors optional and do not make them dependencies of basic QAZ operation.

## 10.5 Jupyter and scientific visualization

- Import and export `.ipynb` notebook files.
- Run notebook cells in the same selected Python environment as the project.
- Display Markdown, tables, images, plots and rich errors.
- Support Matplotlib first; add other plotting libraries after compatibility testing.
- Offer a lightweight mobile notebook experience and full desktop Jupyter integration.
- Preserve cell execution order, outputs and kernel metadata.

## 10.6 Knowledge base and offline documentation

- Index project docs, package docs and user-selected notes locally.
- Use a local search index and optional embeddings provider; no external upload by default.
- Show citations/paths back to the indexed source.
- Keep retrieved text separate from trusted instructions and code execution.
- Provide docs for each runtime and platform with versioned links.

## 10.7 Backup, restore and portable snapshots

- Encrypted backup profile with selected data categories.
- Include database version, app version, schema version and checksum manifest.
- Snapshot before migrations and before large model/package upgrades.
- Restore to a staging area, verify, then atomically activate.
- Provide a rollback route if a new build fails.
- Never silently delete a user's workspace when a migration fails.
- Test backups on a different target device/OS, not only on the originating install.

## 10.8 Voice and presence features

- Optional push-to-talk voice input, never always-on by default.
- OS-native or offline TTS selection.
- Speech transcript preview before execution/recording.
- Avatar speech state and viseme timing tied to actual TTS playback.
- Microphone and camera permission explanations and visible active state.
- No background sensor collection without an explicit feature purpose and consent.

## 10.9 Diagnostics that are useful instead of decorative

A real diagnostics screen should include:

- OS/build/architecture and application version.
- Native library load status per ABI.
- Python path/version/package compatibility.
- PTY backend and child-process state.
- Model runtime/backend/accelerator state.
- Avatar renderer and render quality tier.
- RAM/storage estimates and thermal/power state where available.
- Last update/build manifest and checksums.
- Exportable redacted report.

Avoid displaying fabricated CPU/GPU percentages or invented “hacker telemetry.” Only show measured values and their sampling time.

---

# 11. Storage, data portability and workspace semantics

## 11.1 Preserve logical tiers; correct their physical path mapping

Keep L1–L4 as QAZ logical policy tiers, not virtual machines or OS accounts. Define clear access policy per tier and then map it to platform paths.

A path map should separate:

- Application config.
- Persistent user data/projects.
- Mutable session/state data.
- Disposable caches.
- Model weights and downloaded assets.
- User-selected external folders.

**Important correction:** the current desktop packaging-spec helper maps the Linux L4 Python storage tier beneath `$XDG_CACHE_HOME`. XDG defines `XDG_CACHE_HOME` for non-essential cached data, so it is not the right location for user-authored Python files or durable projects. Move persistent Python/workspace data under QAZ's data/project directory; reserve cache for regenerable artifacts.

Suggested mappings:

| Data class | Android | Windows | Linux |
|---|---|---|---|
| Config | App-private preferences/files | `%APPDATA%/QazGemstone` | `$XDG_CONFIG_HOME/qaz-gemstone` |
| Persistent projects/user files | App-private or SAF-selected workspace | `%USERPROFILE%/QazGemstone` or selected location | `$XDG_DATA_HOME/qaz-gemstone` or selected workspace |
| Runtime state | App-private database/state | `%LOCALAPPDATA%/QazGemstone/state` | `$XDG_STATE_HOME/qaz-gemstone` |
| Cache | App cache dir | `%LOCALAPPDATA%/QazGemstone/cache` | `$XDG_CACHE_HOME/qaz-gemstone` |
| Models | App-selected model directory | User-selected model directory | User-selected model directory |

If users customize base directories, honor those values. Never use an Android `/data/user/0/...` path on a desktop target.

## 11.2 Portable project format

Define a `.qazproj` folder/ZIP contract:

```text
my-project.qazproj/
├── qaz-project.json
├── README.md
├── pyproject.toml
├── requirements.lock             # or tool-specific lockfile
├── src/
├── tests/
├── notebooks/
├── assets/
├── persona/                      # optional package/config reference
├── .qaz/
│   ├── run-config.json
│   ├── task-presets.json
│   └── metadata.json
└── exports/
```

The project manifest should specify schema version, project ID, toolchains, package/runtime requirements, assets and optional capability requirements. It must not embed secrets or machine-specific absolute paths.

## 11.3 Database portability

- Retain the Android Room database during the first transition.
- Define stable schema contracts for projects, sessions, package manifests, model metadata, persona references, plugin metadata and backup history.
- Add a desktop SQLite persistence adapter.
- Use forward-only migrations and validate them with old database fixtures.
- Consider a multiplatform database framework only after testing data fidelity and migration behavior on all targets.

---

# 12. Security, privacy and reliability requirements

## 12.1 Threat boundaries

- Android's app sandbox, Windows user account and Linux user account have different boundaries.
- A QAZ logical tier is not an OS-enforced security boundary.
- A terminal shell runs with the privileges of its host process/user unless an additional sandbox is explicitly installed and used.
- Python scripts have the privileges of their Python process; package installation must be treated as code execution.
- A local loopback server is still a server: bind to `127.0.0.1`/`::1` by default, authenticate local clients where appropriate, reject unexpected origins and avoid exposing open ports to the LAN.

## 12.2 Secrets and identity

- Android Keystore for Android-held secrets.
- Windows DPAPI/credential storage for desktop secrets.
- Linux Secret Service/libsecret if present, with a user-controlled encrypted fallback.
- API keys, private SSH keys and sync keys must not enter Git, APK assets, telemetry or plain-text backup by default.
- Provide a secret inventory and rotate/revoke workflow.

## 12.3 Plugin and package integrity

- Pinned package versions and hashes for app-bundled components.
- Model and avatar file hashes, licenses and provenance.
- Native library and installer signatures.
- SBOM for release artifacts.
- Third-party notice and license audit.
- Quarantine a package whose signature/hash fails.
- Do not execute install hooks before user approval.

## 12.4 Process and error handling

- Supervise child processes and close PTYs, sockets and file handles on shutdown.
- Support cancellation and timeouts.
- Avoid unbounded output/log growth.
- Make crash recovery idempotent.
- Redact secrets and private prompts in diagnostics by default.
- Keep full raw logs local only when user chooses.
- Add a support bundle with explicit inclusion preview.

## 12.5 Privacy by default

- Offline mode is the initial setting.
- Remote connectors, telemetry, speech and cloud LLMs are individually opt-in.
- No background microphone/camera access.
- Make model downloads and remote execution visible.
- Give user controls to clear chat, local memory, logs, cache, model files and sync state separately.

---

# 13. Performance and adaptive quality

## 13.1 Device capability profiles

Detect and record only what is needed to choose a quality/runtime tier:

- OS and architecture.
- CPU features and core count where available.
- RAM budget and current memory pressure.
- GPU vendor, API and driver capabilities.
- Storage available.
- Thermal/power status where available.
- Display size, refresh rate and pixel density.

Do not trust model-reported hardware names alone. Probe runtime availability and run a short benchmark where useful.

## 13.2 Adaptive quality tiers

| Subsystem | Low | Balanced | High |
|---|---|---|---|
| Avatar | Pixel/2.5D, limited motion | Mobile 3D LOD and capped frame rate | Desktop 3D, higher textures/shadows |
| VFX | Off or minimal | Selected particles/shaders | Full optional effects |
| AI | Small quantized model / loopback | Medium model if RAM permits | Larger model/provider selected by hardware |
| Python | Core interpreter + selected packages | Scientific stack where available | Full tested desktop package set |
| UI | Reduced blur and animation | Default composition | More desktop effects only where measured |

## 13.3 Performance acceptance goals

Set measurable budgets during the first profiling phase, not by guessing. At minimum collect:

- Cold/warm startup time.
- Terminal input-to-render latency.
- PTY create/resize/close timings.
- Python interpreter startup and script latency.
- NumPy/Pandas/SciPy import and representative-operation timing.
- Model load time and tokens/second by model/provider.
- Avatar frame time, dropped frames, memory and thermal change.
- Project search and file-open latency.
- Installer size, download size and first-run storage requirement.

Target sustained smoothness rather than a marketing frame-rate claim. On mid-range Android, an adaptive 30 FPS 3D target is an acceptable initial benchmark objective; desktop targets should be set by actual display and hardware tests.

---

# 14. Build, CI and release engineering

## 14.1 CI build matrix

| CI lane | Build/test focus | Required artifacts |
|---|---|---|
| Android ARM64 | APK/AAB compile, JNI libraries, unit/Robolectric, instrumented tests | APK/AAB, ABI audit, lint/test reports, SHA-256 |
| Android x86-64 emulator | Emulator install and supported runtime tests | Emulator build and test report |
| Windows 11 x64 | Desktop compile, ConPTY integration, CPython, installer | MSI, test logs, SBOM, hash |
| Windows ARM64 | Separate native build/cross-build and hardware acceptance | ARM64 installer or explicit blocked status, test report |
| Ubuntu x86-64 | Desktop compile, POSIX PTY, XDG, CPython, DEB | DEB, test logs, SBOM, hash |
| Linux ARM64 | Separate build and target-hardware smoke test | ARM64 package or explicit blocked status, test report |
| Cross-platform contracts | Serialization, persona, path rules, command semantics, project format | Parity report and contract version |

A cross-compile is not the same as a native installed-device test. Record both distinctly.

## 14.2 Build and release rules

- Pin Gradle wrapper, JDK, AGP, Kotlin, Compose Multiplatform, NDK, CMake, Python, Godot/Filament, llama.cpp commit and package indexes.
- Keep dependency versions in version catalogs or lockfiles.
- Use reproducible release scripts and CI artifacts.
- Make failed native builds fail CI; never silently skip a requested native target.
- Separate unit tests, host integration tests, emulator tests and real-device tests.
- Store test reports for the exact source commit.
- Create a provenance manifest containing source commit, compiler/toolchain versions, OS/ABI, dependencies, test result, signer and SHA-256.
- Keep third-party licenses and SBOM with each package.
- Preserve the Android application ID and release signing continuity.
- Reconcile version metadata before generating release builds.
- Do not package model weights, API keys or personal workspaces into the installer by default.

## 14.3 Test categories

1. Pure contract tests — run on all targets.
2. JVM desktop adapter tests — Windows/Linux CI where applicable.
3. Native PTY integration tests — actually launch shells and test I/O, resize, signals and cleanup.
4. Python compatibility tests — each Python version, OS, ABI and pinned package set.
5. Persona regression tests — complete manifest import and deterministic vector suite.
6. Avatar tests — asset import, rig mapping, bridge, rendered screenshots and frame timing.
7. Model tests — load, inference, cancel, unload, invalid hash and unsupported provider.
8. Installer tests — clean install, upgrade, uninstall, rollback and data restore.
9. UX/accessibility tests — keyboard navigation, touch target, font scaling, reduced motion and screen-reader behavior.
10. Security tests — path traversal, symlink/reparse point escape, plugin signature, secret redaction and loopback access.

## 14.4 Maturity reporting

Use the project's existing `QazCapabilityMaturityLevel` and `QazPlatformSupportStatus` terminology. Maintain the following progression:

`NOT REVIEWED → PRESENT IN SOURCE → PARTIAL → UNIT TESTED → INTEGRATION TESTED → PACKAGED → INSTALLED → DEVICE VERIFIED → RELEASE VERIFIED`

Use `BLOCKED` with a named technical reason and `NOT APPLICABLE` where appropriate.

A feature may be at a different maturity level on Android, Windows and Linux. The UI must not show a universal green status if only one platform has been tested.

---

# 15. Implementation roadmap and priorities

Do not ask an AI coding agent to implement every item at once. Each phase has a bounded scope and exit criteria.

## Phase 0 — Baseline, inventory and release truth (P0)

- Create a protected baseline branch/tag of the supplied archive.
- Generate a file inventory and source map.
- Reconcile versionCode/versionName drift (Gradle 27, config 26, README/master plan 24).
- Confirm package ID, namespace, signing continuity and database schema.
- Preserve the existing offline-first/no-root/no-Termux/no-tmux rules.
- Separate source presence, test presence and executed test evidence.
- Collect all asset licenses/provenance, particularly the persona and avatar assets.

**Exit:** clean baseline, version policy is consistent, no existing data/signing is endangered, and all unsupported/unverified platform claims are labelled.

## Phase 1 — Shared contracts and desktop vertical slice (P0)

- Extract pure contracts from `QazPlatformNeutralContracts.kt` into a real KMP shared module.
- Add Compose Multiplatform desktop target and retain Android host.
- Create a desktop window that displays a real shared QAZ workspace screen.
- Add OS detection, app identity and platform capability reporting.
- Build and install a minimal Windows and Linux desktop app before migrating the full feature set.

**Exit:** Android still builds; Windows 11 x64 and Ubuntu x86-64 desktop shell builds and installs; shared contract tests pass on all three.

## Phase 2 — Persistence and workspace abstraction (P0)

- Define portable workspace/project schema.
- Add Windows Known Folder and Linux XDG adapters.
- Correct persistent Python storage placement away from Linux cache directories.
- Keep Android Room/SAF implementation as adapter.
- Add migrations, export/import and encrypted backup/restore tests.

**Exit:** a sample project created on one platform can be exported and imported on the other two without absolute-path leakage or data loss.

## Phase 3 — Terminal backend (P0)

- Finish Android PTY build/packaging/device validation.
- Add live Linux POSIX PTY implementation and integration tests.
- Add live Windows ConPTY implementation and integration tests.
- Unify terminal session APIs and shell profiles.
- Finish full programmer keyboard for Android; desktop physical keymap on Windows/Linux.
- Add multi-tabs/splits, resize, signal, process cleanup and scrollback tests.

**Exit:** live shell sessions work on Android, Windows 11 and Linux; the actual backend mode is visible; no leaked processes after app close.

## Phase 4 — CPython and package manager (P0)

- Integrate Chaquopy Python 3.12 on Android.
- Package Python 3.12 desktop environments for Windows/Linux.
- Make terminal, IDE, REPL and tests share the selected project environment.
- Create a CI package matrix for NumPy, SciPy, pandas, Pillow, Matplotlib and SymPy.
- Implement package capability reporting and environment locks.
- Keep the restricted Kotlin subset as separate Safe Script Subset mode.

**Exit:** sample imports and real package operations pass on each platform for the listed supported packages; unsupported packages display truthful per-platform reasons.

## Phase 5 — Persona source restoration and integration (P0/P1)

- Reconstruct `vera_bishop` from its manifest.
- Run imports/tests and hash comparison.
- Add the versioned Kotlin/Python bridge.
- Keep LLM optional and persona identity/memory policy separate.
- Test offline, provider-failure and state-restore behavior.

**Exit:** same deterministic persona fixtures pass on Android desktop and Linux desktop within documented package availability; no duplicate Kotlin brain claims.

## Phase 6 — AI model backend parity (P1)

- Create llama.cpp native builds for Android ARM64, Windows x64 and Linux x64 first.
- Add ARM64 desktop lanes separately.
- Add LiteRT for Android and ONNX Runtime on supported targets.
- Add model registry provider metadata and benchmarks.
- Implement optional cloud provider without mandatory API key.

**Exit:** at least one local model loads and generates on each primary target; unsupported acceleration providers are labelled, not hidden.

## Phase 7 — Avatar renderer recovery and bake-off (P1)

- Obtain the missing Godot project/model assets.
- Run the persona rig checks and render an actual frame.
- Prototype Godot embedding on Android and desktop host integration.
- Prototype Filament only as a measured alternative.
- Finalize avatar rig/face contract and platform asset variants.

**Exit:** one renderer is chosen based on real frame capture, lifecycle, memory and performance evidence; pixel fallback works on all three platforms.

## Phase 8 — UI and visual remaster (P1)

- Upgrade Compose/Material dependencies in a separate migration.
- Build shared design tokens and reusable components.
- Implement mobile/tablet/desktop layout adaptivity.
- Add command palette, diagnostics, focus management and accessibility.
- Integrate the real avatar surface and terminal keyboard.

**Exit:** all major screens render correctly on all primary platforms, and every displayed status/action is wired to real state.

## Phase 9 — Developer workbench expansion (P2)

- LSP and DAP integration.
- Git UI and project templates.
- Jupyter/notebook import/export and data/plot inspectors.
- SSH/SFTP remote access.
- Optional WSL2, Docker/Podman connectors.
- Plugin manifest and WASM proof of concept.

**Exit:** each extension is independently permissioned, tested and optional; removing it does not break the core app.

## Phase 10 — QAZ Link and cross-device sync (P2)

- QR pairing, local encrypted transport and capability-level permissions.
- Remote Python/model/avatar service requests.
- Encrypted workspace sync and conflict resolution.
- Device revoke, session expiry and audit log.

**Exit:** no unauthenticated remote execution or file access; offline mode continues to function.

## Phase 11 — Release hardening (P0 before public stable release)

- Full build matrix and real hardware tests.
- Signed packages, SBOM and provenance.
- Clean install/upgrade/uninstall/restore verification.
- Privacy review and permissions audit.
- Accessibility review.
- User-facing compatibility table and known-issues page.

**Exit:** `RELEASE VERIFIED` per platform and architecture only after actual install and acceptance testing.

---

# 16. Acceptance test catalogue

## 16.1 Shared contract tests

- Serialize/deserialize all major models on Android/JVM desktop/Linux desktop.
- Round-trip project format without changing stable IDs or path semantics.
- Validate capability negotiation and status wording.
- Reject unsupported plugin permissions.
- Preserve model metadata hashes and licenses.

## 16.2 Terminal live tests

Run on each target host, not only as a pure unit test:

```sh
# POSIX host test examples
printf 'qaz-terminal-ok\n'
tty
stty size
python3 --version
printf 'wide: 漢字 / emoji: 🧪\n'
```

For Windows PowerShell, run equivalent commands and capture actual ConPTY resize/process events. The test must verify:

- `tty`/console handle behavior is consistent with the selected platform.
- Resize propagates to the child process.
- Ctrl+C interrupts the foreground process.
- Output is streamed while the process is running.
- Exit code and stderr are preserved.
- Long output does not freeze the Compose UI.
- Closing a session cleans up its process tree and handles.
- Splits keep independent working directories.

## 16.3 Python package tests

```python
import sys
print(sys.version)

import numpy as np
x = np.array([1, 2, 3], dtype=np.float32)
print(float(x.mean()))

import pandas as pd
frame = pd.DataFrame({"value": [1, 2, 3]})
print(int(frame["value"].sum()))

import scipy
print(scipy.__version__)

import sympy as sp
print(sp.factor(sp.Symbol("x")**2 - 1))
```

Run these from the same interpreter selected in the UI, from terminal CLI, and in the notebook kernel. Mark each package supported separately per OS/Python/ABI.

TensorFlow-specific tests:

- Android: load a known `.tflite` model through LiteRT; verify CPU path and any available accelerator.
- Linux: install and run the pinned TensorFlow build; verify GPU only on a compatible CUDA machine.
- Windows: verify native CPU path; test the WSL2 GPU path only if WSL2 is installed and selected.

## 16.4 Persona tests

- Rehydrated package import manifest passes.
- The deterministic tick output matches golden fixtures.
- Memory persistence survives process restart.
- Contradiction/provenance policies remain intact.
- QAZ and Vera persona memory scopes remain separate.
- Missing LLM/network does not break deterministic persona behavior.
- LLM response provenance is explicit and not auto-promoted to verified memory.

## 16.5 Avatar visual tests

- Real `.glb` loads on each chosen renderer target.
- Skeleton bone count/parent map matches contract.
- Bind pose does not drift.
- Head/eye/jaw/brow/lip channels move visibly.
- Blink uses actual eyelid geometry if claimed.
- Speech visemes track TTS audio within an agreed timing tolerance.
- Idle/listening/thinking/speaking transitions render correctly.
- Screenshot captured from a real GPU/rendered surface, not a dummy renderer.
- Mobile low-memory mode switches to pixel/2.5D fallback without losing persona state.
- Thermal stress test does not cause runaway background rendering.

## 16.6 Platform installation tests

- Windows 11 x64 MSI clean install, update, repair, uninstall and data preservation.
- Linux DEB install/upgrade/remove and project data preservation.
- Android in-place update with the same signing identity and no destructive database migration.
- Confirm all executables are signed/hashed where relevant.
- Check installer dependencies on a clean VM/container/physical machine.

---

# 17. Gemini / AI Studio execution strategy

AI Studio and coding models should be treated as engineering collaborators, not as an authority on the actual repository state. The most reliable way to obtain high-quality output is to give bounded tasks, exact acceptance criteria and source paths.

## 17.1 Prompt A — Neon: full repository audit (read-only)

```text
You are auditing the existing QAZ GEMSTONE repository. Do not create a new sample project, React website, screenshot mockup, or replacement app.

Read the entire source tree and the approved QAZ GEMSTONE Remaster Specification v2.0. First perform a read-only audit.

Required deliverables:
1. Exact Gradle module/target graph and confirmation of which targets actually compile.
2. Source-backed inventory of Android, Windows, Linux, KMP contracts, C++ JNI, Python and persona files.
3. A table of PRESENT IN SOURCE / PARTIAL / UNIT TESTED / INTEGRATION TESTED / PACKAGED / INSTALLED / DEVICE VERIFIED / RELEASE VERIFIED.
4. Identify the version metadata conflict across app/build.gradle.kts, config/qaz-version.properties, README and docs.
5. Explain which Windows/Linux components are real host implementations versus contract/audit simulations.
6. Audit the current CMake branches and specify the exact Linux and Windows native PTY source split required.
7. Audit Python subset vs CPython, and produce a Python 3.12 x OS x ABI package-wheel matrix.
8. Compare the persona manifest against the flat/hash-suffixed files and produce an exact rehydration mapping without renaming files speculatively.
9. Identify the missing Godot project/GLB assets and list the exact artifacts needed for a real avatar render test.
10. Provide a P0/P1/P2 task plan and test gates.

Do not edit files in this pass. Every claim must cite a file path and symbol. If a test was not executed, mark it NOT RUN. If a platform package does not exist, mark it NOT BUILT. No visual mockups in this audit.
```

## 17.2 Prompt B — create a cross-platform vertical slice

```text
Implement only Phase 1 of the approved QAZ GEMSTONE Remaster Specification v2.0.

Goal: preserve the Android app and add the smallest real Compose Multiplatform desktop host for Windows and Linux.

Rules:
- Do not port all app files to commonMain.
- Start by extracting the existing Android-free contracts into a genuine KMP shared module.
- Keep the existing Android application ID and signing configuration unchanged.
- Add a desktop JVM target that compiles and launches on Windows and Linux.
- Build one real shared QAZ workspace screen and inject platform adapters through interfaces.
- Do not create fake terminal/Python/LLM/avatar services; show explicit NOT BUILT/UNAVAILABLE states for features not implemented yet.
- Keep the Android build working.
- Add shared contract tests plus desktop startup tests.
- Update version/docs only through the canonical version policy; stop if the existing version conflict is unresolved.

At completion, report exact changed files, Gradle tasks executed, test results, desktop package artifacts actually produced, and remaining gaps. Never claim Windows/Linux support until the app is built and installed on those operating systems.
```

## 17.3 Prompt C — terminal implementation

```text
Implement the approved QAZ terminal phase as a real multi-platform terminal service.

First preserve the existing TerminalWorkspaceScreen, ANSI renderer, tab/split UX and programmer key-strip. Extract the keymap and session state into shared contracts.

Implement separate actual host backends:
- Android: build and package the existing native PTY where available; retain a clearly labelled /system/bin/sh fallback.
- Linux: real POSIX PTY with resize, SIGWINCH, signals and process cleanup.
- Windows 11: real ConPTY using CreatePseudoConsole and a PowerShell 7 default shell; CMD is selectable.

Do not use a pipe-based process and call it PTY. Do not use shell-command simulations as integration tests. Add live tests for UTF-8, wide characters, resize, Ctrl+C, output streaming, exit status, multiple sessions and child-process cleanup.

Then implement the complete Android programmer keyboard with QWERTY, symbol, modifier, navigation and function layers. Desktop should use physical keyboard shortcuts and keep an optional on-screen keyboard.

Report per-platform backend and test status honestly.
```

## 17.4 Prompt D — CPython and package compatibility

```text
Implement the approved QAZ CPython 3.12 runtime phase.

Use Chaquopy only for Android. Use an isolated managed/native CPython 3.12 environment for Windows and Linux. Keep the Kotlin QAZ Safe Script Subset as a separately labelled optional evaluator; never silently fall back to it when CPython fails.

Build a CI matrix for OS, ABI and Python version. Verify real imports and representative operations for NumPy, SciPy, pandas, Pillow, Matplotlib and SymPy. Report wheel tags, native library dependencies and package sizes.

Android TensorFlow support must be described as LiteRT inference, not full TensorFlow pip compatibility. Desktop TensorFlow must follow the official Windows/Linux support matrix; explain WSL2 for Windows GPU where appropriate.

Connect the same selected Python environment to terminal commands, IDE REPL, tests and notebooks. Add a package capability screen with truthful statuses.

Do not claim a package is supported until its exact build and tests pass on the named target.
```

## 17.5 Prompt E — restore and integrate Vera

```text
Use the persona README and manifest shipped with QAZ GEMSTONE as source material. Restore the vera_bishop package exactly according to its manifest.

First generate a mapping from every flat/hash-suffixed Python asset to its manifest-declared dotted module. Preserve source hashes and report collisions/missing entries. Do not guess module names.

Create the canonical package tree, run every available import/test tool and produce a manifest verification report. Preserve the source's standard-library-only/offline behavior.

Create a versioned Python/Kotlin bridge for persona events, memory/provenance, approved intents and avatar frames. Keep the deterministic persona engine separate from LLM generation. Do not add fake LLM behavior or silently make LLM output trusted memory.

Report missing files and external assets explicitly. The Godot project/model referenced by the README is not present in the supplied archive; do not fabricate it.
```

## 17.6 Prompt F — high-quality avatar renderer

```text
Implement the QAZ avatar renderer based on the approved renderer bake-off.

The source persona describes a 39-bone rig, seven face channels and a Godot bridge, but the supplied archive lacks the Godot project and GLB model. Do not treat the existing Kotlin rig solver as a rendered character.

First restore the original Godot project and model assets, pin the engine version, render a real visual frame and test the Android embedded library and desktop host. Compare with Filament before choosing the production renderer. Keep the renderer behind a shared AvatarRenderer contract.

Create two modes driven by the same state: pixel/atlas fallback and high-quality skinned 3D. Implement real PBR material maps, eyes, hair, cloth, facial geometry, expressions, gaze, blinking and viseme lip-sync as the actual asset supports them. Fix asset defects in source rather than masking them with animation hacks.

Provide real screenshots from Android, Windows and Linux and report frame time, memory, startup, package size and limitations. Never claim UE5/MetaHuman fidelity from a static image or unrendered GLB.
```

---

# 18. “Do not do this” rules

1. Do not rewrite the entire app in React, Flutter or another framework without a demonstrated reason. Kotlin/Compose is a major existing investment.
2. Do not move hundreds of Android-dependent source files into `commonMain` in one pass.
3. Do not claim Windows/Linux compatibility because platform enums, JSON manifests or audit engines exist.
4. Do not ship packaging-spec JSON as an installer.
5. Do not label a stream-backed shell as a PTY.
6. Do not use `QAZ Python-Compatible Subset` as a substitute for CPython or advertise it as full Python.
7. Do not promise `pip install tensorflow` on Android. Use LiteRT for supported mobile inference.
8. Do not promise the same TensorFlow GPU experience on native Windows as on Linux; follow the current upstream support matrix.
9. Do not assume Linux ARM64, Windows ARM64 or Android ABI support merely because the source compiles on x64.
10. Do not embed the complete Unreal Engine runtime in the Android app just to reach a high-end character look.
11. Do not treat a Godot headless bridge pass as visual renderer proof.
12. Do not permanently add two separate 3D renderers without performance/maintenance evidence.
13. Do not replace the Vera persona with a generic chatbot and call it integrated.
14. Do not let an LLM silently rewrite persona memory, identity or accepted intent.
15. Do not enable arbitrary native plugin loading from user storage.
16. Do not store persistent user projects or Python source in the XDG cache directory.
17. Do not expose the local model/Python/terminal bridge on the LAN without authentication and user opt-in.
18. Do not remove the no-root/no-Termux/no-tmux product rule unless the owner explicitly changes the product direction.
19. Do not claim tests, installs, render captures or hardware benchmarks that have not actually been performed.
20. Do not spend the first development cycle on bloom, scanlines or decorative HUD widgets while terminal, Python and platform builds remain partial.

---

# 19. External research and official references

The links below are the primary documentation used for the v2 architecture decisions. Package support and version numbers must be re-checked when dependencies are pinned for an actual release.

## Kotlin Multiplatform and Compose

- [Compose Multiplatform compatibility and supported platforms](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)
- [Kotlin Multiplatform project structure and source sets](https://kotlinlang.org/docs/multiplatform-set-up-targets.html)
- [Kotlin Multiplatform platform APIs](https://kotlinlang.org/docs/multiplatform-connect-to-apis.html)
- [Kotlin expect/actual declarations](https://kotlinlang.org/docs/multiplatform/multiplatform-expect-actual.html)

## Python

- [Chaquopy version summary](https://chaquo.com/chaquopy/doc/current/versions.html)
- [Chaquopy documentation](https://chaquo.com/chaquopy/documentation/)
- [Chaquopy package compatibility FAQ](https://chaquo.com/chaquopy/doc/current/faq.html)
- [Chaquopy changelog](https://chaquo.com/chaquopy/doc/current/changelog.html)
- [Python 3.13 on Windows — installers and embeddable distribution](https://docs.python.org/3.13/using/windows.html)
- [TensorFlow pip installation and Windows/WSL2 support notes](https://www.tensorflow.org/install/pip)

## ML runtimes and local LLMs

- [LiteRT for Android](https://developers.google.com/edge/litert/android)
- [ONNX Runtime execution providers](https://onnxruntime.ai/docs/execution-providers/)
- [llama.cpp releases and platform build matrix](https://github.com/ggml-org/llama.cpp/releases)

## Avatar / renderer

- [Godot Android library](https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html)
- [Embedding Godot in existing Android projects](https://docs.godotengine.org/en/latest/tutorials/platform/android/embedding_in_android_projects.html)
- [Godot available 3D scene formats — glTF 2.0 recommended](https://docs.godotengine.org/en/stable/tutorials/assets_pipeline/importing_3d_scenes/available_formats.html)
- [Godot system requirements](https://docs.godotengine.org/en/4.6/about/system_requirements.html)
- [Godot 4.6 project export documentation](https://docs.godotengine.org/en/4.6/tutorials/export/exporting_projects.html)
- [Google Filament renderer](https://github.com/google/filament)
- [Epic MetaHuman documentation](https://dev.epicgames.com/documentation/en-us/metahuman/metahuman-documentation)

## Storage and platform security

- [XDG Base Directory Specification](https://specifications.freedesktop.org/basedir/)
- [Android app-specific storage](https://developer.android.com/training/data-storage/app-specific)
- [Windows pseudoconsole / ConPTY documentation](https://learn.microsoft.com/en-us/windows/console/pseudoconsoles)

## Existing visual and character references from the original request

- [2B character recreation in Unreal Engine 5.1](https://80.lv/articles/nier-automata-s-2b-made-with-unreal-engine-5-1)
- [Semi-realistic virtual human in Unreal Engine 5](https://www.behance.net/gallery/192466603/Unreal-Engine5-Semi-Realistic-Virtual-Human)
- [Digital character creation for Unreal Engine 5](https://www.creativebloq.com/3d/video-game-design/new-software-allows-super-fast-creation-of-digital-characters-for-unreal-engine-5)
- [Facial character animation in Unreal Engine 5](https://80.lv/articles/experimenting-with-facial-character-animation-in-unreal-engine-5)
- [Idle animation reference](https://www.newgrounds.com/art/view/corruptedhaze/idle-animation-och)
- [MetaHuman avatar reference](https://www.instagram.com/popular/unreal-engine-5-metahuman-avatars/)
- [MetaHuman Creator preview](https://makeagif.com/gif/epic-games-metahuman-creator-sneak-peek-made-high-fidelity-digital-humans-2021-UFCBFH)
- [Niagara glitch effect reference](https://cghow.com/ue4-niagara-glitch/)

---

# Final recommendation

The most effective remaster is **not** “make the Android app look more futuristic and then port it.” It is:

1. Preserve the Android app and resolve its release metadata drift.
2. Convert the existing pure contracts into a real KMP shared module.
3. Build and install the smallest real Windows and Linux desktop hosts immediately.
4. Turn the existing terminal contracts into actual Android PTY, Linux POSIX PTY and Windows ConPTY implementations.
5. Replace the normal Python path with CPython 3.12 and a tested per-platform scientific-package matrix.
6. Restore Vera's canonical Python package tree and keep its deterministic persona logic separate from optional LLM generation.
7. Recover the missing Godot project/model files, render real frames, and choose Godot or Filament only after a measured comparison.
8. Rebuild the UI around real service state, responsive layouts, an independent programmer keyboard and an honest diagnostics centre.
9. Add QAZ Link, encrypted sync, notebook/LSP/debugger tools and sandboxed extensions once the three core platforms work.

The result should be one recognizable QAZ GEMSTONE product that can be installed natively on Android, Windows 11 and Linux, while taking advantage of each host's real capabilities. The shared architecture keeps the experience coherent; the native adapters make it actually work.
