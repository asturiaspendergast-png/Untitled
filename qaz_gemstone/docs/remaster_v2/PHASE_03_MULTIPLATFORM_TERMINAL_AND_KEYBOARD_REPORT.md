# QAZ GEMSTONE Remaster v2.0 — Phase 3 (`RV2.03`) Report
## Real Multi-Platform Terminal Backends & 6-Layout Programmer Keyboard (`P0`)

**Status:** COMPLETE (Unit & Live Linux Host Integration Verified; Native NDK/Win32 Binary Packaging Honestly Disclosed)
**Spec Reference:** `/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md` (§4, §15 Phase 3, §16.2, §17.3)

---

## 1. Deliverables Implemented

1. **Shared Platform-Neutral Terminal & Keymap Contracts (`:shared-contracts`)**
   - File: `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazTerminalSessionContracts.kt`
   - Strictly zero `android.*` / `androidx.*` imports.
   - Explicit `QazTerminalBackendMode` (`NATIVE_PTY`, `PIPE_SHELL_FALLBACK`, `BUILT_IN_SAFE_MODE`) so pipe-backed shells are never labeled as PTYs.
   - `QazShellDiscoveryPolicy` for Android (`/system/bin/sh`), Linux (`$SHELL`, `bash`, `zsh`, `fish`, `sh`), and Windows 11 (`pwsh.exe`, `powershell.exe`, `cmd.exe` without requiring WSL2).
   - Bounded `QazTerminalScrollbackBuffer` with line cap, search, and transcript export.
   - Complete 6-layout `QazProgrammerKeymapModel` (`QWERTY_FULL`, `COMPACT_ONE_HAND`, `PROGRAMMER_SYMBOLS`, `NAVIGATION_FUNCTION`, `FLOATING_TABLET`, `ACCESSIBILITY_LARGE`), sticky modifier latch/release (`OFF -> ONE_SHOT -> LOCKED -> OFF`), F1–F12 & multi-key VT chord encoding (`Ctrl+C/D/Z/L`, `Alt+Arrows`, `Shift+Tab`), macros, and mobile workflow coverage verification.

2. **Native CMake OS Split (`ANDROID` / `WIN32` / `UNIX`)**
   - `app/src/main/cpp/CMakeLists.txt`: clean OS split so `WIN32` builds `qaz_conpty_core` + `conpty_host_smoke` linked only against `kernel32` (never POSIX `libutil`), `UNIX` builds `qaz_pty_core` + `pty_host_smoke`, and `ANDROID` builds `libqazpty.so`.
   - `app/src/main/cpp/qaz_conpty_win.cpp` + `tests/conpty_host_smoke.cpp`: native Win32 ConPTY implementation (`CreatePseudoConsole`, `ResizePseudoConsole`, `ClosePseudoConsole`, `PROC_THREAD_ATTRIBUTE_PSEUDOCONSOLE`, `CreateProcessW`, clean handle/process teardown).
   - `app/src/main/cpp/qaz_pty_core.cpp`: `#if defined(__ANDROID__)` environment split so Linux desktop uses standard POSIX `PATH` and `QAZ_PLATFORM=linux`.

3. **Live Multi-Platform Desktop Terminal Backend (`:desktop-app`)**
   - `desktop-app/src/main/kotlin/com/example/qaz/desktop/QazDesktopTerminalBackend.kt`
   - Real OS shell execution, UTF-8 & wide-character (`漢字 / 🧪`) verification, exit code preservation, independent split-pane working directories, and full descendant process-tree termination (`descendants().forEach { destroyForcibly() }`).
   - Wired into `QazDesktopMain.kt --headless-check` and `DesktopSubsystemReadinessAdapter` (`DEGRADED_FALLBACK` with honest `PIPE SHELL` label until compiled native `.so`/`.dll` loads).

4. **Android Host Integration, CLI, Python Bridge & Studio Card (`:app`)**
   - `QazPtySession.kt`: exposes `backendMode: QazTerminalBackendMode` and honest `[PTY]` vs `[PIPE SHELL]` labels.
   - `QazRemasterV2Phase3TerminalEngine.kt` + `qaz-rv2-phase3` (`rv2-phase3`, `qaz-pty-matrix`) CLI + `qaz_phase.rv2_phase3_audit` Python bridge.
   - `QazRemasterV2Phase3StudioCard.kt` wired into `QazEvolutionRemasterPanels.kt` (`RV2_PHASE_3` tab).

---

## 2. Honest Per-Platform Maturity Matrix

| Target | Current Status | Notes |
|---|---|---|
| `:shared-contracts` | `UNIT TESTED` | JVM contract tests for backend modes, shell discovery, bounded scrollback, and 6-layout keymap chords |
| Linux Desktop (`:desktop-app`) | `INTEGRATION TESTED` | Live POSIX shell tests pass (UTF-8/wide chars, exit code, independent split CWDs, zero leaked processes); native `libqaz_pty_core.so` requires C++ host build |
| Android (`:app`) | `UNIT TESTED` | Robolectric + Compose UI tests pass; honest `PIPE SHELL` fallback when NDK `libqazpty.so` is absent; physical Galaxy A53 5G verification remains external |
| Windows 11 (`WIN32` ConPTY) | `PRESENT IN SOURCE` | Native C++20 `qaz_conpty_win.cpp` & `conpty_host_smoke.cpp` ready under CMake `WIN32` branch; requires Windows 11 MSVC/MinGW runner to compile & run |

---

## 3. Next Phase
- **RV2.04 (Phase 4 — P0):** CPython 3.12 Runtime & Scientific Package Matrix (Chaquopy 3.12 on Android, isolated desktop venvs, truthful per-OS/ABI compatibility matrix).
