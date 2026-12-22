# QAZ GEMSTONE Remaster v2.0 — Phase 2: Persistence & Portable `.qazproj` Workspace Abstraction (`RV2.02`)

**Status:** COMPLETE (`P0` Cross-Platform Persistence & Encrypted Backup Verified)  
**Specification Reference:** [`/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md`](../../public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md) (§10.7, §11, §15 Phase 2, §16.1)  
**Prior Milestones Completed:** Phase 0 (`RV2.00`) Baseline Audit · Phase 1 (`RV2.01`) KMP `:shared-contracts` & Desktop Vertical Slice  
**Next Phase:** **Phase 3 (`RV2.03`) — Real Multi-Platform Terminal & Layered Programmer Keyboard (`P0`)**

---

## 1. Portable `.qazproj` Format & Fail-Closed Security Guards (`:shared-contracts`)

Implemented in `:shared-contracts` so Android (`:app`) and Windows/Linux Desktop (`:desktop-app`) share byte-identical project validation, ZIP/folder serialization, and integrity checks:

- **Contracts & Schema (`commonMain`)**: `shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazPortableProjectContracts.kt`
  - Canonical `.qazproj` layout (`qaz-project.json`, `README.md`, `pyproject.toml`, `requirements.lock`, `src/`, `tests/`, `notebooks/`, `assets/`, `persona/`, `.qaz/run-config.json`, `.qaz/task-presets.json`, `.qaz/metadata.json`, `exports/`).
  - Strict fail-closed validation blocking:
    - Relative path escape (`..`, leading `/`, Windows drive letters, backslashes, NUL bytes).
    - Machine-specific absolute path leaks (`/data/user/`, `/home/`, `/Users/`, `C:\Users\`).
    - Unredacted secrets & credential files (`.env`, `id_rsa`, `*.pem`, private key headers, API key patterns).
  - Shared `QazPortableWorkspaceStore` interface & forward-only migration contract (`v1 -> v2`, zero destructive fallback).
- **Archive & Crypto Codec (`jvmMain`)**: `shared-contracts/src/jvmMain/kotlin/com/example/qaz/contracts/QazPortableProjectArchiveCodec.kt`
  - `QazPortableProjectArchiveCodec`: deterministic `.qazproj` ZIP & directory export/import with per-file SHA-256 verification and ZipSlip / symlink escape rejection.
  - `QazEncryptedWorkspaceBackupCodec`: authenticated **AES-256-GCM + PBKDF2WithHmacSHA256** (65,536 iterations) encrypted workspace backups with isolated staging-area checksum verification, pre-activation rollback snapshot, tamper rejection, and atomic activation.

---

## 2. Per-Platform Persistence Adapters & Storage Path Integrity

| Host Platform | Adapter Implementation | Storage Mapping | L4 Python Storage |
|---|---|---|---|
| **Android (`:app`)** | `QazAndroidWorkspacePersistenceAdapter` | Room v2 (`MIGRATION_1_2`) + App-Private/SAF `filesDir/qaz_workspace` | `filesDir/tier4_python_storage` (never cache) |
| **Windows 11 (`:desktop-app`)** | `QazDesktopWorkspacePersistenceAdapter` | `%APPDATA%\QazGemstone` · `%USERPROFILE%\QazGemstone` · `%LOCALAPPDATA%\QazGemstone\{state,cache}` | `%USERPROFILE%\QazGemstone\tier4_python` |
| **Linux Desktop (`:desktop-app`)** | `QazDesktopWorkspacePersistenceAdapter` | `$XDG_CONFIG_HOME/qaz-gemstone` · `$XDG_DATA_HOME/qaz-gemstone` · `$XDG_STATE_HOME` · `$XDG_CACHE_HOME` | `$XDG_DATA_HOME/qaz-gemstone/tier4_python` (verified off cache) |

---

## 3. UI, CLI & Python Bridge Integration

- **Android Studio UI:** `QazRemasterV2Phase2StudioCard` added under `Remaster P2` in `QazEvolutionRemasterPanels.kt` with live buttons for Phase 2 Audit, `.qazproj` Export/Import Round-Trip, AES-256-GCM Staging Backup & Rollback Proof, and Cross-Platform Storage Matrix.
- **Desktop Cyberdeck UI & Headless Check:** `QazDesktopWorkspaceWindow.kt` adds the `Portable .qazproj` section and `QazDesktopMain.kt` runs a hermetic Phase 2 round-trip + AES-256-GCM rollback verification in `--headless-check`.
- **Terminal CLI & Python Bridge:** `qaz-rv2-phase2` (aliases `rv2-phase2`, `qazproj`) wired in `QazCommandRegistry` & `QazEraTerminalDispatcher`, plus `qaz_phase.rv2_phase2_audit()` in `QazPythonModuleCatalog`.

---

## 4. Verification Gates Executed

- `./gradlew :shared-contracts:jvmTest --no-daemon`
- `./gradlew :desktop-app:test :desktop-app:installDist --no-daemon`
- `./desktop-app/build/install/qaz-gemstone-desktop/bin/qaz-gemstone-desktop --headless-check`
- `./gradlew :app:testDebugUnitTest --no-daemon --tests "com.example.RemasterV2Phase2PersistenceTest" --tests "com.example.RemasterV2Phase1VerticalSliceTest" --tests "com.example.RemasterV2Phase0BaselineAuditTest" --tests "com.example.Phase68DesktopFoldersAndAuditTest"`
- `python3 scripts/check_branding_assets.py`
- `compile_applet`
