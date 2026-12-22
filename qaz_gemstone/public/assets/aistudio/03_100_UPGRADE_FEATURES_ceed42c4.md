# QAZ GEMSTONE — 100 Upgrade Features

**Scope:** Proposed upgrades beyond Android v0.3.2-preview. These are planned ideas, not features already implemented. The existing source baseline and its limitations remain the authority.

## Rules that apply to every upgrade

- The project remains a standalone Android application with its own QAZ-owned terminal stack.
- No prohibited third-party terminal bindings or fallback integrations.
- The local terminal stays functional without root or a Linux guest.
- Permissions are least-privilege, explicit and feature-scoped.
- Every feature requires tests, documentation, measurable acceptance criteria and a truthful status label.
- A visual or UI prototype is not a complete feature until its behavior is wired and tested.

## Feature count by category

- **Terminal engine:** 10
- **Processes and sessions:** 10
- **Files and workspace:** 10
- **Developer toolchain:** 9
- **UI and navigation:** 10
- **Visual design and themes:** 10
- **Security and reliability:** 10
- **Native services and extensions:** 10
- **Education and AI workspace:** 10
- **Backup, updates and release:** 11

## Complete upgrade catalog

### 001. Full VT100/VT220/xterm-compatible screen model

**Category:** Terminal engine

Replace the current transcript filter with a tested parser and screen buffer. Parse cursor movement, erase, scrolling and alternate-screen controls into state; do not claim compatibility until a conformance suite passes.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 002. 256-color and true-color rendering

**Category:** Terminal engine

Map SGR attributes into Compose spans/canvas cells with foreground/background, bold, underline, inverse and reset semantics. Keep color handling inside QAZ renderer and expose the truthful TERM value for the supported feature set.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 003. Unicode grapheme and column-width engine

**Category:** Terminal engine

Handle combining marks, emoji sequences, East Asian wide characters and ambiguous-width policy. Add tests for cursor placement and wrapping so text alignment does not drift.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 004. Terminal scrollback buffer

**Category:** Terminal engine

Store a bounded, configurable history separate from the active screen. Add memory limits, smooth navigation and a clear-history action that does not alter shell files.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 005. Clipboard integration

**Category:** Terminal engine

Add explicit copy/paste actions with Android ClipboardManager and user-visible feedback. Sanitize accidental control sequences on paste and keep paste permission/user intent clear.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 006. On-screen terminal key row

**Category:** Terminal engine

Provide configurable Esc, Tab, Ctrl, Alt, arrows, Home, End, PgUp, PgDn and function-key controls above the IME. Map each control to tested terminal input bytes.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 007. Hardware keyboard mapping profiles

**Category:** Terminal engine

Support physical keyboard shortcuts, key repeat, modifier combinations and configurable mappings. Add tests for Android keyboard layouts and prevent system shortcuts from being swallowed unnecessarily.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 008. Terminal font selector

**Category:** Terminal engine

Offer a small set of bundled or system monospace fonts with adjustable size, line height and weight. Validate legibility at phone widths and large accessibility font settings.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 009. Search within terminal output

**Category:** Terminal engine

Index only the bounded transcript/scrollback and highlight matches without changing shell state. Provide next/previous match, case mode and a clear search scope indicator.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 010. Terminal session persistence and restore

**Category:** Terminal engine

Save session metadata and optional transcript, not a false promise that a dead process can be resumed. On relaunch, show previous command history and clearly mark sessions that must be restarted.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 011. Native QAZ multi-session manager

**Category:** Processes and sessions

Allow multiple independently created PTY sessions with their own process handle, working directory and transcript. Keep each PTY under the app UID and implement all lifecycle management in QAZ code.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 012. Session tabs and saved workspaces

**Category:** Processes and sessions

Create QAZ-native session tabs with labels, colors and working-directory associations. Do not use an external terminal multiplexer or compatibility mode.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 013. Split terminal panes

**Category:** Processes and sessions

Add QAZ-managed side-by-side or stacked terminal views, each attached to a separate owned PTY. Enforce memory/session caps on small devices and allow panes to be closed cleanly.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 014. Process tree overview

**Category:** Processes and sessions

Display child processes that QAZ is permitted to observe, using process metadata available to the app. Explain Android visibility restrictions and avoid implying system-wide process control.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 015. Foreground job dashboard

