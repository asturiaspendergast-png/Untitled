# QAZ GEMSTONE Remaster v2.0 — Phase 6 (`RV2.06`) Report
## Local AI Backend Parity (`llama.cpp`, LiteRT, ONNX Runtime) & Python REPL / Modal Vim Requirements

**Status:** COMPLETE (Unit, JVM Desktop Live Subprocess, and Robolectric Verified)  
**Priority:** P1  
**Spec Reference:** `/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md` (§5.6, §8, Phase 6)

---

### 1. Local AI Model Backend Parity (`:shared-contracts`, `:desktop-app`, `:app`)
- **Primary & Separate ARM64 Lanes (`QazLocalAiBackendParityContracts.kt`):**
  - Primary lanes: `ANDROID_ARM64`, `WINDOWS_X64`, `LINUX_X64`.
  - Separate desktop ARM64 lanes tracked independently: `WINDOWS_ARM64`, `LINUX_ARM64`.
  - Universal `CPU_PORTABLE` fallback across all lanes; unsupported hardware accelerators (e.g., CUDA/DirectML/ROCm on Android, NNAPI on Windows/Linux) are explicitly labelled in `unsupportedAcceleratorsLabelled` and never hidden.
- **Specialist Runtimes & Strict Format Separation:**
  - `llama.cpp` accepts `GGUF` only; Google `LiteRT` accepts `.tflite` / `.litertlm` only; `ONNX Runtime` accepts `.onnx` only.
  - Real binary header signature verification (`GGUF`, `TFL3` FlatBuffer, and ONNX Protobuf `ir_version`) runs on both Android and Desktop.
- **Model Registry Provenance & Benchmark Honesty:**
  - `QazModelRegistryProvenanceEntry.isInstallReady()` strictly blocks any model whose 40-character upstream commit revision or 64-character SHA-256 hash is unresolved.
  - `QazModelBenchmarkRecord` distinguishes actual hardware measurements (`MEASURED`) from synthetic estimates (`ESTIMATE_NOT_MEASURED`).
- **Optional Cloud Provider Policy:**
  - Disabled by default (`enabledByDefault = false`), requires zero mandatory API keys (`mandatoryApiKeyRequired = false`), keeps offline local AI usable without login or network, and forbids auto-writing model summaries to persona memory.

### 2. Cross-Platform Python REPL & Modal Vim Requirements (`QazPythonReplAndVimRequirementsContracts.kt`)
- **6 Python REPL Requirements (`REPL.01`–`REPL.06`):**
  1. Persistent namespace (`vars`, `def`, `class`, `_` last expression)
  2. Multiline block & delimiter continuation (`>>> ` → `... `, `NEEDS_CONTINUATION`)
  3. Kernel restart (`%restart` / `restartKernel()`) with monotonic `restartCount` and clean namespace reset
  4. Shared selected project environment binding (`bindProjectEnvironment()` / `%status`)
  5. Honest distinction between CPython 3.12 and QAZ Safe Script Subset (zero silent fallback)
  6. Command history & direct Vim `:run` buffer-to-REPL execution bridge
- **6 Modal Vim Editor Requirements (`VIM.01`–`VIM.06`):**
  1. Modal state machine (`NORMAL`, `INSERT`, `VISUAL`, `COMMAND`)
  2. Navigation & motions (`hjkl`, `gg`/`G`, `:line`, `%` bracket match, `/search`)
  3. Editing, yank/paste & undo/redo (`yy`, `p`, `dd`, `x`, `u`, `Ctrl+R`)
  4. Unified Ex-command engine (`:w`, `:q`, `:q!`, `:wq`, `:set nu`/`nonu`, `:set ts=2|4`, `:%s/old/new/gi`)
  5. Multi-language detection, syntax themes, local symbol extraction & inline linting
  6. Crash-safe dirty-buffer recovery & `:run` bridge into the active Python REPL

### 3. Honest Disclosures
- Native `libqazllama.so` (Android NDK) and desktop `llama.cpp` / ONNX Runtime binaries are not bundled in this repository and require pinned 40-character upstream checkouts on dedicated OS/NDK CI runners.
- **Next Phase:** `RV2.07` (Phase 7 — Avatar Renderer Asset Recovery & Godot/Filament Bake-Off).
