# QAZ GEMSTONE Remaster v2.0 — Phase 8 (`RV2.08`) Report: "QAZ Neural Cyberdeck" UI/UX Remaster

## Summary
Phase 8 (`RV2.08`, Priority P1) establishes the shared **"QAZ Neural Cyberdeck"** design system, adaptive responsive layout specifications, 10 core workspaces, global `Ctrl+K` fuzzy command palette, and WCAG 2.1 accessibility verification across `:shared-contracts`, `:desktop-app` (Windows 11 / Linux JVM), and `:app` (Android Jetpack Compose).

## Architecture & Deliverables
1. **Shared KMP Design System (`:shared-contracts`)**
   - `QazNeuralCyberdeckUiContracts.kt` defines:
     - **Dual Cyberdeck Token Palettes (`v1.0.0`)**: `NEURAL_GRAPHITE` (dark graphite `#0A0E17` canvas, cyan/emerald/violet/amber semantic accents) and `HIGH_CONTRAST_DECK` (pure black `#000000` canvas, `#FFFFFF` primary ink, high-legibility borders).
     - **WCAG 2.1 Relative Luminance & Contrast Calculator**: `computeContrastRatio()` verifies >= 7.0:1 primary contrast and >= 4.5:1 secondary contrast on Neural Graphite, and >= 15.0:1 primary contrast on High-Contrast Deck.
     - **Adaptive Form-Factor Layouts**:
       - `COMPACT_MOBILE` (< 600dp): Bottom Workspace Bar + Modal Sheets (IME & Safe-Area Aware), single primary pane.
       - `MEDIUM_TABLET_DEX` (600–959dp): Left Navigation Rail + 2-pane Workbench (Explorer/Editor + Terminal Split).
       - `EXPANDED_DESKTOP` (>= 960dp): 4-zone Neural Cyberdeck (Left Nav Rail, Center Multi-Tab Editor/Terminal, Right AI/Avatar Inspector, Bottom Build/Test Output).
     - **10 Core Workspaces (Spec §9.3)**: `Home / Deck`, `Terminal Studio`, `Python Lab`, `Persona Studio`, `Avatar Lab`, `AI Model Foundry`, `Project Explorer`, `Plugin Manager`, `Diagnostics / Rescue`, and `Settings & A11y`.
     - **Global Fuzzy Command Palette (`Ctrl+K`)**: Subsequence + token-scored fuzzy search across all 10 workspaces plus key cross-phase actions (Vim, Python REPL, Local AI, Avatar Rig, `.qazproj`, Vera Bishop, Diagnostics).
     - **Accessibility & Honesty Policy (`QazCyberdeckA11yPolicy`)**: 48dp minimum touch target, 1.0x–2.0x dynamic font-scale reflow, color-independent status badges, OS reduced-motion VFX shutdown, spoken avatar captions/transcript toggle, zero idle spin animation, and every button wired to real subsystem state.

2. **Desktop JVM Host (`:desktop-app`)**
   - `QazDesktopCyberdeckUiRunner.kt` runs live Phase 8 self-tests (WCAG contrast, adaptive breakpoints, 10 workspaces, `Ctrl+K` fuzzy queries, and accessibility gates) invoked from `QazDesktopMain --headless-check`.
   - `QazDesktopPlatformAdapters.kt` exposes `neural_cyberdeck_ui` (`AVAILABLE`, `RV2.08 (Active)`).

3. **Android App (`:app`)**
   - `QazRemasterV2Phase8CyberdeckUiEngine.kt` executes the Phase 8 audit and formats CLI/UI reports.
   - `QazRemasterV2Phase8StudioCard.kt` provides an interactive Studio tab (`RV2_PHASE_8`) featuring a live `Ctrl+K` fuzzy search field, clickable 48dp match rows, `Mobile 390dp` / `Foldable/DeX 760dp` / `Desktop 1280dp` adaptive preview chips, High-Contrast & Avatar Captions toggles, and audit action buttons.
   - Terminal CLI command `qaz-rv2-phase8 [audit|workspaces|a11y|palette <q>|full]` (aliases `rv2-phase8`, `qaz-cyberdeck`, `qaz-palette-v2`) and Python bridge `qaz_phase.rv2_phase8_audit()`.

## Verification
- `:shared-contracts:jvmTest` (`QazNeuralCyberdeckUiContractsTest`)
- `:desktop-app:test` (`QazDesktopHostStartupTest`)
- `:app:testDebugUnitTest` (`RemasterV2Phase8CyberdeckUiTest` + Phases 0–7 + P9–P12 regression suite)
- Android APK build via `compile_applet`

## Next Phase
- **Phase 9 (`RV2.09`, P2)**: Developer Workbench Expansion — permissioned LSP/DAP, Git UI, `.ipynb` notebook runner, SSH/SFTP, and sandboxed WASM/declarative plugins.