**Category:** Processes and sessions

Show running commands, elapsed time, session ID and cancellability. Cancellation should signal only the relevant QAZ-owned process group and confirm the outcome.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 016. Session resource budget

**Category:** Processes and sessions

Measure QAZ-owned process CPU time where available, memory estimates and session count. Offer warnings and safe limits instead of killing unrelated Android processes.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 017. Automatic orphan-session recovery

**Category:** Processes and sessions

Detect abandoned QAZ PTY sessions after lifecycle recreation and close/reap only sessions owned by the app. Add stress tests for activity rotation and fast open/close cycles.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 018. Session templates

**Category:** Processes and sessions

Save named terminal profiles with prompt, startup directory and harmless environment variables. Validate all profile fields and never execute imported startup code without explicit review.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 019. Terminal broadcast-safe state handoff

**Category:** Processes and sessions

Separate UI state from PTY process state so configuration changes do not spawn duplicates. Use lifecycle-aware ownership and deterministic tests for recreation.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 020. Session export bundle

**Category:** Processes and sessions

Export selected transcript, command history and profile metadata into a user-selected document. Redact sensitive environment values and clearly state that terminal output may contain secrets.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 021. SAF-to-private project import

**Category:** Files and workspace

Copy selected documents from a user-granted tree to a private QAZ project folder through ContentResolver streams. Track progress, cancellation, provider errors and duplicate-name resolution.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 022. Private-to-SAF export

**Category:** Files and workspace

Export a QAZ project to the selected document provider with overwrite confirmation and temporary staging where supported. Verify the final document exists and report providers that cannot guarantee atomic replacement.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 023. Document-provider virtual workspace

**Category:** Files and workspace

Create a repository abstraction that reads/writes `content://` URIs directly where the provider allows it. Do not represent SAF content as a POSIX mount or invent stable filesystem paths.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 024. Project templates

**Category:** Files and workspace

Offer starter folders for Kotlin, C++, Python-like learning exercises, shell scripts and Markdown notes. Each template should include a README, safe sample code and a manifest.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 025. Workspace bookmarks

**Category:** Files and workspace

Let users bookmark frequently used private folders and SAF document trees. Display permission validity and provide a reconnect action when a persisted grant is lost.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 026. File preview panel

**Category:** Files and workspace

Preview text, Markdown, images and metadata using bounded file sizes and safe decoders. Never execute a file during preview.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 027. Diff and compare viewer

**Category:** Files and workspace

Add read-only side-by-side text diff for project files and patch review. Detect binary content and avoid loading very large files fully into memory.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 028. Workspace search

**Category:** Files and workspace

Search names and optionally text in user-selected roots with explicit scope and cancellation. Respect provider limits and offer private-only search if shared access is revoked.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 029. Safe recycle bin

**Category:** Files and workspace

Implement recoverable deletion inside QAZ private storage using a manifest and restore workflow. SAF deletion must use explicit provider operations and confirmation because provider trash support varies.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 030. File integrity and checksums

**Category:** Files and workspace

Calculate SHA-256 for selected user files and project exports with streaming I/O. Show the exact file and algorithm; do not treat a checksum alone as proof of publisher identity.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 031. Native QAZ command registry

**Category:** Developer toolchain

Create a Kotlin/native registry for QAZ-specific commands with command name, help, argument schema, permission needs and test hooks. Dispatch without creating a giant shell script or bypassing validation.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 032. Command completion engine

**Category:** Developer toolchain

Add context-aware completion for QAZ commands, private workspace paths and shell builtins known to be available. Query capabilities rather than assuming GNU command behavior.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 033. Command history search and pinning

**Category:** Developer toolchain

Persist configurable history with privacy controls, search and pinned commands. Redact configured secret patterns and provide a one-action clear-history option.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 034. Script editor for app-private projects

**Category:** Developer toolchain

Build a syntax-highlighted editor for text files inside QAZ workspace. Begin with view/edit/save and safe file operations; do not auto-run content on save.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 035. Code syntax themes

**Category:** Developer toolchain

Create readable dark syntax themes that use the app palette without neon overdraw. Provide a contrast-tested alternative theme and preserve syntax meaning without relying on color alone.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 036. Project build task runner

**Category:** Developer toolchain

