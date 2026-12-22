# QAZ GEMSTONE — Q9 to Q12 Workbench, Storage, Plugin Governance & AI Foundry Ledger

**Document ID:** `Q9_Q12_WORKBENCH_STORAGE_AND_AI_FOUNDRY_LEDGER`  
**Canonical Release Identity:** `Beta_Version 1.0` (`beta.releaseOrdinal = 100`)  
**Android Package Identity:** `com.aistudio.qazgemstone.kxmpzq` (`namespace = "com.example"`, `versionCode = 24`, `versionName = "24.0"`)  
**Scope:** Auditable implementation and test evidence for **Q9 (`Q9.001`–`Q9.015`)**, **Q10 (`Q10.001`–`Q10.015`)**, **Q11 (`Q11.001`–`Q11.015`)**, and **Q12 (`Q12.001`–`Q12.015`)**.

---

## 1. Q9 — Terminal, Shell & Developer Workbench Portability (`Q9.001`–`Q9.015`)

Implemented in `app/src/main/java/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt` (zero `android.*` / `androidx.*` imports):

| Checklist ID | Requirement | Implementation & Test Evidence |
| :--- | :--- | :--- |
| **Q9.001–Q9.003** | Platform-independent `TerminalSession` contract (`start`, `writeInput`, `resize`, `sendSignal`, `readOutputLines`, `exitCode`, `cancelAndClose`) | `QazPortableTerminalSession` and `QazDeterministicTerminalSessionController` tested in `Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest`. |
| **Q9.004–Q9.005** | Terminal capability registry separating shell builtins from host OS commands without silent cross-OS fallback | `QazTerminalCapabilityRegistry.verifyCommandOnSurface()` rejects `pwsh` on Android/Linux and rejects `sh` in the browser sandbox. |
| **Q9.006** | VT/ANSI escape sequence rendering, alternate screen (`?1049h`/`?1049l`), line wrapping, and malformed escape safety | `QazVtAnsiTerminalParser.parseAndWrap()` parses SGR colors, cursor moves, alternate screen switches, and malformed/truncated CSI escapes without leaking garbage. |
| **Q9.007** | Deterministic process cancellation & background/foreground handling | `onAppBackgrounded()`, `onAppForegrounded()`, and `cancelAndClose()` guarantee `activeChildProcessCount == 0` on session close. |
| **Q9.008–Q9.009** | Document QAZ Python as a Python-compatible subset distinct from CPython | `QazLanguageToolchainCatalog.QAZ_PYTHON_SUBSET_DISCLOSURE` explicitly distinguishes the L4 Python subset interpreter from full CPython 3.x. |
| **Q9.010–Q9.012** | Toolchain availability discovery without pretending every compiler is bundled | `QazLanguageToolchainCatalog.inspectToolchains()` reports `BUNDLED_COMPATIBLE_SUBSET`, `HOST_BINARY_INSTALLED`, `MISSING_NOT_BUNDLED`, and `INCOMPATIBLE_WITH_SURFACE`. |
| **Q9.013** | Working-directory switching without string-building shell commands from untrusted paths | `QazSafeWorkingDirectorySwitcher.resolveSafeDirectorySwitch()` supports spaces and Unicode while rejecting `;`, `|`, `&`, `` ` ``, `$`, and `..` root escape. |
| **Q9.014** | Session output/history export with secret redaction | `QazRedactedSessionExporter.exportRedactedTranscript()` redacts API keys, `sk-*`, `AIza*`, `ghp_*`, passwords, and bearer tokens. |

---

## 2. Q10 — Storage, Isolation, Container Explorer & Plugin Governance (`Q10.001`–`Q10.015`)

Implemented in `app/src/main/java/com/example/qaz/modular/QazQ10StorageAndPluginGovernance.kt`:

- **Honest L1–L4 Threat Model (`Q10.001`–`Q10.003`)**:
  - `QazTierIsolationThreatModel.specifications()` documents L1 (`tier_1_sandbox`), L2 (`tier_2_terminal`), L3 (`tier_3_dev`), and L4 (`tier_4_python`) as application-level logical path policies inside the OS app sandbox—not kernel namespaces or hardware VMs.
- **Explicit Python Execution & Operation-Boundary Capabilities (`Q10.005`, `Q10.007`)**:
  - `QazFileOperationCapabilityGuard.evaluateOperation()` enforces separate `READ`, `WRITE`, `EXECUTE_PYTHON_EXPLICIT`, `DELETE`, `IMPORT_EXPORT`, and `TERMINAL_OPEN` checks and blocks `EXECUTE_PYTHON_EXPLICIT` on file selection or preview.
- **Lazy Directory Pagination (`Q10.006`)**:
  - `QazLazyDirectoryPager.pageAndFilterEntries()` slices synthetic 5,000+ file directories into bounded pages (`DEFAULT_PAGE_SIZE = 50`) without full-tree UI stalls.
- **Transactional Plugin Governance & DCL Prohibition (`Q10.009`–`Q10.015`)**:
  - `QazPluginGovernanceEngine.verifyPluginTrustAndPolicy()` separates `MANIFEST_HASH_ONLY_UNSIGNED` from `CRYPTO_SIGNATURE_VERIFIED` (`Q10.011`) and blocks `.dex`/`.jar`/`.so` dynamic binaries (`Q10.013`).
  - `executeIsolatedPluginTask()` isolates plugin exceptions, timeout ceilings, cancellation, and memory budgets (`Q10.014`).
  - `exportDeclarativeConfigAndBookmarksJson()` and `validateAndRestoreDeclarativeConfig()` guarantee credential-free export and capability-validated restore (`Q10.015`).

---

## 3. Q11 & Q12 — Native Offline AI Inference Runtime & Model Foundry (`Q11.001`–`Q12.015`)

Implemented in `app/src/main/java/com/example/qaz/modular/QazQ11AndQ12LocalAiFoundryCoordinator.kt`:

- **Explicit Runtime Role Map (`Q11.001`, `Q11.010`)**:
  - `QazModelFoundryLifecycleVerifier.architectureRoleMap()` distinguishes `EMBEDDED_NATIVE_RUNTIME` (`LocalLlmBridge` + JNI), `LOCAL_LOOPBACK_SERVICE` (`LoopbackLocalInferenceRuntime`), and `UNAVAILABLE_OFFLINE_INSPECTOR_ONLY` (`OfflineModelInspector`).
- **Deterministic GGUF Session Lifecycle & JNI Boundary Hardening (`Q11.005`–`Q11.013`)**:
  - `QazDeterministicGgufSessionController` validates `contextLength`, `batchSize`, `threadCount`, and `memoryCeilingMb` against device RAM (`Q11.007`), defaults to CPU inference (`Q11.009`), releases native handles on repeated `loadModel`/`unloadModel` cycles (`Q11.005`), supports instant `stopGeneration()` cancellation (`Q11.006`), enforces prompt length limits (`1..16384`, `Q11.012`), and redacts private model paths and prompt contents from default logs (`Q11.013`).
- **Pinned Starter Catalog, Atomic Staging Promotion & 8-State Lifecycle (`Q12.001`–`Q12.015`)**:
  - `starterCatalogWithPinnedMetadata()` pins **SmolLM2 360M Instruct (`CHATML`)**, **TinyLlama 1.1B Chat (`TINYLLAMA_ZEPHYR`)**, and **Phi-3 Mini 4K Instruct (`PHI3`, marked `isAdvancedChoice = true` with conservative RAM gating `Q12.014`)** with 40-hex commit revisions, 64-hex SHA-256 digests, and SPDX licenses.
  - `verifyAndPromoteStagedModel()` verifies exact byte size, 24-byte GGUF v2/v3 magic header, and SHA-256 digest on `.part` staging files before atomic promotion (`Q12.009`).
  - `deriveModelLifecycleState()` separates `DISCOVERED`, `DOWNLOADING`, `VERIFYING`, `INSTALLED` (downloaded but not loadable on 32-bit ABI or low RAM, `Q12.007`), `LOADABLE`, `LOADED`, `READY_VERIFIED` (`Q12.015`), `ERROR`, and `REMOVED`.
