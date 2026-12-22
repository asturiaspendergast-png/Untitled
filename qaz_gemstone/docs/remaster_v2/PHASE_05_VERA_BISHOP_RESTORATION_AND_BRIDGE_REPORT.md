# QAZ GEMSTONE Remaster v2.0 — Phase 5 (`RV2.05`) Report
## Vera Bishop Package Restoration & Versioned Kotlin/Python Bridge (`P0/P1`)

**Status:** COMPLETE (Manifest Rehydrator, Stdlib Python Bridge v1.0.0, Live Desktop Unittest Suite & Strict LLM Separation Verified; External Upstream Archives Honestly Disclosed)
**Spec Reference:** `/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md` (§6, §15 Phase 5, §16.4, §17.5)

---

## 1. Deliverables Implemented

1. **Shared Persona Isolation & Bridge Contracts (`:shared-contracts`)**
   - File: `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazPersonaBridgeContracts.kt`
   - Typed `QazPersonaId` (`QAZ` / `VERA_BISHOP`) with distinct isolated memory scopes (`scope_qaz_isolated`, `scope_vera_bishop_isolated`).
   - Versioned `QazPersonaBridgeEnvelope` (`contractVersion = "1.0.0"`) carrying `personaId`, `personaVersion`, `sessionId`, `eventId`, `provenance`, `affectSummary`, `acceptedIntent`, `toolApprovalState`, `llmRouteStatus`, `proposedMemories`, `acceptedMemories`, and `avatarFrame` (39 bones, 7 facial channels, 17 FACS action units, `renderedVisualVerified = false`).
   - `QazIsolatedPersonaMemoryLedger`: fail-closed scope guard (`REJECTED_SCOPE_MISMATCH`) and provenance gate (`REJECTED_UNVERIFIED_LLM_OUTPUT` blocks unverified LLM auto-promotion), plus crash-recovery snapshot/restore.

2. **Deterministic Manifest Rehydrator & Canonical Stdlib Python Bridge**
   - `scripts/rehydrate_vera_bishop.py`: standard-library-only CLI that maps hashed assets strictly via the authoritative manifest (never guessing from filename prefixes), preserves SHA-256 hashes in `rehydration_receipt.json`, leaves the source archive read-only, detects missing/duplicate/unreferenced entries, and verifies imports via `importlib`.
   - `persona/vera_bishop/` (`__init__.py`, `manifest.py`, `bridge_protocol.py`, `tests/test_vera_bridge_contract.py`): standard-library-only JSON stdin/stdout bridge running offline deterministic ticks with zero LLM dependency (`llm_route_status = "UNAVAILABLE"`) and full `unittest` coverage.

3. **Live Desktop Bridge Runner (`:desktop-app`) & Android Studio Integration (`:app`)**
   - `desktop-app/src/main/kotlin/com/example/qaz/desktop/QazDesktopVeraBridgeRunner.kt` runs `rehydrate_vera_bishop.py --self-test`, `bridge_protocol.py --self-test`, and `python3 -m unittest discover -s persona/vera_bishop/tests` live on CPython.
   - `QazRemasterV2Phase5VeraBridgeEngine.kt` + `QazRemasterV2Phase5StudioCard.kt` (`RV2_PHASE_5` tab in `QazEvolutionRemasterPanels.kt`) + CLI `qaz-rv2-phase5 [audit|rehydrate|bridge|isolation]` (`qaz-vera-bridge`) + Python bridge `qaz_phase.rv2_phase5_audit`.

---

## 2. Honest Missing External Asset Register

- **External upstream hashed `vera_bishop` `.py` archive:** `0` files present in workspace; supply the external archive to `scripts/rehydrate_vera_bishop.py --manifest ... --source-dir ... --output-dir persona/` to restore upstream cognition modules without altering hashes.
- **External Godot project & `.glb` avatar assets:** `0` `.gd`/`.tscn`/`.glb`/`.gltf`/`.blend` files present in workspace; visual avatar verification remains deferred to `RV2.07`.

---

## 3. Next Phase
- **RV2.06 (Phase 6 — P1):** Local AI Backend Parity (`llama.cpp`, Android LiteRT, ONNX Runtime execution provider matrix, model registry provenance & benchmarks).
