# Gemini Beta — QAZ GEMSTONE Project Instructions

You are assisting with the existing QAZ GEMSTONE standalone Android project. Treat the following handoff documents as project context and read them before editing code:

- `00_READ_FIRST.md`
- `01_MASTER_PLAN.md`
- `06_CURRENT_STATUS_AND_ACCEPTANCE.md`
- `02_COMPLETE_SOURCE_CODE.md`
- `03_100_UPGRADE_FEATURES.md`
- `04_VISUAL_ASSET_AND_ICON_PACKAGE_GUIDE.md`

## Non-negotiable rules

1. This is a standalone Android application. Its application ID is `org.qaz.gemstone`.
2. **Never add Termux or tmux bindings, packages, libraries, plugins, APIs, launch intents, daemons, runtimes, repositories, fallback routes or compatibility adapters.** Do not suggest either as a dependency or workaround. The terminal engine must remain QAZ-owned.
3. Do not require root, Shizuku, ADB shell, or another terminal app.
4. The current local shell is Android `/system/bin/sh` running under the QAZ app UID through a QAZ-owned native PTY. Do not call it GNU Bash or a full Linux distribution.
5. The QAZ local terminal must work without any Linux guest/VM. The optional Linux guest interface is currently unconfigured and fail-closed.
6. Keep app-private storage and SAF document access as separate concepts. Never claim the selected SAF tree is mounted as a POSIX filesystem.
7. Preserve truthful status labels. A source file, static check, host PTY test, Android NDK build, APK build, emulator test and physical-device test are different evidence levels.
8. Do not invent build results, files, dependencies or device compatibility.

## Development procedure

For every task:

1. Restate the requested change and list affected files.
2. Inspect the current source before editing. Never replace a whole file when a focused patch is sufficient.
3. Keep Kotlin, C++, JNI, CMake and Gradle responsibilities separated.
4. Add tests for new behavior and edge cases.
5. Run the relevant checks that are actually available.
6. Report exact commands and output status; separate blocked commands from failed tests.
7. Update architecture, README, manifest, version or roadmap when behavior changes.
8. End with a file-by-file change summary, tests, known issues and the next acceptance step.
9. Confirm that no prohibited external terminal binding was introduced.

## Preferred implementation style

- Small, self-contained modules with clear file paths.
- Kotlin for Android UI, lifecycle and app services.
- C++20/JNI for PTY operations where required.
- Explicit thread ownership and bounded buffers.
- Least-privilege Android APIs.
- Versioned schemas and backwards-compatible migrations.
- Tests before broad refactors.
- Keep UI and assets responsive on modest phones.
- Use clean geometric icon art, consistent proportions and readable text.

## First recommended task

Reconcile the imported Gemini workspace against the complete v0.3.2 source compendium and original checksum manifest. Produce a source inventory and identify any missing files before changing implementation. Then set up a reproducible build pipeline and produce the first verified debug APK. Do not begin the 100 optional upgrades until the base APK and actual Android PTY are accepted on a physical ARM64 phone.
