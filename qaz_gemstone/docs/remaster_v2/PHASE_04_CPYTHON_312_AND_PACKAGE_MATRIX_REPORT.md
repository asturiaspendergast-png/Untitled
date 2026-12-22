# QAZ GEMSTONE Remaster v2.0 — Phase 4 (`RV2.04`) Report
## CPython 3.12 Runtime Baseline & Scientific Package Compatibility Matrix (`P0`)

**Status:** COMPLETE (Contracts, Strict No-Silent-Fallback Router, Live Linux Host CPython Probe & Package Doctor Verified)
**Spec Reference:** `/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md` (§5, §15 Phase 4, §16.3, §17.4)

---

## 1. Deliverables Implemented

1. **Shared CPython 3.12 & Package Matrix Contracts (`:shared-contracts`)**
   - File: `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazPythonRuntimeContracts.kt`
   - Separates `CPython 3.12 — Native/Embedded`, `QAZ Safe Script Subset (Not CPython)`, and `Unavailable`.
   - `QazPythonRuntimeRouter`: fail-closed policy that **never** silently falls back to `QAZ Safe Script Subset` when CPython is unavailable or raises an `ImportError`/`ModuleNotFoundError`.
   - `QazPythonBaselineCatalog`: 11-package compatibility matrix (`numpy`, `scipy`, `pandas`, `Pillow`, `matplotlib`, `sympy`, `scikit-learn`, `tensorflow`, `torch`, `onnxruntime`, `jupyter`) using the exact 6 truthful states (`SUPPORTED`, `AVAILABLE_FROM_INDEX`, `BUILD_REQUIRED`, `INCOMPATIBLE_ABI`, `NOT_SUPPORTED_ON_DEVICE`, `INFERENCE_ADAPTER_ONLY`).
   - Enforces TensorFlow accuracy: Android uses Google **LiteRT** (`INFERENCE_ADAPTER_ONLY`), Windows 11 documents native CPU vs **WSL2 GPU** (native Windows GPU ended after TF 2.10), and Linux follows the official CPU/CUDA matrix.
   - `QazPyprojectManifest` renders `pyproject.toml` pinned to `requires-python = ">=3.12,<3.13"` and `silent_subset_fallback = false`.
   - `QazPythonTrustBoundary` explicitly documents logical boundaries (`isOsVmIsolation = false`) rather than mislabeling QAZ tiers as OS virtual machines.

2. **Live Desktop CPython & Isolated Environment Provider (`:desktop-app`)**
   - File: `desktop-app/src/main/kotlin/com/example/qaz/desktop/QazDesktopPythonRuntimeProvider.kt`
   - Probes real host `python3.12` / `python3` / `python` without modifying system Python (PEP 668 compliant).
   - Executes real stdlib scripts, verifies negative missing-module fixtures trigger `silentFallbackBlocked = true`, generates `pyproject.toml` + `qaz-py.lock.json`, and probes scientific wheels truthfully (marking `SUPPORTED` only when real import + math/DataFrame/factor smoke tests pass on host).
   - Wired into `QazDesktopMain.kt --headless-check` and `QazDesktopHostStartupTest`.

3. **Android Phase 4 Audit Engine, CLI, Python Bridge & Studio Card (`:app`)**
   - `QazRemasterV2Phase4PythonEngine.kt` + `QazRemasterV2Phase4StudioCard.kt` (`RV2_PHASE_4` tab in `QazEvolutionRemasterPanels.kt`).
   - CLI: `qaz-rv2-phase4 [audit|matrix|doctor|toml]` (`rv2-phase4`, `qaz-py-matrix`).
   - Python bridge: `qaz_phase.rv2_phase4_audit`.

---

## 2. Honest Per-Platform Maturity Matrix

| Target | Current Status | Notes |
|---|---|---|
| `:shared-contracts` | `UNIT TESTED` | Router fail-closed tests, 11-package matrix checks, `pyproject.toml` generation |
| Linux Desktop (`:desktop-app`) | `INTEGRATION TESTED` | Live host CPython execution, missing-module fail-closed verification, and 6-package live probe pass |
| Android (`:app`) | `UNIT TESTED` | Strict no-silent-fallback, explicit Safe Script Subset execution, Compatibility Doctor & Compose UI verified; Chaquopy 17.2 wheel build requires Android NDK/Chaquopy CI pipeline |
| Windows 11 Desktop | `PRESENT IN SOURCE` | Isolated venv & `win_amd64` wheel-tag contracts ready; requires Windows 11 host runner for live venv & wheel execution |

---

## 3. Next Phase
- **RV2.05 (Phase 5 — P0/P1):** Vera Bishop Package Restoration & Versioned Python/Kotlin Bridge (manifest-driven canonical `vera_bishop` tree rehydration, hash verification, strict LLM separation).