Define named, user-reviewed project tasks and display their exact command/working directory before execution. Run only through the QAZ-owned PTY and provide clear cancellation and exit status.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 037. Build log viewer

**Category:** Developer toolchain

Parse Gradle/CMake/compiler output into searchable diagnostics while preserving raw logs. Add safe path linking only for paths QAZ can access.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 038. Git repository status panel

**Category:** Developer toolchain

Provide repository status, branch, changed-file and diff views through a deliberately integrated Git implementation or tested platform binary if legally and technically suitable. Do not require a third-party terminal runtime.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 039. Patch review and apply UI

**Category:** Developer toolchain

Preview patch hunks, file paths and change counts before applying to a QAZ project. Reject path traversal, absolute-path writes outside the project and malformed patches.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 040. Adaptive phone/tablet/landscape dashboard

**Category:** UI and navigation

Use responsive Compose layouts and window-size classes to rearrange bubble grids, status cards and terminal panes. Keep touch targets and terminal controls usable in compact mode.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 041. Customizable bubble launcher grid

**Category:** UI and navigation

Allow reordering, hiding and grouping QAZ modules with saved preferences. Keep default module order recoverable and ensure all modules remain accessible without drag gestures.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 042. Gesture and haptic tuning

**Category:** UI and navigation

Offer restrained press feedback, optional haptics and reduced-motion compliance. Do not make core actions gesture-only.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 043. Global command palette

**Category:** UI and navigation

Provide a searchable QAZ action palette for opening pages, sessions, settings and help entries. Commands should invoke app actions rather than arbitrary privileged shell operations.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 044. Quick settings/status strip

**Category:** UI and navigation

Display terminal running state, workspace selection, device profile and app version in a compact panel. Status indicators must be sourced from real state, never decorative fake telemetry.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 045. Accessibility-first navigation mode

**Category:** UI and navigation

Add TalkBack descriptions, logical focus order, high contrast, scalable type and reduced animation settings. Ensure bubble icons have labels and text remains legible over wallpapers.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 046. Customizable bottom navigation

**Category:** UI and navigation

Allow the user to select key destinations while keeping core Terminal/Home/Files reachable. Store navigation preferences safely and fall back to defaults after bad configuration.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 047. Context-sensitive help overlay

**Category:** UI and navigation

Provide first-run explanations for the PTY, app sandbox, SAF workspace and shell limitations. Each explanation must distinguish Android shell from a full Linux guest.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 048. Landscape cyberdeck layout

**Category:** UI and navigation

Create a two-column interface with session navigation, terminal, system status and quick controls. Respect display cutouts, keyboard and foldable posture where supported.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 049. Offline help and documentation browser

**Category:** UI and navigation

Index Markdown help bundled in the app and show searchable topic pages without a network request. Include version labels so help does not describe future functionality as current.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 050. Versioned QAZ theme manifest

**Category:** Visual design and themes

Define a schema with theme ID, version, creator, palette, wallpapers, icon mapping and minimum app version. Validate fields and provide a safe default if a pack fails.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 051. User-imported icon packs

**Category:** Visual design and themes

Import icon images through SAF, validate dimensions and image decode cost, then map semantic IDs to assets. Require fallback coverage and do not replace base icons destructively.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 052. 4K wallpaper master collection

**Category:** Visual design and themes

Create native 3840×2160 source masters for landscape display and derive screen-sized variants. Preserve subject placement, horizon and negative space for UI overlay.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 053. Dynamic wallpaper crops

**Category:** Visual design and themes

Generate preview crops for portrait, landscape, foldable and tablet aspect ratios. Keep text-safe zones and avoid stretching the city artwork.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 054. Bubble icon material variants

**Category:** Visual design and themes

Add restrained glass, brushed-metal, enamel and flat-neon material variants while preserving the same centered semantic pictogram. Maintain coherent rim thickness and consistent light direction.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 055. Animated bubble press states

**Category:** Visual design and themes

Create short scale/glow/inner-light responses for press and focus. Animation must be interruptible, reduced-motion aware and inexpensive on lower-end phones.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 056. Theme preview sandbox

**Category:** Visual design and themes

Preview a theme on the home dashboard before committing. Allow apply, revert and reset, and never install scripts or binaries from a visual pack.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 057. Per-module accent colors

**Category:** Visual design and themes

