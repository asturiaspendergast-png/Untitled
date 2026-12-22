# QAZ GEMSTONE Remaster v2.0 — Phase 9 (`RV2.09`) Report: Developer Workbench Expansion

## Summary
Phase 9 (`RV2.09`, Priority P2) expands QAZ GEMSTONE's Developer Workbench across `:shared-contracts`, `:desktop-app` (Windows 11 / Linux JVM), and `:app` (Android Jetpack Compose) while strictly enforcing the Phase 9 Exit Criterion: **every extension is independently permissioned, tested, and optional — disabling or removing any/all extensions never breaks core QAZ operation.**

## Architecture & Deliverables
1. **Shared KMP Developer Workbench Contracts (`:shared-contracts`)**
   - `QazDeveloperWorkbenchContracts.kt` defines:
     - **Permissioned LSP 3.17 & DAP Adapters**: JSON-RPC 2.0 `textDocument/publishDiagnostics` framing for Python (`pyright`/`pylsp`), Kotlin (`kotlin-language-server`), Markdown (`marksman`), and JSON schema LSP, plus `debugpy` and `qaz-script-dap` breakpoint session specs.
     - **Git Workbench UI & Project Templates**: Deterministic `git status --porcelain=v1` parser (`M`, `A`, `D`, `R`, `?`, `U`) plus 4 portable `.qazproj` project templates (`python-scientific`, `vera-persona-module`, `kotlin-kmp-contract`, `jupyter-data-lab`).
     - **Jupyter `.ipynb` (nbformat 4.5) Import/Export & Plot Inspector**: `exportIpynbJson()` and `importIpynbJson()` preserving cell IDs, `markdown`/`code` types, execution counts, stdout outputs, Matplotlib-first `display_data`, and project-bound kernel metadata.
     - **Optional Remote Connectors**: `SSH/SFTP`, Windows 11 optional `WSL2`, and Desktop optional `Docker/Podman` profiles — all disabled by default, requiring known-host pinning, storing zero plaintext credentials, and never required for core QAZ operation.
     - **Zero-DCL Extension SDK & Sandboxed WASM PoC (Spec §10.3)**:
       - Signed `.qazplugin` manifest validator covering Tier 1 (Declarative UI), Tier 2 (Sandboxed WASM with bounded memory & fuel quotas), and Tier 3 (Named-env Python with explicit consent).
       - Strict Zero-DCL blocking of `.dex`, `.jar`, `.so`, `.dll`, `.exe`, `.dylib`, `.apk`, `.class` payloads and unsupported/privileged capabilities (`root.exec`, `native.dcl`, `shell.root`).
       - Fuel-bounded WebAssembly v1 (`\0asm\x01\0\0\0`) header validator and deterministic PoC evaluator rejecting ELF/native headers.

2. **Desktop JVM Host (`:desktop-app`)**
   - `QazDesktopDeveloperWorkbenchRunner.kt` probes real host PATH executables (`git`, `ssh`, `docker`, `podman`, `wsl.exe`) honestly, performs a real temp-file `.ipynb` disk round-trip, verifies the WASM v1 PoC (`19 + 23 = 42`), and checks core stability with 0 extensions enabled.
   - Wired into `QazDesktopMain --headless-check`, `QazDesktopPlatformAdapters.kt` (`developer_workbench_expansion`), and `QazDesktopHostStartupTest.kt`.

3. **Android App (`:app`)**
   - `QazRemasterV2Phase9WorkbenchEngine.kt` & interactive Studio Card `QazRemasterV2Phase9StudioCard.kt` (`RV2_PHASE_9` tab) with live optional extension toggles proving core QAZ remains operational with 0 extensions active, plus `.ipynb` round-trip, Zero-DCL WASM PoC, and LSP/Remote audit buttons.
   - CLI `qaz-rv2-phase9 [audit|lsp-dap|git|ipynb|remote|plugins|full]` (aliases `rv2-phase9`, `qaz-workbench`, `qaz-ipynb`, `qaz-wasm-poc`) and Python bridge `qaz_phase.rv2_phase9_audit()`.

## Verification
- `:shared-contracts:jvmTest` (`QazDeveloperWorkbenchContractsTest`)
- `:desktop-app:test` (`QazDesktopHostStartupTest`)
- `:app:testDebugUnitTest` (`RemasterV2Phase9WorkbenchTest` + Phases 0–8 + P9–P12 regression suite)
- Android APK build via `compile_applet`

## Next Phase
- **Phase 10 (`RV2.10`, P2)**: QAZ Link Phone-to-Desktop QR Pairing, Mutually Authenticated LAN Transport & Encrypted Portable Workspace Sync.
