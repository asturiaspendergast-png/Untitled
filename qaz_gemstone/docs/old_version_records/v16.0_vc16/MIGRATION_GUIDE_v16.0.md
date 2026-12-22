# QAZ GEMSTONE — Migration Guide (`v0.3.2` & `v7–v10` -> `v16.0`)

**Canonical Upgrade & Continuity Reference (Roadmap `492`)**

This guide reconciles historical project records from the early `v0.3.2-preview` handoff (`org.qaz.gemstone`) and intermediate `v7.0–v10.0` snapshots with the canonical `v16.0` build (`versionCode = 16`, `applicationId = "com.aistudio.qazgemstone.kxmpzq"`, `namespace = "com.example"`).

---

## 1. Package Identity & App Upgrade Path

- **From `v0.3.2-preview` (`org.qaz.gemstone`):** Because the Play Console package ID is `com.aistudio.qazgemstone.kxmpzq`, installing `v16.0` alongside an old `org.qaz.gemstone` debug build installs side-by-side rather than in-place. Export workspace files from `v0.3.2` via SAF and import them into `v16.0` via `DualFiles` or `Workspace Snapshot`.
- **From `v11.0–v15.x` (`com.aistudio.qazgemstone.kxmpzq`):** In-place upgrade is supported directly. `applicationId` and `namespace` are immutable, and `versionCode = 16` strictly supersedes earlier Play Console builds.

---

## 2. Database Migration (Room `v1` -> `v2`)

- **Database File:** `qaz_gemstone_workspace.db`
- **Migration Policy:** Explicit non-destructive `MIGRATION_1_2` (`QazDatabase.kt`) preserves existing `desktop_apps`, `terminal_sessions`, `volume_mounts`, and `plugin_states` rows while adding:
  - `desktop_folders` table for PS Vita translucent folder bubbles (`DesktopFolderEntity`)
  - `folderId`, `pageIndex`, `gridX`, `gridY`, and `sortOrder` columns on `desktop_apps`
- **No Silent Overwrite:** Destructive migration fallback is intentionally disabled. Portable workspace snapshots (`qaz-workspace-snapshot-v1`) validate `roomSchemaVersion` before applying any restore and preview every file first.

---

## 3. Preferences & Local Storage Continuity

- **DataStore (`qaz_gemstone_prefs.preferences_pb`):** All Phase 01–10 toggles (`uiLayoutMode`, `glassMaterialPreset`, `motionDurationPreset`, `adaptiveRenderPreset`, `reduceTransparency`, `oneHandedMode`, `colorBlindSafeBadges`, `offlineOnlyMode`, `hapticsEnabled = false` default) use safe defaults when upgrading from older preference files—zero manual migration required.
- **Logical Workspace Tiers (`filesDir/qaz_home/tier_*`):**
  - Existing files in `L1`–`L4` remain untouched.
  - Corrupted JSON state files (`llm_registry.json`, `channels.json`, `sticker_packs.json`, `.qaz_vim_recovery.json`, `security_audit.json`) are quarantined automatically via `QazCorruptJsonRecovery` instead of crashing on boot.
- **Encrypted Backups (`QAZBK1`):** `v16.0` introduces authenticated `AES-256-GCM` + `PBKDF2WithHmacSHA256` encrypted workspace backups (`Tier 4/backups/*.qazbk1`). The passphrase is derived strictly in memory and never stored on disk; keep your passphrase safe when migrating between devices.

---

## 4. Reconciling `v7–v10` Terminology Changes

| Historical Record (`v0.3.2` / `v7–v10`) | Canonical `v16.0` Behavior |
|---|---|
| Ambiguous `"Loaded"` label on imported `.gguf` files | Explicit lifecycle states: `Indexed` (metadata-only) vs `Runtime Ready` (active `127.0.0.1` loopback or JSON rule runtime) |
| Generic Python runner label | Explicitly labeled `QAZ Python-Compatible Subset (Not CPython)` with cancellation, 3s timeout, and 64 KB stdout cap |
| Generic shell prompt | Explicitly labeled Android `/system/bin/sh (Not GNU Bash)` with `QazCommandRegistry` origin tags |
| Unverified `"4K"` wallpaper claims | Honest resolution labels (`Full HD 1920×1080` / `HD 1279×720`) |
| 520-item `FUTURE_UPGRADES_500.md` | Preserved as historical archive; canonical execution plan is `docs/QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md` (500 items) |