Allow module category accents while keeping global semantic colors consistent. Validate contrast for text, status and focus indicators.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 058. Icon pack integrity manifest

**Category:** Visual design and themes

Hash pack assets and store manifest metadata to detect accidental corruption. If cryptographic signatures are later added, clearly distinguish verified publisher identity from basic hash integrity.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 059. Wallpaper performance selector

**Category:** Visual design and themes

Offer high-quality, balanced and low-memory image decode modes. Use appropriate resolution, sampling and cache limits to avoid memory spikes.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 060. Terminal sandbox self-check

**Category:** Security and reliability

Display app UID, private home, shell path, permission state and rootless status from verified runtime values. Never infer privilege state from a label alone.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 061. Capability permission dashboard

**Category:** Security and reliability

List each module capability, why it is needed and whether the user has granted it. Deny by default and avoid broad permissions for unrelated pages.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 062. Native PTY stress test suite

**Category:** Security and reliability

Test repeated spawn/read/write/resize/stop cycles, partial writes, EOF, signals, child exit and descriptor cleanup. Run on host and Android devices, with separate result labels.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 063. Fuzz-tested ANSI/VT parser

**Category:** Security and reliability

Feed malformed, truncated and very long control sequences into the parser. Enforce parser state/sequence limits and recover without unbounded memory growth.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 064. Output backpressure and memory cap

**Category:** Security and reliability

Bound queued transcript chunks and scrollback storage, dropping or archiving old display content by policy. Never allow unlimited terminal output to exhaust app memory.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 065. Structured local diagnostic reports

**Category:** Security and reliability

Create a local report with version, ABI, device API and QAZ-owned error data. Redact file paths and command content unless the user explicitly includes them.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 066. Crash recovery journal

**Category:** Security and reliability

Persist minimal session state needed to show a recovery message after unexpected process death. Do not store secrets or pretend a terminated shell process can be resumed.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 067. File-operation audit trail

**Category:** Security and reliability

Record QAZ file operations such as import/export/delete with timestamps and target document identifiers. Provide user-visible retention and clear options.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 068. Dependency and SBOM inventory

**Category:** Security and reliability

Generate an SBOM for Kotlin/Gradle/native dependencies and track licenses and known advisories. Fail release builds on unreviewed dependencies according to a documented policy.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 069. Reproducible release pipeline

**Category:** Security and reliability

Pin toolchains and dependencies, record provenance, hash outputs and separate debug from production signing. Store signing keys outside repository and CI logs.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 070. QAZ internal plugin interface

**Category:** Native services and extensions

Create a restricted module API for QAZ features with declared capability requirements and lifecycle callbacks. Plugins should be app-owned modules first, not arbitrary downloaded code.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 071. Local service registry

**Category:** Native services and extensions

Register QAZ-owned services such as workspace, theme, terminal and diagnostics with typed APIs. Keep service lifetime managed by Android lifecycle and avoid unnecessary background processes.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 072. Device capability adapters

**Category:** Native services and extensions

Expose supported hardware capabilities through Android APIs using a typed capability model. Report unavailable/permission-denied states rather than inventing hardware details.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 073. Optional Linux guest decision prototype

**Category:** Native services and extensions

Build a non-executing feasibility dashboard for memory, ABI, storage and runtime requirements before any guest implementation. The local shell must not depend on this component.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 074. Local IPC contract for QAZ-owned modules

**Category:** Native services and extensions

Define versioned Binder or in-process interfaces for app-owned features where separate processes are justified. Apply caller checks and minimize exported components.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 075. Native library health monitor

**Category:** Native services and extensions

Verify the expected QAZ native library is loaded and report version/build ABI. Fail terminal startup safely when it is absent or incompatible.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 076. QAZ command API documentation generator

**Category:** Native services and extensions

Generate command reference pages from registry metadata and test cases. Keep documented syntax synchronized with implementation.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 077. Extension compatibility checker

**Category:** Native services and extensions

Validate an extension manifest against the app API version, capability list and signing/integrity policy. Reject unsupported or untrusted extensions clearly.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 078. Safe feature flags

**Category:** Native services and extensions

Allow developers to gate experimental QAZ modules with local flags and versioned defaults. Production builds must not expose incomplete controls as working features.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 079. Module health and fault isolation

**Category:** Native services and extensions

