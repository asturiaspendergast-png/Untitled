# QAZ GEMSTONE — Migration Guide (`Play Console Monotonic Continuity` -> `Beta_Version 1.0` / `versionCode = 31`)

**Canonical Upgrade, Schema & Continuity Reference (Qphase 00–15 · Roadmap `011`, `015`–`017`, `107`, `109`, `161`–`173`, `Q0.001`–`Q0.018`)**

This guide documents monotonic upgrade continuity into `Beta_Version 1.0` (`beta.releaseOrdinal = 100`, `versionCode = 31`, `versionName = "31.0"`, strictly above Play Console published `versionCode = 30`) and sequential `Beta_Version 1.01` (`versionCode = 32`) progression. Historical `v0.3.2` / `v7–v10` -> `v16.0` notes remain archived untouched at [`docs/old_version_records/v16.0_vc16/MIGRATION_GUIDE_v16.0.md`](./old_version_records/v16.0_vc16/MIGRATION_GUIDE_v16.0.md).

---

## 1. Package Identity & Signing Continuity (`001`, `015`, `109`, `110`, `161`–`165`, `Qphase 00`)

- **Immutable Package & Namespace:** `applicationId = "com.aistudio.qazgemstone.kxmpzq"`, `namespace = "com.example"`.
- **Play Console Monotonic Forward Path:** Strictly monotonic above Play Console published `versionCode = 30` -> active baseline `versionCode = 31` (`31.0`, `Beta_Version 1.0`, ordinal `100`) -> `versionCode = 32` (`Beta_Version 1.01`, ordinal `101`). Monotonic forward progression is strictly enforced above `android.minObservedVersionCode = 31`.
- **Signing Key Rule:** Never rotate or generate a shortcut release keystore. In-place upgrades require the exact same release upload keystore (`KEYSTORE_PATH`) or matching debug signature (`debug.keystore`).

---

## 2. Database Migration Policy (Room `SCHEMA_VERSION = 2`) (`016`, `017`, `072`)

- **Database File:** `qaz_gemstone_workspace.db` (`QazDatabase.kt`)
- **Schema Preservation Across Phases 00–07:** `v17.0` preserves `SCHEMA_VERSION = 2` and non-destructive `MIGRATION_1_2` (`desktop_apps`, `desktop_folders`, `terminal_sessions`, `volume_mounts`, `plugin_states`).
- **Zero-Schema-Break Starter Download Persistence (`072`):** Starter Model Foundry download jobs (`StarterModelDownloadCoordinator`) and model registry provenance (`OfflineModelInspector` / `QazCompanionModels`) persist via atomic JSON inside Tier 1 (`companion/foundry_download_jobs.json` & `companion/llm_registry.json`) with backward-compatible default fields, avoiding any risky SQLite table migration during `v17.0`.
- **Forward-Only Migration Rule:** Any future Room table or column addition MUST increment `SCHEMA_VERSION` and add an explicit tested `Migration(2, 3)`—destructive migration fallback remains prohibited.
- **Pre-Update Backup Gate (`016`):** Before upgrading schemas or testing migrations on device, export a workspace snapshot (`qaz-workspace-snapshot-v1` or `QAZBK1` AES-256-GCM encrypted backup) and confirm clean restoration.

---

## 3. Preferences, Workspaces & Model Registry Continuity (`086–100`)

- **DataStore (`qaz_gemstone_prefs.preferences_pb`):** Existing theme, desktop page, folder theme override, adaptive performance, and Strict Offline-Only (`offlineOnlyMode = true` default) preferences carry forward seamlessly.
- **Logical Workspace Tiers (`filesDir/qaz_home/tier_*`) & App-Specific Model Storage (`getExternalFilesDir("models")`):** Existing `L1–L4` files, SAF grants, and `llm_registry.json` entries remain intact across `v16.0` -> `v17.0` upgrades. Removing an installed starter model deletes only that model's file and registry row while leaving chat history, personas, and workspace tiers untouched (`085`).
- **Model Catalog, Prompt Templates & Drift Rescan (`v17.0` -> `v17.1`):**
  - Metadata inspection (`Indexed`) and runtime execution (`Runtime Ready`) remain strictly separated.
  - Starter profile updates align filenames, quantizations, and prompt templates cleanly (`smollm2-360m-instruct-q8_0.gguf` ChatML, `TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf` Zephyr-style with TensorBlock attribution, `Phi-3-mini-4k-instruct-q4.gguf` MIT with `2048` device-bounded default context) without wiping existing user SAF imports.
  - Legacy registry entries lacking `lastVerifiedAtMs` or `fileLastModifiedMs` are automatically re-verified via SHA-256 on next load (`detectOnDiskDriftOrStale`).