Capture feature initialization failures and allow the rest of the application to remain usable. A broken theme, browser adapter or AI module must not crash the terminal core.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 080. Offline programming curriculum

**Category:** Education and AI workspace

Add structured learning paths with lessons, examples, review questions and saved progress. Bundle a starter set that can be used without network access.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 081. Interactive command tutorials

**Category:** Education and AI workspace

Create guided local exercises using harmless temporary workspace files. Verify expected output and restore the exercise state after completion.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 082. Code snippet notebook

**Category:** Education and AI workspace

Store snippets with language tags, explanation, expected output and user notes. Execution must be explicit and occur only inside the user's QAZ app context.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 083. Markdown technical notebook

**Category:** Education and AI workspace

Provide linked Markdown notes, diagrams and code references with offline search. Keep file export/import compatible with ordinary Markdown.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 084. AI provider abstraction

**Category:** Education and AI workspace

Define a model-provider interface without hard-wiring a specific cloud service. Keep credentials in Android secure storage, request network access only when the user enables a provider, and clearly label local vs remote inference.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 085. Local model feasibility explorer

**Category:** Education and AI workspace

Show device memory/storage/ABI requirements and supported model formats before offering a local model. Do not download or load a model until the user reviews size and resource impact.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 086. AI-assisted code explanation

**Category:** Education and AI workspace

Allow the user to submit a selected code range for explanation and receive a patch proposal. Require review before applying changes and keep original files recoverable.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 087. Project documentation assistant

**Category:** Education and AI workspace

Generate README, architecture and API documentation from selected project files with source links. Distinguish inferred behavior from confirmed code behavior.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 088. Learning progress dashboard

**Category:** Education and AI workspace

Track lesson completion and skills practiced locally. Make reset/export controls available and avoid collecting unnecessary personal data.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 089. Code quiz and validation lab

**Category:** Education and AI workspace

Provide small compiler/parser exercises with expected outcomes and bounded runtime. Use non-privileged, user-owned workspaces and explicit time/resource limits.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 090. Encrypted project backup

**Category:** Backup, updates and release

Offer user-triggered encrypted archives for selected QAZ project files. Let the user choose passphrase/key management and explain recovery implications.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 091. Selective backup and restore

**Category:** Backup, updates and release

Choose settings, history, themes, notes and projects independently. Verify archive contents before restore and avoid overwriting files without a conflict review.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 092. Signed update metadata

**Category:** Backup, updates and release

Define a signed manifest with version, channel, minimum version, file hash and changelog. Verify authenticity before presenting an update as trusted.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 093. Staged update and rollback

**Category:** Backup, updates and release

Download to a temporary app-owned location, verify hash/signature and present changes before install. Preserve user data and provide rollback for QAZ-owned assets/configuration.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 094. Release channel selector

**Category:** Backup, updates and release

Separate stable, beta and developer builds with explicit risk labels. Prevent accidental downgrade or channel switching without explaining data compatibility.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 095. Changelog and migration viewer

**Category:** Backup, updates and release

Show user-readable changes, removed features, permission changes and any data migration. Each release should link to an exact source tag and build hash.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 096. App diagnostics export

**Category:** Backup, updates and release

Allow the user to create a redacted support bundle containing version, device/API metadata, logs and tests. Preview contents and let the user omit terminal transcripts.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 097. Device compatibility matrix

**Category:** Backup, updates and release

Track Android API, ABI, vendor PTY behavior, memory and tested release combinations. Clearly label unknown devices as unverified rather than compatible by guess.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 098. Production signing and provenance

**Category:** Backup, updates and release

Create protected signing and artifact-attestation procedures, separate from debug CI. Never check private keystore material into source control.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 099. Automated release acceptance gate

**Category:** Backup, updates and release

Require static checks, unit tests, host PTY tests, all ABI builds, APK inspection, permission scan, dependency scan and documented device tests before tagging a production release.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.

### 100. Versioned data migration verifier

**Category:** Backup, updates and release

Maintain explicit migration steps for preferences, workspace metadata, themes and terminal settings. Verify backup/restore behavior across at least two adjacent app versions and fail safely without deleting user data.

**Acceptance direction:** Add focused implementation tests, include relevant lifecycle/security cases, update the user documentation, and record whether the feature is implemented, partial, scaffolded or blocked.
